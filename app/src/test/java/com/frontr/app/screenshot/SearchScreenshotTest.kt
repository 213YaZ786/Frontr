package com.frontr.app.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.feature.search.SearchContent
import com.frontr.app.feature.search.SearchUiState
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The real Search screen (point 55): SearchContent, the stateless part SearchScreen calls, over fixed data: the field
 * empty, "android" typed with three matches (PostCard marks the typed words with MarkedText), "zzzz" typed with no match.
 * Pictures search_screen_empty, search_screen_typed, search_screen_nomatch, each on a phone and a tablet by day and by
 * night, then search_screen_*_edge_font200 and _edge_narrow. Koin is started with the app's module, as the post cards ask
 * for it.
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * not ported: the view model, the focus request (no keyboard on the JVM), the media viewer and the downloader
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SearchScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The bar's height is measured after the first frame: frames are given before the picture.
    private fun settle() {
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // Saved posts that carry the word, Reddit's way: the title, a blank line, the body.
    private val results = listOf(
        Post(
            id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan",
            text = "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock. Android users reported " +
                "battery drain on the first one and it is fixed.",
            publishedAtMillis = FIXED_NOW - 2 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/",
            stats = PostStats(replies = 128, likes = 9_300)
        ),
        Post(
            id = "t3_1fghij", authorHandle = "grapheneos", authorName = "r/GrapheneOS", relatedHandle = "strcat",
            text = "Release notes for the latest build\n\nBuilt on the Android Open Source Project, with the same fixes.",
            publishedAtMillis = FIXED_NOW - 26 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/GrapheneOS/comments/1fghij/release_notes_for_the_latest_build/",
            stats = PostStats(replies = 41, likes = 2_100)
        ),
        Post(
            id = "t3_1pqrst", authorHandle = "linux", authorName = "r/linux", relatedHandle = "maintainer",
            text = "A good week for Android and the people building in the open\n\nThank you to every maintainer.",
            publishedAtMillis = FIXED_NOW - 3 * 24 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/linux/comments/1pqrst/a_good_week_for_android_and_the_people_building_in_the_open/",
            stats = PostStats(replies = 20, likes = 1_450)
        )
    )

    @Composable
    private fun Search(typed: String, found: List<Post>) {
        SearchContent(
            state = SearchUiState(query = typed, loaded = true, savedCount = 1_204, results = found),
            typed = typed,
            showCounts = true,
            onQueryChange = {},
            onOpenPost = {},
            onOpenFeed = {},
            onDownload = { _, _ -> },
            focusRequest = false
        )
    }

    @Test
    fun empty() = capture("search_screen_empty", interact = ::settle) { Search("", emptyList()) }

    @Test
    fun typed() = capture("search_screen_typed", interact = ::settle) { Search("android", results) }

    @Test
    fun nomatch() = capture("search_screen_nomatch", interact = ::settle) { Search("zzzz", emptyList()) }

    @Test
    fun emptyEdge() = captureEdge("search_screen_empty", interact = ::settle) { Search("", emptyList()) }

    @Test
    fun typedEdge() = captureEdge("search_screen_typed", interact = ::settle) { Search("android", results) }

    @Test
    fun nomatchEdge() = captureEdge("search_screen_nomatch", interact = ::settle) { Search("zzzz", emptyList()) }

    // Point 82 (4): the field empty over the recent searches, the newest first, the longest one a whole question; then
    // the same in Arabic, right to left. Written as this class's empty() above, the list given to SearchContent as
    // Now in Android's RecentSearchesBodyPreview gives its queries
    // (https://github.com/android/nowinandroid/blob/main/feature/search/impl/src/main/kotlin/com/google/samples/apps/nowinandroid/feature/search/impl/SearchScreen.kt#RecentSearchesBodyPreview).
    private val recentSearchQueries = listOf(
        "android 17 beta", "grapheneos", "how to sideload an app on android without the play store and keep it updated",
        "pixel battery drain", "linux"
    )

    private val arabicQueries = listOf("أندرويد ١٧ تجريبي", "غرافين", "كيف أثبت تطبيقا دون متجر بلاي وأبقيه محدثا", "بطارية")

    @Composable
    private fun Recent(queries: List<String>, author: String? = null) {
        SearchContent(
            state = SearchUiState(query = "", loaded = true, savedCount = 1_204, results = emptyList()),
            typed = "",
            showCounts = true,
            onQueryChange = {},
            onOpenPost = {},
            onOpenFeed = {},
            onDownload = { _, _ -> },
            focusRequest = false,
            recentSearchQueries = queries,
            author = author
        )
    }

    // Point 101: Search opened from a community, its field naming it, over the same recent searches; the longest name
    // Reddit allows at 200 % and on the narrowest phones. Bluesky's ProfileSearchScreen gives its field the same words:
    // https://raw.githubusercontent.com/bluesky-social/social-app/main/src/screens/Profile/ProfileSearch.tsx#ProfileSearchScreen
    @Test
    fun community() = capture("search_community", interact = ::settle) { Recent(recentSearchQueries, "Android") }

    @Test
    fun communityEdge() = captureEdge("search_community", interact = ::settle, small200 = true) { Recent(recentSearchQueries, "explainlikeimfive2026") }

    @Test
    fun recent() = capture("search_recent", interact = ::settle) { Recent(recentSearchQueries) }

    @Test
    fun recentEdge() = captureEdge("search_recent", interact = ::settle) { Recent(recentSearchQueries) }

    @Test
    fun recentArabic() = capture("search_recent_arabic", interact = ::settle) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Recent(arabicQueries) }
    }
}
