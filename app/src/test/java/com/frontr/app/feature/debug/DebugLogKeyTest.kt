package com.frontr.app.feature.debug

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.di.appModule
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config

/**
 * Entries of the same moment, kind and address are all shown on the real DebugLogScreen, whether they differ by their
 * outcome or only by their detail.
 * The log and Koin are set up as in
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/ActivityLogGutterDraftScreenshotTest.kt#ActivityLogGutterDraftScreenshotTest
 * not ported: settle, gutter, gutterEdge, empty, emptyEdge (platform: no picture is taken here)
 * The compose rule and the theme are set up as in
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/navigation/FrontrBackTest.kt#FrontrBackTest
 * not ported: openPost, dockTab, hasEnabledBack, onScreen, settle, waitUntil, page (platform: no navigation nor network here)
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class DebugLogKeyTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun start() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stop() = stopKoin()

    private fun record() {
        val log = GlobalContext.get().get<RequestLog>()
        val page = "https://www.reddit.com/r/Android/"
        log.record(RequestLog.Entry(FIXED_NOW, RequestLog.Kind.PAGE, page, outcome = "answered"))
        log.record(RequestLog.Entry(FIXED_NOW, RequestLog.Kind.PAGE, page, outcome = "failed"))
        val profile = "https://www.reddit.com/r/GrapheneOS/"
        log.record(RequestLog.Entry(FIXED_NOW, RequestLog.Kind.PROFILE, profile, outcome = "ok", detail = "icon found"))
        log.record(RequestLog.Entry(FIXED_NOW, RequestLog.Kind.PROFILE, profile, outcome = "ok", detail = "banner found"))
    }

    @Test
    fun `entries of the same moment, kind and address are all shown`() {
        record()
        compose.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                CompositionLocalProvider(LocalGlass provides rememberGlassLook(MaterialTheme.colorScheme, false, quiet = true)) {
                    DebugLogScreen(onBack = {})
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("PAGE  answered", substring = true).assertIsDisplayed()
        compose.onNodeWithText("PAGE  failed", substring = true).assertIsDisplayed()
        compose.onAllNodesWithText("PROFILE  ok", substring = true).assertCountEquals(2)
        compose.onNodeWithText("icon found").assertIsDisplayed()
        compose.onNodeWithText("banner found").assertIsDisplayed()
    }

    private companion object {
        const val FIXED_NOW = 1_790_000_000_000L
    }
}
