package com.frontr.app.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.link.LinkRouter
import com.frontr.app.core.network.HostThrottle
import com.frontr.app.core.network.WebCookieJar
import com.frontr.app.data.reddit.RedditApi
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.di.appModule
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.io.File
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Point 80, predictive back on. The manifest opts in (enableOnBackInvokedCallback), and on the real FrontrApp the
 * NavHost's own handler (NavHost's back handler, enabled while its back stack holds more than one entry) takes back on
 * a post's page and pops to the feed; on Home's first tab no handler of the app is enabled, so the system takes the
 * gesture with its own predictive animation. Written as KeptPlaceTest drives a real list with the compose rule:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/KeptPlaceTest.kt#KeptPlaceTest
 * and reading where back leads as NavHost decides it:
 * https://github.com/androidx/androidx/blob/androidx-main/navigation/navigation-compose/src/commonMain/kotlin/androidx/navigation/compose/NavHost.kt#NavHost
 * not ported: NavHost's transitions and seeking (the app's own NavHost runs them, this test reads where back leads),
 * KeptPlaceTest's list positions (point 51's own test). The post's page is read from an OkHttp interceptor, as
 * SensitivePostsTest answers its pages: no request leaves the test.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class FrontrBackTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    // The post a link opens, as SensitivePostsTest's pages carry one.
    private val page =
        "<shreddit-post permalink=\"/r/Examples/comments/abc1/a/\" id=\"t3_abc1\"\n" +
            "  class=\"block\" created-timestamp=\"2026-11-30T10:01:00.000000+0000\" post-title=\"Post abc1\"\n" +
            "  post-type=\"text\" subreddit-name=\"Examples\" subreddit-prefixed-name=\"r/Examples\" author=\"someone\">\n" +
            "</shreddit-post>\n"

    @Before
    fun start() {
        val context = compose.activity.applicationContext
        context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        val answered = module {
            single {
                val client = HttpClient(OkHttp) {
                    engine {
                        addInterceptor { chain ->
                            Response.Builder()
                                .request(chain.request())
                                .protocol(Protocol.HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .body(page.toResponseBody("text/html".toMediaType()))
                                .build()
                        }
                    }
                }
                RedditApi(client, HostThrottle(), get<RequestLog>(), { null }, WebCookieJar())
            }
        }
        startKoin {
            androidContext(context)
            modules(appModule, answered)
        }
        // Someone who closed the guide: Home opens on its first tab with nothing over it.
        GlobalContext.get().get<SettingsStore>().update { it.copy(welcomeSeen = true) }
        compose.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                CompositionLocalProvider(LocalGlass provides rememberGlassLook(MaterialTheme.colorScheme, false, quiet = true)) {
                    FrontrApp()
                }
            }
        }
        compose.mainClock.autoAdvance = false
        waitUntil("Home's dock") { onScreen(dockTab) }
    }

    @After
    fun stop() {
        compose.mainClock.autoAdvance = true
        stopKoin()
    }

    @Test
    fun `the manifest opts in to predictive back`() {
        val manifest = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
        val application = manifest.getElementsByTagName("application").item(0) as org.w3c.dom.Element
        assertEquals("true", application.getAttributeNS(ANDROID, "enableOnBackInvokedCallback"))
    }

    @Test
    fun `back from a post's page returns to the feed`() {
        assertFalse("nothing holds back on Home", hasEnabledBack())
        openPost()
        assertFalse("the dock left with Home", onScreen(dockTab))
        assertTrue("the NavHost takes back on the page", hasEnabledBack())

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        settle(1_500)
        assertTrue("Home is back with its dock", onScreen(dockTab))
        assertFalse("the post's page left", onScreen(hasText("Post abc1", substring = true)))
        assertFalse(hasEnabledBack())
    }

    @Test
    fun `on Home's first tab no back handler is enabled, the system takes the gesture`() {
        assertFalse(hasEnabledBack())
        // Also after another tab and back.
        compose.onNode(dockTab and hasAnyDescendant(hasContentDescription("Settings")), useUnmergedTree = true).performClick()
        settle(1_500)
        assertTrue("the tabs' handler brings Home back", hasEnabledBack())
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        settle(1_500)
        assertFalse(hasEnabledBack())
    }

    // A post link dropped off as the activity drops one (LinkRouter.offer), opened by FrontrApp on its own route.
    private fun openPost() {
        val links = GlobalContext.get().get<LinkRouter>()
        compose.runOnUiThread {
            links.offer(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.reddit.com/r/Examples/comments/abc1/a/")))
        }
        waitUntil("the post's page") { onScreen(hasText("Post abc1", substring = true)) }
        settle(1_500)
    }

    private val dockTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun hasEnabledBack(): Boolean {
        var enabled = false
        compose.runOnUiThread { enabled = compose.activity.onBackPressedDispatcher.hasEnabledCallbacks() }
        return enabled
    }

    private fun onScreen(matcher: SemanticsMatcher): Boolean =
        compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    // The Compose clock and the main looper stepped together, as Roborazzi's RoboVideoRecording delays.
    // https://github.com/takahirom/roborazzi/blob/main/roborazzi/src/main/java/com/github/takahirom/roborazzi/RoboVideoRecording.kt#delay
    private fun settle(durationMillis: Long) {
        var remainingMillis = durationMillis
        while (remainingMillis > 0) {
            val stepMillis = minOf(STEP_MILLIS, remainingMillis)
            compose.mainClock.advanceTimeBy(stepMillis)
            ShadowLooper.idleMainLooper(stepMillis, TimeUnit.MILLISECONDS)
            compose.waitForIdle()
            remainingMillis -= stepMillis
        }
    }

    // A wait on what is read on IO threads in real time, capped.
    private fun waitUntil(what: String, condition: () -> Boolean) {
        val until = System.nanoTime() + READ_TIMEOUT * 1_000_000
        while (!condition()) {
            check(System.nanoTime() < until) { "Timed out waiting for $what" }
            settle(STEP_MILLIS)
            Thread.sleep(STEP_MILLIS)
        }
        settle(500)
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
        const val STEP_MILLIS = 50L
        const val READ_TIMEOUT = 30_000L
    }
}
