package com.frontr.app.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.PopularCountry
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.core.network.HostThrottle
import com.frontr.app.core.network.WebCookieJar
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.reddit.RedditApi
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.di.appModule
import com.frontr.app.feature.feed.FeedScreen
import com.frontr.app.feature.media.MediaViewer
import com.frontr.app.ui.component.LocalLeftHanded
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Points 100 and 101: a community's page with its Search action and its Media grid, a covered post in it, how the grid
 * asks for more, and the viewer with Share, then Open post from the grid. The real FeedScreen and MediaViewer, the
 * page's posts read from the disk and Reddit answered by an OkHttp interceptor, as
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/screenshot/ScrolledPagesScreenshotTest.kt#startKoinOnce
 * Every picture is a flat colour, Coil's own way of drawing a preview without the network:
 * https://coil-kt.github.io/coil/compose/#previews
 */
@OptIn(ExperimentalCoilApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class MediaScreenshotTest : ScreenshotBase() {

    // The older pages asked for, and what each holds: [older] gives a page by its number, none by default.
    private val asked = CopyOnWriteArrayList<String>()
    private var first: String = ""
    private var older: ((Int) -> String)? = null

    @Before
    fun startKoinOnce() {
        RuntimeEnvironment.getApplication().filesDir.listFiles()?.forEach { it.deleteRecursively() }
        val answered = module {
            single {
                val client = HttpClient(OkHttp) {
                    engine {
                        addInterceptor { chain ->
                            val url = chain.request().url.toString()
                            val page = if ("more-posts" in url) {
                                asked += url
                                older?.invoke(asked.size).orEmpty()
                            } else first
                            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                                .body(page.toResponseBody("text/html".toMediaType())).build()
                        }
                    }
                }
                RedditApi(client, HostThrottle(), get<RequestLog>(), { null }, WebCookieJar())
            }
        }
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule, answered)
        }
        save(posts)
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // Posts already on the disk; the page read when it opens brings the first of them again.
    private fun save(posts: List<Post>, handle: String = "android", name: String = "r/Android") {
        first = markup(posts.first().id.removePrefix("t3_"), posts.first().media.firstOrNull()?.downloadUrl)
        runBlocking { GlobalContext.get().get<FeedCache>().write(Feed(handle, name, posts, "www.reddit.com", FIXED_NOW)) }
    }

    private fun photo(n: Int) = MediaItem("https://preview.redd.it/$n.jpg", "https://i.redd.it/$n.jpg", MediaType.PHOTO)
    private val film = MediaItem("https://preview.redd.it/still.jpg", "https://v.redd.it/film/HLSPlaylist.m3u8", MediaType.VIDEO)
    private val gif = MediaItem("https://preview.redd.it/gif.jpg", "https://v.redd.it/gif/HLSPlaylist.m3u8", MediaType.GIF)

    private fun post(n: Int, media: List<MediaItem>, text: String = "Day $n with the new phone") = Post(
        id = "t3_1aaa0$n", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan", text = text,
        publishedAtMillis = FIXED_NOW - (n + 1) * 3_600_000L, permalink = "https://www.reddit.com/r/Android/comments/1aaa0$n/",
        media = media, stats = PostStats(replies = 2, likes = 40)
    )

    private val posts = listOf(
        listOf(photo(1), photo(2)), listOf(film), listOf(photo(3)), listOf(gif), listOf(photo(4), photo(5), photo(6))
    ).mapIndexed { n, media -> post(n, media) }

    // A post as Reddit writes it, a picture's when [image] is given, else a text's: SensitivePostsTest's own markup.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/data/repository/SensitivePostsTest.kt
    private fun markup(id: String, image: String? = null) =
        "<shreddit-post permalink=\"/r/Android/comments/$id/a/\" id=\"t3_$id\"\n" +
            "  class=\"block\" ${image?.let { "content-href=\"$it\" post-type=\"image\"" } ?: "post-type=\"text\""}\n" +
            "  created-timestamp=\"2026-11-08T10:00:00.000000+0000\" post-title=\"Post $id\"\n" +
            "  subreddit-name=\"Android\" subreddit-prefixed-name=\"r/Android\" author=\"someone\">\n" +
            "</shreddit-post>\n"

    private fun after(n: Int) =
        "<faceplate-partial src=\"/svc/shreddit/community-more-posts/best/?after=p$n&amp;t=DAY&amp;name=Android\"></faceplate-partial>"

    @Composable
    private fun Coloured(colour: Color, body: @Composable () -> Unit) =
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { ColorImage(colour.toArgb()) }, content = body)

    private var openedPost: String? = null
    private var searched: String? = null

    @Composable
    private fun Page(handle: String = "android") = Coloured(Color.Gray) {
        FeedScreen(handle = handle, onBack = {}, onOpenPost = { openedPost = it.id }, onOpenFeed = {}, onOpenSearch = { searched = it })
    }

    // The clock and the main looper stepped together, the answers read on IO threads in real time.
    private fun settle(millis: Long) {
        repeat((millis / 100).toInt()) {
            compose.mainClock.advanceTimeBy(100)
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            compose.waitForIdle()
            Thread.sleep(10)
        }
    }

    private fun waitFor(text: String) {
        repeat(100) {
            if (compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) return
            settle(100)
        }
        error("$text is not on screen")
    }

    // Compose's own waitUntil, its condition read at least 10 ms apart and the main looper's clock moved by 100 ms at each,
    // HostThrottle's 1.1 s between two pages running on it: no page asked for in 200 of them.
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-test/src/androidMain/kotlin/androidx/compose/ui/test/ComposeUiTest.android.kt#waitUntil
    // not ported: waitUntil (platform: Compose's test library, called here)
    private fun waitForPages() {
        var last = -1
        var quiet = 0
        compose.waitUntil(conditionDescription = "no page is asked for any more", timeoutMillis = 60_000) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            quiet = if (asked.size == last) quiet + 1 else 0
            last = asked.size
            quiet >= 200
        }
        compose.waitForIdle()
    }

    private fun openMedia() {
        waitFor("Media")
        settle(3_000)
        compose.onNodeWithText("Media").performClick()
        settle(1_000)
    }

    @Test
    fun grid() = capture("community_media", interact = {
        openMedia()
        // A film and a GIF say their kind.
        compose.onNodeWithText("Video", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("GIF", useUnmergedTree = true).assertExists()
        assertEquals(6, compose.onAllNodesWithContentDescription("Photo").fetchSemanticsNodes().size)
    }) { Page() }

    @Test
    fun gridEdge() = captureEdge("community_media", interact = ::openMedia, small200 = true) { Page() }

    // The posts under the same two buttons, at 200 % on the narrowest phone too.
    @Test
    fun postsEdge() = captureEdge("community_posts", interact = {
        waitFor("Media")
        settle(3_000)
    }, small200 = true) { Page() }

    @Test
    fun gridEmpty() {
        save(listOf(post(9, emptyList(), "Words alone")))
        capture("community_media_empty", phoneOnly = true, interact = {
            openMedia()
            waitFor("No media yet")
        }) { Page() }
    }

    // A spoiler and, the setting on, a marked post: one covered cell each, no picture of theirs; a tap opens the post,
    // where its pane has Show, never the viewer.
    @Test
    fun gridCovered() {
        GlobalContext.get().get<SettingsStore>().update { it.copy(showSensitive = true) }
        save(listOf(posts[0], posts[2].copy(spoiler = true), posts[4].copy(sensitive = true)))
        capture("community_media_covered", phoneOnly = true, interact = {
            openMedia()
            assertEquals(2, compose.onAllNodesWithContentDescription("Photo").fetchSemanticsNodes().size)
            compose.onNodeWithContentDescription("Spoiler").assertExists()
            openedPost = null
            compose.onNodeWithContentDescription("Sensitive").performClick()
            compose.waitForIdle()
            assertEquals("t3_1aaa04", openedPost)
            compose.onAllNodesWithContentDescription("Close").fetchSemanticsNodes().let { assertTrue("the viewer opened", it.isEmpty()) }
        }) { Page() }
    }

    // A tap opens the viewer on that media, which leads to its post.
    @Test
    fun aCellOpensTheViewer() {
        capture("community_media_viewer", window = true, phoneOnly = true, interact = {
            openMedia()
            compose.onAllNodesWithContentDescription("Photo")[1].performClick()
            settle(500)
            compose.onNodeWithText("2 / 2").assertExists()
            openedPost = null
            compose.onNodeWithContentDescription("Open post").performClick()
            settle(500)
            assertEquals("t3_1aaa00", openedPost)
            compose.onAllNodesWithContentDescription("Photo")[1].performClick()
            settle(500)
        }) { Page() }
    }

    // Popular has the same two views and its own Search.
    @Test
    fun popular() {
        save(posts, handle = PopularCountry.FEED, name = "r/popular")
        capture("popular_media", phoneOnly = true, interact = {
            openMedia()
            compose.onNodeWithContentDescription("Search").performClick()
            assertEquals("popular", searched)
        }) { Page(PopularCountry.FEED) }
    }

    // Search sits beside Follow, on the thumb's side when left-handed as the page's other actions.
    @Test
    fun searchSwapsWithTheHand() {
        listOf(false, true).forEach { left ->
            capture("community_search_action" + if (left) "_left" else "", phoneOnly = true, interact = {
                waitFor("Follow")
                settle(3_000)
                val search = compose.onNodeWithContentDescription("Search").fetchSemanticsNode().boundsInRoot.left
                val follow = compose.onAllNodesWithText("Follow").onFirst().fetchSemanticsNode().boundsInRoot.left
                assertEquals(left, follow < search)
                compose.onNodeWithContentDescription("Search").performClick()
                assertEquals("Android", searched)
            }) { CompositionLocalProvider(LocalLeftHanded provides left) { Page() } }
        }
    }

    // The page's own paging as the grid nears its end: a page of words alone does not ask for the next by itself, pages
    // of pictures go on until the grid is full.
    // https://raw.githubusercontent.com/Teskann/QuaX/master/lib/profile/media_grid/media_grid.dart#MediaGrid
    @Test
    fun aPageWithoutMediaAsksForNoOther() {
        first = markup("1aaa00", "https://i.redd.it/1.jpg") + after(0)
        older = { page -> (1..12).joinToString("") { markup("2w${page}a$it") } + after(page) }
        capture("community_media_words", phoneOnly = true, interact = {
            val opened = asked.size
            openMedia()
            waitForPages()
            // The page's own refresh reads two (FeedRepository.followOn), the grid one.
            val before = asked.size
            assertTrue("asked by itself: $asked", before - opened in 1..3)
            compose.onNodeWithText("Load older posts").performClick()
            waitForPages()
            assertEquals("asked by the button alone", before + 1, asked.size)
        }) { Page() }
    }

    @Test
    fun pagesOfPicturesFillTheGrid() {
        first = markup("1aaa00", "https://i.redd.it/1.jpg") + after(0)
        // Half of each page is words: the two pages of the refresh and the grid's first do not fill it.
        older = { page -> (1..12).joinToString("") { markup("2p${page}a$it", "https://i.redd.it/p$page-$it.jpg".takeIf { _ -> it % 2 == 0 }) } + after(page) }
        capture("community_media_filled", phoneOnly = true, interact = {
            openMedia()
            waitForPages()
            assertTrue("a full grid asks for no more: ${asked.size} pages", asked.size in 4..8)
            assertTrue(compose.onAllNodesWithText("Load older posts").fetchSemanticsNodes().isEmpty())
        }) { Page() }
    }

    @Composable
    private fun Viewer() = Coloured(Color.White) {
        MediaViewer(postId = "t3_1aaa00", media = listOf(photo(1), photo(2)), startIndex = 0, onDownload = {}, onDismiss = {})
    }

    // Share beside Save. What is sent, and what is refused, is ShareMediaTest's.
    @Test
    fun viewer() = capture("viewer_share", window = true, phoneOnly = true, interact = {
        listOf("Close", "Share", "Save to Downloads").forEach { compose.onNodeWithContentDescription(it).assertExists() }
        assertTrue(compose.onAllNodes(hasContentDescription("Open post")).fetchSemanticsNodes().isEmpty())
    }) { Viewer() }

    @Test
    fun viewerEdge() = captureEdge("viewer_share", window = true, small200 = true) { Viewer() }
}
