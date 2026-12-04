package com.frontr.app.data.repository

import android.os.Looper
import com.frontr.app.core.common.Outcome
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.media.AutoMediaDownloader
import com.frontr.app.core.media.OfflineMedia
import com.frontr.app.core.model.FeedSort
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.network.HostThrottle
import com.frontr.app.core.network.WebCookieJar
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.marks.PostMarks
import com.frontr.app.data.read.PostVisits
import com.frontr.app.data.read.ReadMarks
import com.frontr.app.data.reddit.RedditApi
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.feature.accounts.AccountsViewModel
import com.frontr.app.feature.feed.FeedViewModel
import com.frontr.app.feature.post.PostDetailViewModel
import com.frontr.app.feature.post.ThreadState
import com.frontr.app.feature.timeline.isPostAllowed
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.Collections

/**
 * Settings' "Sensitive communities" (requests.md point 88), at each place that reads it, off, then on, then off again:
 * the real SettingsStore, RedditApi, FeedCache, FeedRepository and TimelineRepository, and the view models of a
 * community's page, the post page and Subreddits, over pages answered by an OkHttp interceptor (no request leaves the
 * test). Off is point 60's behaviour; on, what Reddit marks comes in and is stored, a marked community can be
 * followed, a marked post's page opens, and nothing of its media is fetched or saved without a tap.
 * Set up as https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/data/repository/SensitivePostsTest.kt
 * The setting as Infinity's allowNSFW, read where posts are filtered:
 * https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/postfilter/PostFilter.java#L140-L142
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [36])
class SensitiveSettingTest {

    private var page = ""
    private val requested: MutableList<String> = Collections.synchronizedList(mutableListOf())

    private val context get() = RuntimeEnvironment.getApplication()
    private lateinit var settings: SettingsStore
    private lateinit var accounts: AccountStore
    private lateinit var cache: FeedCache
    private lateinit var feeds: FeedRepository
    private lateinit var timeline: TimelineRepository
    private lateinit var postMarks: PostMarks
    private lateinit var offline: OfflineMedia

    @Before
    fun setUp() {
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
        settings = SettingsStore(context)
        // As di/AppModule.kt hands the setting to each of them: read at each use.
        val shown = { settings.current.showSensitive }
        val api = RedditApi(client, HostThrottle(), log, { null }, WebCookieJar(), shown)
        accounts = AccountStore(context)
        cache = FeedCache(context, log, { 0 }, shown)
        postMarks = PostMarks(context)
        offline = OfflineMedia(context)
        feeds = FeedRepository(api, accounts, cache, postMarks, offline, shown)
        timeline = TimelineRepository(accounts, feeds, cache)
    }

    private fun show(on: Boolean) = settings.update { it.copy(showSensitive = on) }

    private fun post(id: String, marks: String, minutes: Int) =
        "<shreddit-post permalink=\"/r/Examples/comments/$id/a/\" id=\"t3_$id\"\n" +
            "  class=\"block\" content-href=\"https://i.redd.it/$id.jpeg\" $marks\n" +
            "  created-timestamp=\"2026-11-30T10:${"%02d".format(minutes)}:00.000000+0000\" post-title=\"Post $id\"\n" +
            "  post-type=\"image\" subreddit-name=\"Examples\" subreddit-prefixed-name=\"r/Examples\" author=\"someone\">\n" +
            "</shreddit-post>\n"

    private fun pageData(isNsfw: Boolean) =
        "<reddit-page-data data=\"{&quot;subreddit&quot;:{&quot;id&quot;:&quot;t5_1&quot;,&quot;isNsfw&quot;:$isNsfw," +
            "&quot;communityIcon&quot;:&quot;https://styles.redditmedia.com/t5_1/styles/communityIcon_x.png&quot;}}\"></reddit-page-data>\n"

    /** A copy of [id] as Liked, Archived and Saved media keep it. */
    private fun stored(id: String, minutes: Long) = Post(
        id = "t3_$id", authorHandle = "examples", authorName = "r/Examples", text = "Post $id",
        publishedAtMillis = 1_796_032_800_000L + minutes * 60_000, permalink = "https://www.reddit.com/r/Examples/comments/$id/a/",
        media = listOf(MediaItem("https://i.redd.it/$id.jpeg", "https://i.redd.it/$id.jpeg", MediaType.PHOTO))
    )

    private fun markAndSave(post: Post) {
        postMarks.toggleLike(post)
        postMarks.toggleArchive(post)
        offline.fileFor(post.id, post.authorHandle, 0, post.media.first()).writeText("saved")
    }

    private suspend fun savedIds() = offline.entries().map { it.postId }.toSet()

    private fun followed(handle: String) = accounts.accounts.value.any { it.handle.equals(handle, ignoreCase = true) }

    // The view models run on the main looper and read files on Dispatchers.IO: the looper is run until [until] holds,
    // as RecentSearchesTest idles it, for [ms] at most.
    // Whether [until] came to hold: a wait that runs out fails the test that asserts it.
    private fun settle(ms: Long = 5_000, until: () -> Boolean = { false }): Boolean {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            if (until()) return true
            Thread.sleep(10)
        }
        return false
    }

    @Test
    fun `off on a new install and on one that predates it, on once switched`() {
        assertFalse(settings.current.showSensitive)
        // settings.json as a version before point 88 wrote it: no key.
        File(context.filesDir, "settings.json").writeText("{\"keepPlace\": true, \"storedPostsSwept\": true}")
        assertFalse(SettingsStore(context).current.showSensitive)
        SettingsStore(context).update { it.copy(showSensitive = true) }
        assertTrue(SettingsStore(context).current.showSensitive)
    }

    @Test
    fun `a marked post is left out while off, comes in and is stored while on, and is left out again once off`() = runBlocking {
        accounts.add("examples")
        page = pageData(isNsfw = false) + post("bad1", "nsfw", 1) + post("ok1", "", 0)

        var merged = timeline.refresh()
        assertEquals(listOf("t3_ok1"), merged.posts.map { it.id })
        assertNull(cache.find("t3_bad1", null))

        show(true)
        merged = timeline.refresh()
        // Home, the sub's file, Search, a post looked up by its id: the marked post with its mark.
        assertEquals(listOf("t3_bad1", "t3_ok1"), merged.posts.map { it.id })
        assertTrue(merged.posts.first { it.id == "t3_bad1" }.sensitive)
        assertTrue(cache.read("examples")!!.posts.any { it.id == "t3_bad1" && it.sensitive })
        assertTrue(cache.allPosts().any { it.id == "t3_bad1" })
        assertNotNull(cache.find("t3_bad1", null))
        assertTrue("t3_bad1" in cache.storedPostIds())
        // Its media is never saved without a tap, as a spoiler's; and nothing but Reddit's pages was asked for.
        assertEquals(listOf("t3_ok1"), AutoMediaDownloader.selectFresh(merged.posts, since = 0, max = 10).map { it.id })
        assertTrue(requested.all { it.startsWith("https://www.reddit.com/") })

        // Off again: the next read is today's, from the disk and from Reddit.
        show(false)
        assertTrue(cache.read("examples")!!.posts.none { it.sensitive })
        assertNull(cache.find("t3_bad1", null))
        assertTrue(cache.allPosts().none { it.sensitive })
        merged = timeline.refresh()
        assertEquals(listOf("t3_ok1"), merged.posts.map { it.id })
        assertFalse("t3_bad1" in cache.storedPostIds())
    }

    @Test
    fun `a marked community is emptied while off, read with its liked copies kept while on, emptied again once off`() = runBlocking {
        accounts.add("examples")
        page = pageData(isNsfw = true) + post("in1", "", 1) + post("in2", "", 2)

        assertTrue(timeline.refresh().posts.isEmpty())
        assertTrue(cache.read("examples")!!.let { it.sensitive && it.posts.isEmpty() && it.avatarUrl == null })

        show(true)
        markAndSave(stored("old3", 0))
        val merged = timeline.refresh()
        assertEquals(setOf("t3_in1", "t3_in2"), merged.posts.map { it.id }.toSet())
        assertTrue(merged.posts.all { it.sensitive })
        val kept = cache.read("examples")!!
        assertTrue(kept.sensitive)
        assertEquals(2, kept.posts.size)
        // Its icon and banner are never kept: the header, its rows and its shortcut draw its letter, no banner.
        assertNull(kept.avatarUrl)
        assertNull(kept.bannerUrl)
        // Its own page (FeedViewModel shows what cache.append gives back): marked, with its posts, no icon.
        val sub = cache.append((feeds.loadFeed("examples") as Outcome.Success).value)
        assertTrue(sub.sensitive)
        assertEquals(2, sub.posts.size)
        assertNull(sub.avatarUrl)
        // Nothing of it is forgotten while on.
        assertTrue(postMarks.marks.value.isLiked("t3_old3"))
        assertTrue(postMarks.marks.value.isArchived("t3_old3"))
        assertEquals(setOf("t3_old3"), savedIds())

        // Off again: point 77, as today.
        show(false)
        assertTrue(timeline.refresh().posts.isEmpty())
        assertFalse(postMarks.marks.value.isLiked("t3_old3"))
        assertFalse(postMarks.marks.value.isArchived("t3_old3"))
        assertTrue(savedIds().isEmpty())
    }

    // RedditApi.feed: a marked community's first page without a post is read as marked while off (its page then says
    // so), and is a page Frontr could not read while on, as any sub's.
    @Test
    fun `a marked community's page without a post is marked while off, unread while on`() = runBlocking {
        page = pageData(isNsfw = true)
        val off = (feeds.loadFeed("examples") as Outcome.Success).value
        assertTrue(off.sensitive)
        assertTrue(off.posts.isEmpty())

        show(true)
        assertTrue(feeds.loadFeed("examples") is Outcome.Failure)
    }

    @Test
    fun `a marked post opened by its link is explained while off, opened with its mark while on`() = runBlocking {
        page = pageData(isNsfw = false) + post("bad3", "nsfw", 1)
        val off = (feeds.loadConversation("t3_bad3") as Outcome.Success).value
        assertTrue(off.sensitive)
        assertNull(off.main)

        show(true)
        markAndSave(stored("bad3", 1))
        val on = (feeds.loadConversation("t3_bad3") as Outcome.Success).value
        assertTrue(on.main!!.sensitive)
        // Its liked and archived copies and its saved media stay while on.
        assertTrue(postMarks.marks.value.isLiked("t3_bad3"))
        assertEquals(setOf("t3_bad3"), savedIds())
        assertTrue(requested.all { it.startsWith("https://www.reddit.com/") })
    }

    // PostDetailViewModel: the page says "marked sensitive" while off, and shows the post, marked, while on.
    @Test
    fun `the post page says why while off and opens while on`() {
        page = pageData(isNsfw = false) + post("bad5", "nsfw", 1)
        val viewModel = PostDetailViewModel(cache, feeds, PostVisits(context.filesDir), settings)

        viewModel.load("t3_bad5", null)
        assertTrue(settle { viewModel.state.value.thread is ThreadState.Ready })
        assertTrue(viewModel.state.value.sensitive)
        assertNull(viewModel.state.value.post)

        show(true)
        viewModel.reload()
        assertTrue(settle { viewModel.state.value.thread is ThreadState.Ready && viewModel.state.value.post != null })
        assertFalse(viewModel.state.value.sensitive)
        assertTrue(viewModel.state.value.post!!.sensitive)
    }

    // FeedViewModel.toggleFollow: a community its page data marks is refused while off, followed while on.
    @Test
    fun `a marked community's page refuses Follow while off and follows while on`() {
        page = pageData(isNsfw = true) + post("in5", "", 1)
        val viewModel = FeedViewModel(feeds, accounts, cache, ReadMarks(context.filesDir), settings)
        viewModel.load("examples")
        assertTrue(settle { viewModel.state.value.feed != null && !viewModel.state.value.loading })
        assertTrue(viewModel.state.value.feed!!.sensitive)

        viewModel.toggleFollow()
        assertFalse(followed("examples"))

        show(true)
        viewModel.toggleFollow()
        assertTrue(followed("examples"))
    }

    // AccountsViewModel: Search's offer (markedSensitive), Follow and the row's "Marked sensitive", off then on.
    @Test
    fun `Subreddits refuses a marked community while off, offers and follows it while on`() {
        page = pageData(isNsfw = true) + post("in6", "", 1)
        runBlocking { cache.append((feeds.loadFeed("examples") as Outcome.Success).value) }
        val viewModel = AccountsViewModel(accounts, cache, settings)

        assertTrue(runBlocking { viewModel.markedSensitive("examples") })
        viewModel.follow("examples", FeedSort.BEST, null)
        viewModel.follow("plain", FeedSort.BEST, null)
        assertTrue(settle { followed("plain") })
        settle(ms = 300)
        assertFalse(followed("examples"))

        show(true)
        assertFalse(runBlocking { viewModel.markedSensitive("examples") })
        viewModel.follow("examples", FeedSort.BEST, null)
        assertTrue(settle { followed("examples") })
        // Read again while on, its posts are stored: its row gives its last post's time, not "Marked sensitive".
        runBlocking { cache.append((feeds.loadFeed("examples") as Outcome.Success).value) }
        assertTrue(settle { viewModel.rows.value.any { it.handle == "examples" && it.lastPostMillis != null } })
        assertFalse(viewModel.rows.value.first { it.handle == "examples" }.sensitive)

        show(false)
        assertTrue(settle { viewModel.rows.value.first { it.handle == "examples" }.sensitive })
    }

    // Liked and Archived (TimelineScreen's views pass each copy through isPostAllowed, Infinity's filter line
    // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/postfilter/PostFilter.java#L136-L142):
    // a marked copy shows while on, is hidden once off, and is still in marks.json, so it shows again when the setting
    // comes back on. Its copies made as SensitivePostsTest's markAndSave makes them
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/data/repository/SensitivePostsTest.kt
    @Test
    fun `Liked and Archived hide a marked copy while off, without deleting it`() {
        val marked = stored("bad8", 1).copy(sensitive = true)
        val plain = stored("ok8", 0)
        listOf(marked, plain).forEach { postMarks.toggleLike(it); postMarks.toggleArchive(it) }

        show(true)
        val marks = postMarks.marks.value
        assertEquals(listOf("t3_bad8", "t3_ok8"), marks.liked.filter { isPostAllowed(it, settings.current.showSensitive) }.map { it.id }.sorted())
        show(false)
        assertEquals(listOf("t3_ok8"), marks.liked.filter { isPostAllowed(it, settings.current.showSensitive) }.map { it.id })
        assertEquals(listOf("t3_ok8"), marks.archived.filter { isPostAllowed(it, settings.current.showSensitive) }.map { it.id })
        // Hidden, not deleted.
        assertTrue(PostMarks(context).marks.value.isLiked("t3_bad8"))
        assertTrue(PostMarks(context).marks.value.isArchived("t3_bad8"))
    }

    // Saved media (SavedMediaViewModel, as published, its reload grouping the folder's entries
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/media/SavedMediaViewModel.kt#SavedMediaViewModel):
    // the files of a marked post are listed while on, not listed once off, and stay on disk.
    @Test
    fun `Saved media hides a marked post's files while off, without deleting them`() {
        accounts.add("examples")
        show(true)
        page = pageData(isNsfw = false) + post("bad9", "nsfw", 1) + post("ok9", "", 0)
        runBlocking { timeline.refresh() }
        listOf(stored("bad9", 1), stored("ok9", 0)).forEach { offline.fileFor(it.id, it.authorHandle, 0, it.media.first()).writeText("saved") }

        fun listed(): Set<String> {
            val viewModel = com.frontr.app.feature.media.SavedMediaViewModel(offline, cache, postMarks, settings)
            assertTrue(settle { !viewModel.state.value.loading })
            return viewModel.state.value.groups.flatMap { group -> group.posts.map { it.postId } }.toSet()
        }

        assertEquals(setOf("t3_bad9", "t3_ok9"), listed())
        show(false)
        assertEquals(setOf("t3_ok9"), listed())
        assertEquals(setOf("t3_bad9", "t3_ok9"), runBlocking { savedIds() })
        show(true)
        assertEquals(setOf("t3_bad9", "t3_ok9"), listed())
    }

    // NewPostNotifier: the shade has no Show, so a marked post's notification says "Sensitive post" under its community's
    // name and a spoiler's gives its title alone; neither title nor body of the marked post, nor the spoiler's body, is
    // in any notification (the post's own, its big text, the summary's lines). Read back through Robolectric's
    // https://github.com/robolectric/robolectric/blob/master/shadows/framework/src/main/java/org/robolectric/shadows/ShadowNotificationManager.java#getAllNotifications
    @Test
    fun `a notification never shows a marked post's words nor a spoiler's body`() {
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val marked = stored("bad10", 3).copy(text = "Marked title\n\nMarked body words", sensitive = true)
        val spoiler = stored("sp10", 2).copy(text = "Spoiler title\n\nSpoiler body words", spoiler = true)
        val plain = stored("ok10", 1).copy(text = "Plain title\n\nPlain body words")

        com.frontr.app.sync.NewPostNotifier(context).show(listOf(marked, spoiler, plain))

        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        val shown = shadowOf(manager).allNotifications.flatMap { notification ->
            val extras = notification.extras
            listOfNotNull(
                extras.getCharSequence(androidx.core.app.NotificationCompat.EXTRA_TITLE),
                extras.getCharSequence(androidx.core.app.NotificationCompat.EXTRA_TEXT),
                extras.getCharSequence(androidx.core.app.NotificationCompat.EXTRA_BIG_TEXT)
            ) + (extras.getCharSequenceArray(androidx.core.app.NotificationCompat.EXTRA_TEXT_LINES)?.toList() ?: emptyList())
        }.map { it.toString() }
        assertTrue(shown.isNotEmpty())
        assertTrue(shown.none { "Marked" in it })
        assertTrue(shown.none { "Spoiler body" in it })
        assertTrue(shown.any { it == "Sensitive post" })
        assertTrue(shown.any { it == "Spoiler title" })
        assertTrue(shown.any { "Plain body words" in it })
    }
}
