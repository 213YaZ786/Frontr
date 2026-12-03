package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.feature.search.SearchContent
import com.frontr.app.feature.search.SearchUiState
import com.frontr.app.feature.settings.SettingsScreen
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.glassGround
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Settings and Search, both built on the kit's FloatingFrame, at their FIRST frame (requests.md point 76): the test
 * clock is stopped before the content is set, so no frame runs after the first layout (a top height written by
 * onSizeChanged would wait for one), and the layout is asserted: the topmost row of the page starts at or below the
 * bottom of its top. Then the same once the clock has run (waitForIdle's settled state, reached by advancing the
 * held clock). The clock held as ComposeUiTest's mainClock with autoAdvance off, the bounds read from the semantics
 * nodes (positionInRoot), as Compose's testing guide reads them.
 * Ported from https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/ComposeUiTest.kt#waitForIdle
 * https://developer.android.com/develop/ui/compose/testing/synchronization
 * not ported: waitUntil, awaitIdle, runOnIdle, runOnUiThread, runWithoutImplicitWait and the idling resources (the
 * clock is driven by hand here), the pictures of the first frame (the Settings and Search screenshot tests picture
 * them settled), the tablet and night (one phone by day is where a row under the top showed).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FirstFrameTest : ScreenshotBase() {

    // Settings reads its stores through Koin, and Search's post cards ask it too: the app's own module, as the
    // Settings and Search screenshot tests start it.
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() {
        compose.mainClock.autoAdvance = true
        stopKoin()
    }

    // The page drawn with the clock stopped: only the first composition and the first layout have run. The frame is
    // ScreenshotBase's (FrontrTheme, the quiet glass look, its ground and the readable column).
    private fun firstFrame(body: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        compose.mainClock.autoAdvance = false
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                FrontrTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                        Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                            ReadableScroll { body() }
                        }
                    }
                }
            }
        }
    }

    // The lowest edge of the top's parts, read in the merged tree where a title's heading and its text are one node.
    private fun bottomOf(top: List<SemanticsMatcher>): Float =
        top.flatMap { compose.onAllNodes(it).fetchSemanticsNodes() }
            .filter { it.size.height > 0 }
            .maxOf { it.positionInRoot.y + it.size.height }

    // The top of the highest row named. A heading is the page's title, never a row.
    private fun firstRowTop(rows: List<SemanticsMatcher>): Float =
        rows.flatMap { compose.onAllNodes(it and !SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading), useUnmergedTree = true).fetchSemanticsNodes() }
            .filter { it.size.height > 0 }
            .minOf { it.positionInRoot.y }

    private fun assertClear(page: String, moment: String, top: List<SemanticsMatcher>, rows: List<SemanticsMatcher>) {
        val bottom = bottomOf(top)
        val first = firstRowTop(rows)
        println("FirstFrameTest $page $moment: first row top $first, top's bottom $bottom")
        assertTrue("$page, $moment: the first row's top $first is above the top's bottom $bottom", first >= bottom)
    }

    private fun check(page: String, top: List<SemanticsMatcher>, rows: List<SemanticsMatcher>) {
        assertClear(page, "first frame", top, rows)
        compose.mainClock.advanceTimeBy(500L)
        assertClear(page, "settled", top, rows)
    }

    // Settings on a phone: its bare title, then the sections' rows.
    @Test
    fun settings() {
        firstFrame { SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {}) }
        val sections = listOf("Appearance", "Media", "Reading", "Background updates", "Storage", "Subreddits", "Support", "About")
            .map { hasText(it) }
        check("settings", listOf(hasText("Settings") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)), sections)
    }

    // Saved posts that carry the typed word, as SearchScreenshotTest's.
    private val results = listOf(
        Post(
            id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan",
            text = "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock.",
            publishedAtMillis = FIXED_NOW - 2 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/",
            stats = PostStats(replies = 128, likes = 9_300)
        ),
        Post(
            id = "t3_1fghij", authorHandle = "grapheneos", authorName = "r/GrapheneOS", relatedHandle = "strcat",
            text = "Release notes for the latest build\n\nBuilt on the Android Open Source Project.",
            publishedAtMillis = FIXED_NOW - 26 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/GrapheneOS/comments/1fghij/release_notes_for_the_latest_build/",
            stats = PostStats(replies = 41, likes = 2_100)
        )
    )

    // Search with "android" typed: "Search" and the field are the top, the cards the rows.
    @Test
    fun search() {
        firstFrame {
            SearchContent(
                state = SearchUiState(query = "android", loaded = true, savedCount = 1_204, results = results),
                typed = "android",
                showCounts = true,
                onQueryChange = {},
                onOpenPost = {},
                onOpenFeed = {},
                onDownload = { _, _ -> },
                focusRequest = false
            )
        }
        val top = listOf(hasText("Search") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading), hasSetTextAction())
        val cards = listOf("Android 17 beta 2 is out", "Release notes for the latest build").map { hasText(it, substring = true) }
        check("search", top, cards)
    }
}
