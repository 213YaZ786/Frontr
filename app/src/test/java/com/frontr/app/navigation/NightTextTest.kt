package com.frontr.app.navigation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.frontr.app.MainActivity
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.Post
import com.frontr.app.core.network.HostThrottle
import com.frontr.app.core.network.WebCookieJar
import com.frontr.app.core.update.UpdateMode
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.reddit.RedditApi
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.data.settings.ThemeMode
import com.frontr.app.di.appModule
import com.frontr.app.ui.component.SyncFrequency
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertTrue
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
 * Point 90: a text reaching the page with no colour anywhere above it resolves to LocalContentColor's own default,
 * Color.Black, unreadable by night. The tests hid it while their frames gave the content colour themselves. This runs
 * MainActivity itself with the theme set to dark, walks every place reachable by taps and fails on any text whose
 * drawn colour is Color.Black, read through GetTextLayoutResult. Ported from
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/test/java/com/linkedout/app/navigation/NightTextTest.kt#NightTextTest
 * Frontr's tabs and Settings sections stand for LinkedOut's (no Jobs tab, no connection check), its posts' ids, links and
 * source for LinkedIn's. Added to LinkedOut's: the window in touch mode, a page that does not open fails the walk, the
 * guide from About's tile (both glass states see it), a comment on the post's page with its find field, a user's page,
 * and Home's folder menu. The post's page is answered by the OkHttp interceptor in Reddit's markup, as
 * ListingScreenshotTest's FakeReddit writes it, every other address by a 404: no request leaves the test.
 * Three cases: glass on, glass off, and the guide's tiles (welcomeSeen false, nobody followed).
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class NightTextTest {

    @get:Rule val compose = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null
    private val failures = mutableListOf<String>()
    private val seen = mutableSetOf<String>()
    private val routes = mutableSetOf<String>()
    private var glassCase = true

    // The first post's page with one comment.
    private val postPage =
        "<shreddit-post permalink=\"/r/sub00/comments/p00/a/\" id=\"t3_p00\" comment-count=\"1\" score=\"5\"\n" +
            "  created-timestamp=\"2026-11-30T10:01:00.000000+0000\" post-title=\"Post p00\" post-type=\"text\"\n" +
            "  subreddit-name=\"sub00\" subreddit-prefixed-name=\"r/sub00\" author=\"someone\">\n" +
            "<div slot=\"text-body\"><div id=\"t3_p00-post-rtjson-content\" class=\"md\"><p>A body of one line.</p></div></div>" +
            "</shreddit-post>\n" +
            "<shreddit-comment created=\"2026-11-30T11:01:00.000000+0000\" author=\"reader\" depth=\"0\"\n" +
            "  permalink=\"/r/sub00/comments/p00/comment/c1/\" score=\"3\">" +
            "<div id=\"t1_c1-comment-rtjson-content\" slot=\"comment\"><div><p>Comment c1</p></div></div>" +
            "</shreddit-comment>\n"

    @After
    fun stop() {
        compose.mainClock.autoAdvance = true
        scenario?.close()
        stopKoin()
    }

    @Test
    fun `no text is drawn black by night, glass on`() = walk(glass = true)

    @Test
    fun `no text is drawn black by night, glass off`() = walk(glass = false)

    @Test
    fun `no text of the guide is drawn black by night`() {
        launch(glass = true, welcomeSeen = false, followed = false)
        waitUntil("the guide") { onScreen(hasText("Start")) || onScreen(hasContentDescription("Start")) }
        collect("guide")
        report()
    }

    private fun walk(glass: Boolean) {
        launch(glass, welcomeSeen = true, followed = true)
        waitUntil("Home's posts") { onScreen(hasText("Post p00")) }
        collect("Home")

        // Home's folder menu, closed by its first row: the tabs' two switches come before it.
        tap(hasText("All"))
        settle(500)
        check(onScreen(hasText("Liked"))) { "Home's folder menu did not open, on screen: " + shownTexts() }
        collect("Home's folder menu")
        tap(hasText("All"), index = 2)
        settle(1_000)

        // The post page with its comment and the find field, the comment's author, then the community, from Home's card.
        tap(hasText("Post p00"))
        waitUntil("the comment") { onScreen(hasText("Comment c1", substring = true)) }
        settle(1_500)
        opened("post page")
        tap(hasContentDescription("Find in comments"))
        settle(1_000)
        check(onScreen(hasText("Find in comments"))) { "the find field did not open, on screen: " + shownTexts() }
        collect("find in comments")
        // Back closes the field, then the page.
        back()
        check(!onScreen(hasText("Find in comments"))) { "the find field did not close, on screen: " + shownTexts() }
        tap(hasContentDescription("Open u/reader"))
        settle(1_500)
        check(!onScreen(hasText("Comment c1", substring = true))) { "the user's page did not open, on screen: " + shownTexts() }
        opened("u/reader's page")
        back()
        back()
        tap(hasText("r/sub00"))
        settle(1_500)
        opened("sub00's community page")
        back()

        // Search, from Home's field.
        tap(hasText("Search"))
        settle(1_500)
        opened("Search")
        back()

        tapTab("Subreddits")
        collect("Subreddits")
        tap(hasText("All"), index = 1)
        settle(500)
        check(onScreen(hasText("Manage folders"))) { "Subreddits' folder menu did not open, on screen: " + shownTexts() }
        collect("Subreddits' folder menu")
        tap(hasText("Manage folders"))
        settle(1_500)
        opened("Folders")
        back()

        tapTab("Settings")
        collect("Settings")
        // Every section of Settings, opened from its row, then the pages its tiles reach.
        listOf(
            "Appearance", "Media", "Reading", "Background updates", "Storage", "Subreddits", "Support", "About"
        ).forEach { section ->
            tap(hasText(section))
            settle(1_000)
            collect("Settings, $section")
            listOf(
                "Saved media" to "Saved media",
                "Activity log" to "Activity log",
                "Guide" to "guide from About"
            ).filter { onScreen(hasText(it.first)) }.forEach { (tile, route) ->
                tap(hasText(tile))
                settle(1_500)
                // The guide opens over the tabs, its button named Done there; the other two are pages of their own.
                if (route == "guide from About") {
                    check(onScreen(hasContentDescription("Done")) || onScreen(hasText("Done"))) {
                        "$route did not open, on screen: " + shownTexts()
                    }
                    collect(route)
                } else {
                    opened(route)
                }
                back()
            }
            // Back to the sections when the section opened a page of its own.
            if (!onScreen(hasText("Appearance"))) back()
        }
        assertTrue("pages reached: $routes", routes.containsAll(listOf("Saved media", "Activity log", "guide from About")))
        report()
    }

    // A page of its own took the screen: the dock left with the tabs, as FrontrBackTest reads it.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/navigation/FrontrBackTest.kt
    private fun opened(route: String) {
        check(!onScreen(dockTab)) { "$route did not open, on screen: " + shownTexts() }
        collect(route)
    }

    private fun launch(glass: Boolean, welcomeSeen: Boolean, followed: Boolean) {
        glassCase = glass
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        val answered = module {
            single {
                val client = HttpClient(OkHttp) {
                    expectSuccess = false
                    engine {
                        addInterceptor { chain ->
                            val found = chain.request().url.encodedPath.contains("/comments/p00")
                            Response.Builder()
                                .request(chain.request())
                                .protocol(Protocol.HTTP_1_1)
                                .code(if (found) 200 else 404)
                                .message(if (found) "OK" else "Not Found")
                                .body((if (found) postPage else "").toResponseBody("text/html".toMediaType()))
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
        val koin = GlobalContext.get()
        koin.get<SettingsStore>().update {
            it.copy(
                welcomeSeen = welcomeSeen, launchRefresh = SyncFrequency.NEVER, updates = UpdateMode.OFF,
                storedPostsSwept = true, themeMode = ThemeMode.DARK, glass = glass
            )
        }
        if (followed) {
            val accounts = koin.get<AccountStore>()
            repeat(3) { accounts.add("sub%02d".format(it)) }
            val now = System.currentTimeMillis()
            val posts = List(5) { i ->
                Post(
                    id = "t3_p%02d".format(i), authorHandle = "sub00", authorName = "r/sub00",
                    text = "Post p%02d\n\nA body of one line.".format(i),
                    publishedAtMillis = now - (i + 1) * 60_000L,
                    permalink = "https://www.reddit.com/r/sub00/comments/p%02d/a/".format(i)
                )
            }
            runBlocking { koin.get<FeedCache>().write(Feed("sub00", "r/sub00", posts, "www.reddit.com", now)) }
        }
        // A phone under a finger is in touch mode. Robolectric's window starts out of it, where Android gives the first
        // focusable the focus: a folder switch on Accounts took it at launch and the pager left Home for it.
        // https://github.com/robolectric/robolectric/blob/master/shadows/framework/src/main/java/org/robolectric/shadows/ShadowWindowManagerGlobal.java#setInTouchMode
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.mainClock.autoAdvance = false
        if (followed) waitUntil("Home's dock") { onScreen(dockTab) }
    }

    // Every text of the screen drawn in Color.Black, named with its route and the glass state.
    private fun collect(route: String) {
        val nodes = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true
        ).fetchSemanticsNodes()
        assertTrue("$route (glass $glassCase) drew no text", nodes.isNotEmpty())
        routes += route
        nodes.forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val result = results.firstOrNull() ?: return@forEach
            val text = result.layoutInput.text.text
            if (text.isNotBlank() && result.layoutInput.style.color == Color.Black) {
                val line = "\"$text\" on $route, glass $glassCase"
                if (seen.add(line)) failures += line
            }
        }
    }

    private fun report() {
        assertTrue("texts drawn black by night:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    private val dockTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun tapTab(label: String) {
        compose.onNode(dockTab and hasAnyDescendant(hasContentDescription(label)), useUnmergedTree = true).performClick()
        settle(1_500)
    }

    // A tap on the [index]th node matching (the tabs share one pager, so Home's pill comes before Accounts'), scrolled
    // into view when its page scrolls; a missing one fails the walk.
    private fun tap(matcher: SemanticsMatcher, index: Int = 0) {
        check(compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().size > index) {
            "nothing to tap for ${matcher.description}, on screen: " + shownTexts()
        }
        val node = compose.onAllNodes(matcher, useUnmergedTree = true)[index]
        try { node.performScrollTo() } catch (_: AssertionError) { }
        node.performClick()
    }

    // The texts on screen, read from SemanticsProperties.Text as the test framework's own printToString lists them.
    private fun shownTexts(): String = compose.onAllNodes(
        SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true
    ).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.Text].joinToString("") { t -> t.text } }

    private fun back() {
        scenario?.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle(1_000)
    }

    private fun onScreen(matcher: SemanticsMatcher): Boolean =
        compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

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
        const val STEP_MILLIS = 50L
        const val READ_TIMEOUT = 30_000L
    }
}
