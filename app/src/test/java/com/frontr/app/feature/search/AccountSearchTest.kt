package com.frontr.app.feature.search

import android.os.Looper
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.PopularCountry
import com.frontr.app.core.model.Post
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.navigation.Routes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Point 101, Search opened from a community's page: its own posts alone are searched, in any letter case of its name,
 * Popular's being the ones its page holds, and the recent searches are the same list. Bluesky's ProfileSearchScreen
 * gives the search a fixed author:
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/screens/Profile/ProfileSearch.tsx#ProfileSearchScreen
 * The view model built from its parts as RecentSearchesTest builds it:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/feature/search/RecentSearchesTest.kt#setUp
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [36])
class AccountSearchTest {

    private val context get() = RuntimeEnvironment.getApplication()

    private fun post(n: Int, sub: String) = Post(
        id = "t3_1aaaa$n", authorHandle = sub.lowercase(), authorName = "r/$sub", text = "Artemis on the pad",
        publishedAtMillis = 1_750_000_000_000 + n, permalink = "https://www.reddit.com/r/$sub/comments/1aaaa$n/"
    )

    private fun found(author: String?): List<String> {
        context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        val cache = FeedCache(context, RequestLog())
        runBlocking {
            cache.write(Feed("space", "r/space", listOf(post(2, "space")), "www.reddit.com", 0))
            cache.write(Feed("nasa", "r/nasa", listOf(post(3, "nasa")), "www.reddit.com", 0))
            cache.write(Feed(PopularCountry.FEED, "r/popular", listOf(post(4, "pics"), post(5, "space")), "www.reddit.com", 0))
        }
        val model = SearchViewModel(cache, SettingsStore(context), author)
        // The state is read while someone looks at it, as the page does.
        val seen: Job = CoroutineScope(Dispatchers.Default).launch { model.state.collect {} }
        model.setQuery("artemis")
        repeat(300) {
            shadowOf(Looper.getMainLooper()).idle()
            if (model.state.value.loaded && model.state.value.query == "artemis") {
                seen.cancel()
                return model.state.value.results.map { it.id.last().toString() }
            }
            Thread.sleep(10)
        }
        seen.cancel()
        error("no results")
    }

    @Test
    fun `a community's search finds its own posts alone, wherever they were read`() {
        assertEquals(setOf("2", "5"), found("Space").toSet())
        assertEquals(listOf("3"), found("nasa"))
        assertEquals(setOf("2", "3", "4", "5"), found(null).toSet())
    }

    @Test
    fun `Popular's search finds what its page holds`() = assertEquals(setOf("4", "5"), found("popular").toSet())

    @Test
    fun `the route carries the community`() = assertEquals("search?author=Android", Routes.profileSearch("Android"))

    @Test
    fun `a search made there is in the one list of recent searches`() {
        context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        val store = SettingsStore(context)
        SearchViewModel(FeedCache(context, RequestLog()), store, "space").onSearchTriggered("artemis")
        assertEquals(listOf("artemis"), SearchViewModel(FeedCache(context, RequestLog()), store).recentSearchQueries.value)
    }
}
