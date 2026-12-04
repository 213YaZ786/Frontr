package com.frontr.app.data.repository

import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.media.AutoMediaDownloader
import com.frontr.app.core.media.OfflineMedia
import com.frontr.app.data.marks.PostMarks
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.common.Outcome
import com.frontr.app.core.network.HostThrottle
import com.frontr.app.core.network.WebCookieJar
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.reddit.RedditApi
import com.frontr.app.sync.NewPosts
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * What Reddit marks NSFW never enters the app (requests.md point 60): the real FeedRepository, FeedCache,
 * TimelineRepository and RedditApi, over pages answered by an OkHttp interceptor instead of the network (no request
 * leaves the test). A marked post reaches no list (Home, a sub, Search, a post looked up), is never chosen for an
 * automatic download or a notification, and a copy stored before the mark was read goes at the next refresh; a
 * followed community marked sensitive brings nothing; a sensitive post opened by its link comes back empty.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/repository/FeedRepository.kt#FeedRepository
 * https://github.com/bluesky-social/social-app/blob/main/src/components/moderation/ContentHider.tsx#ContentHider (noOverride)
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [36])
class SensitivePostsTest {

    private var page = ""
    private val requested = mutableListOf<String>()

    private lateinit var accounts: AccountStore
    private lateinit var cache: FeedCache
    private lateinit var feeds: FeedRepository
    private lateinit var timeline: TimelineRepository
    private lateinit var postMarks: PostMarks
    private lateinit var offline: OfflineMedia

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        val log = RequestLog()
        // Every request is answered here with [page]: the test never reaches a network.
        val client = HttpClient(OkHttp) {
            engine {
                addInterceptor { chain ->
                    requested += chain.request().url.toString()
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
        val api = RedditApi(client, HostThrottle(), log, { null }, WebCookieJar())
        accounts = AccountStore(context)
        cache = FeedCache(context, log)
        postMarks = PostMarks(context)
        offline = OfflineMedia(context)
        feeds = FeedRepository(api, accounts, cache, postMarks, offline)
        timeline = TimelineRepository(accounts, feeds, cache)
    }

    private fun post(id: String, marks: String, minutes: Int) =
        "<shreddit-post permalink=\"/r/Examples/comments/$id/a/\" id=\"t3_$id\"\n" +
            "  class=\"block\" content-href=\"https://i.redd.it/$id.jpeg\" $marks\n" +
            "  created-timestamp=\"2026-11-30T10:${"%02d".format(minutes)}:00.000000+0000\" post-title=\"Post $id\"\n" +
            "  post-type=\"image\" subreddit-name=\"Examples\" subreddit-prefixed-name=\"r/Examples\" author=\"someone\">\n" +
            "</shreddit-post>\n"

    private fun pageData(isNsfw: Boolean) =
        "<reddit-page-data data=\"{&quot;subreddit&quot;:{&quot;id&quot;:&quot;t5_1&quot;,&quot;isNsfw&quot;:$isNsfw," +
            "&quot;communityIcon&quot;:&quot;https://styles.redditmedia.com/t5_1/styles/communityIcon_x.png&quot;}}\"></reddit-page-data>\n"

    /** A copy of [id] as a version before this change stored it: no mark, its media named. */
    private fun stored(id: String, minutes: Long) = Post(
        id = "t3_$id", authorHandle = "examples", authorName = "r/Examples", text = "Post $id",
        // 2026-11-30T10:00Z plus [minutes], as the page's posts are dated.
        publishedAtMillis = 1_796_032_800_000L + minutes * 60_000, permalink = "https://www.reddit.com/r/Examples/comments/$id/a/",
        media = listOf(MediaItem("https://i.redd.it/$id.jpeg", "https://i.redd.it/$id.jpeg", MediaType.PHOTO))
    )

    @Test
    fun `a marked post reaches no list, no download and no notification, and its stored copy goes`() = runBlocking {
        accounts.add("examples")
        // Stored before the mark was read: the marked post among two plain ones.
        cache.write(Feed("examples", "r/Examples", listOf(stored("bad1", 1), stored("ok1", 0)), "www.reddit.com", 1))
        val before = mapOf("examples" to NewPosts.snapshot(cache.read("examples")!!.posts))

        page = pageData(isNsfw = false) + post("bad1", "nsfw", 1) + post("bad2", "spoiler nsfw", 5) + post("ok2", "", 4) + post("sp1", "spoiler", 3)
        val merged = timeline.refresh()

        val ids = merged.posts.map { it.id }
        assertEquals(listOf("t3_ok2", "t3_sp1", "t3_ok1"), ids)
        assertTrue(merged.posts.none { it.sensitive })
        // Home read from the disk, Search, a post looked up by its id.
        assertEquals(ids, timeline.cached().posts.map { it.id })
        assertTrue(cache.allPosts().none { it.id.startsWith("t3_bad") })
        assertNull(cache.find("t3_bad1", "examples"))
        assertNull(cache.find("t3_bad2", null))
        assertFalse("t3_bad1" in cache.storedPostIds())
        // Automatic saving: neither the marked posts nor a spoiler's media before its Show.
        assertEquals(listOf("t3_ok1", "t3_ok2"), AutoMediaDownloader.selectFresh(merged.posts, since = 0, max = 10).map { it.id })
        // Notifications: what the sync would announce, read from the cache as SyncWorker does.
        val fresh = NewPosts.detect(before, mapOf("examples" to cache.read("examples")!!.posts), sinceMillis = 0)
        assertTrue(fresh.none { it.id.startsWith("t3_bad") })
        assertTrue(fresh.any { it.id == "t3_ok2" })
        // A sub's own page (FeedViewModel reads loadFeed, then the cache) holds none.
        val sub = feeds.loadFeed("examples") as Outcome.Success
        assertTrue(sub.value.posts.none { it.sensitive })
        assertTrue(cache.append(sub.value).posts.none { it.id.startsWith("t3_bad") })
    }

    @Test
    fun `a followed community marked sensitive brings nothing, its stored posts gone`() = runBlocking {
        accounts.add("examples")
        cache.write(Feed("examples", "r/Examples", listOf(stored("old1", 0)), "www.reddit.com", 1, avatarUrl = "https://styles.redditmedia.com/t5_1/x.png"))

        // Its posts carry no mark of their own: the community's does.
        page = pageData(isNsfw = true) + post("in1", "", 1) + post("in2", "", 2)
        val merged = timeline.refresh()

        assertTrue(merged.posts.isEmpty())
        val kept = cache.read("examples")!!
        assertTrue(kept.sensitive)
        assertTrue(kept.posts.isEmpty())
        assertNull(kept.avatarUrl)
        assertNull(kept.nextCursor)
        assertTrue(cache.allPosts().isEmpty())
        assertTrue(cache.storedPostIds().isEmpty())
        // Its page, opened, says so with nothing to draw.
        val sub = (feeds.loadFeed("examples") as Outcome.Success).value
        assertTrue(sub.sensitive)
        assertTrue(sub.posts.isEmpty())
        assertNull(sub.bannerUrl)
    }

    @Test
    fun `a sensitive post opened by its link comes back empty, a plain one whole`() = runBlocking {
        page = pageData(isNsfw = false) + post("bad3", "nsfw", 1)
        val marked = (feeds.loadConversation("t3_bad3") as Outcome.Success).value
        assertTrue(marked.sensitive)
        assertNull(marked.main)
        assertTrue(marked.comments.isEmpty())

        page = pageData(isNsfw = true) + post("in3", "", 1)
        assertTrue((feeds.loadConversation("t3_in3") as Outcome.Success).value.let { it.sensitive && it.main == null })

        page = pageData(isNsfw = false) + post("ok3", "spoiler", 1)
        val plain = (feeds.loadConversation("t3_ok3") as Outcome.Success).value
        assertFalse(plain.sensitive)
        assertTrue(plain.main!!.spoiler)
        // Nothing but Reddit's pages was asked for: no media address.
        assertTrue(requested.all { it.startsWith("https://www.reddit.com/") })
    }

    // Point 77: Liked, Archived and the media saved for offline reading keep their own copies, so a read that leaves a
    // post out drops those too (FeedRepository.forgetLeftOut), and a post still shown keeps them.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/repository/FeedRepository.kt#leaveOutSensitive
    private fun saveMedia(post: Post) =
        offline.fileFor(post.id, post.authorHandle, 0, post.media.first()).apply { writeText("saved") }

    private fun markAndSave(post: Post) {
        postMarks.toggleLike(post)
        postMarks.toggleArchive(post)
        saveMedia(post)
    }

    private suspend fun savedIds() = offline.entries().map { it.postId }.toSet()

    @Test
    fun `a liked and an archived copy of a post left out go with its saved media, a post shown keeps them`() = runBlocking {
        accounts.add("examples")
        markAndSave(stored("bad1", 1))
        markAndSave(stored("ok2", 4))

        page = pageData(isNsfw = false) + post("bad1", "nsfw", 1) + post("ok2", "", 4)
        timeline.refresh()

        val marks = postMarks.marks.value
        assertFalse(marks.isLiked("t3_bad1"))
        assertFalse(marks.isArchived("t3_bad1"))
        assertTrue(marks.isLiked("t3_ok2"))
        assertTrue(marks.isArchived("t3_ok2"))
        assertEquals(setOf("t3_ok2"), savedIds())
    }

    @Test
    fun `a community marked sensitive takes its liked and archived copies and its saved media`() = runBlocking {
        accounts.add("examples")
        // Not on the page read: the community's own mark takes it.
        markAndSave(stored("old3", 0))
        val elsewhere = stored("other1", 0).copy(authorHandle = "other", authorName = "r/Other")
        markAndSave(elsewhere)

        page = pageData(isNsfw = true) + post("in4", "", 1)
        timeline.refresh()

        val marks = postMarks.marks.value
        assertFalse(marks.isLiked("t3_old3"))
        assertFalse(marks.isArchived("t3_old3"))
        assertTrue(marks.isLiked("t3_other1"))
        assertTrue(marks.isArchived("t3_other1"))
        assertEquals(setOf("t3_other1"), savedIds())
    }

    @Test
    fun `a sensitive post opened by its link takes its liked and archived copies and its saved media`() = runBlocking {
        markAndSave(stored("bad4", 1))
        markAndSave(stored("ok4", 2))

        page = pageData(isNsfw = false) + post("bad4", "nsfw", 1)
        assertTrue((feeds.loadConversation("t3_bad4") as Outcome.Success).value.sensitive)
        page = pageData(isNsfw = false) + post("ok4", "", 2)
        assertFalse((feeds.loadConversation("t3_ok4") as Outcome.Success).value.sensitive)

        val marks = postMarks.marks.value
        assertFalse(marks.isLiked("t3_bad4"))
        assertFalse(marks.isArchived("t3_bad4"))
        assertTrue(marks.isLiked("t3_ok4"))
        assertTrue(marks.isArchived("t3_ok4"))
        assertEquals(setOf("t3_ok4"), savedIds())
    }

    // The start's sweep (requests.md point 76), as FrontrApplication runs it: posts stored by a version that did not
    // read the mark go once, the flag is set, and posts stored afterwards survive a second start. Liked and Archived
    // keep their copies. FrontrApplication.sweepStoredPosts, from the published clearSavedPosts:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#clearSavedPosts
    @Test
    fun `posts stored before the marks are dropped once, not twice`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val store = com.frontr.app.data.settings.SettingsStore(context)
        val marks = com.frontr.app.data.marks.PostMarks(context)
        cache.write(Feed("examples", "r/Examples", listOf(stored("old2", 0)), "www.reddit.com", 1))
        marks.toggleLike(stored("old2", 0))
        assertFalse(store.current.storedPostsSwept)

        com.frontr.app.FrontrApplication.sweepStoredPosts(store, cache)
        assertTrue(cache.allPosts().isEmpty())
        assertNull(cache.read("examples"))
        assertTrue(store.current.storedPostsSwept)
        assertTrue(com.frontr.app.data.settings.SettingsStore(context).current.storedPostsSwept)
        assertTrue(marks.marks.value.isLiked("t3_old2"))

        cache.write(Feed("examples", "r/Examples", listOf(stored("new1", 2)), "www.reddit.com", 1))
        com.frontr.app.FrontrApplication.sweepStoredPosts(store, cache)
        assertEquals(listOf("t3_new1"), cache.allPosts().map { it.id })
    }
}
