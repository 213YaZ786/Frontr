package com.frontr.app.screenshot

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.feature.post.PostPage
import com.frontr.app.feature.post.ThreadState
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
 * A post's own page as PostDetailScreen draws it (point 54): the real PostPage over fixed data, with no top capsule, the
 * post straight on the page, one heading and the comments with their thread lines. Three states, each on a phone and a
 * tablet by day and by night, then at 200 % text and on a 360 dp phone: post_page_comments, post_page_none,
 * post_page_loading. Koin is started with the app's module, since the page asks for the downloader and the settings.
 * Ported from PostCardScreenshotTest, as the draft test is
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostPageScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The page's post is the feed's first sample (128 comments).
    private val post = DraftPosts[0]

    // A comment has no title, no sub: its author is the name, only the time sits under it.
    private fun comment(id: String, author: String, text: String, hoursAgo: Int, likes: Int) = Post(
        id = id,
        authorHandle = author,
        authorName = "u/$author",
        text = text,
        publishedAtMillis = FIXED_NOW - hoursAgo * 60 * 60 * 1000L,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/$id/",
        kind = PostKind.REPLY,
        stats = PostStats(likes = likes)
    )

    private val lines: List<CommentLine> = listOf(
        CommentLine.Reply(comment("t1_c1", "strcat", "The clock is the first thing I noticed, and the battery drain is gone.", 1, 57), 0),
        CommentLine.Reply(comment("t1_c2", "pixelfan", "Same here. Did the gesture bar change as well?", 1, 12), 1),
        CommentLine.Reply(comment("t1_c3", "maintainer", "Release notes are linked in the sticky post.", 2, 31), 0)
    )

    private fun ready(comments: List<CommentLine>) = ThreadState.Ready(
        Conversation(ancestors = emptyList(), main = post, continuation = emptyList(), comments = comments, host = "www.reddit.com")
    )

    @Composable
    private fun Page(thread: ThreadState) {
        PostPage(
            listState = rememberLazyListState(),
            post = post,
            thread = thread,
            loadingMore = emptySet(),
            failedMore = emptySet(),
            onLoadMore = {},
            onOpenProfile = {},
            onOpenPost = {},
            onRetry = {},
            shareLink = post.permalink
        )
    }

    @Test
    fun withComments() = capture("post_page_comments") { Page(ready(lines)) }

    @Test
    fun none() = capture("post_page_none") { Page(ready(emptyList())) }

    @Test
    fun loading() = capture("post_page_loading") { Page(ThreadState.Loading) }

    @Test
    fun withCommentsEdge() = captureEdge("post_page_comments") { Page(ready(lines)) }

    @Test
    fun noneEdge() = captureEdge("post_page_none") { Page(ready(emptyList())) }

    @Test
    fun loadingEdge() = captureEdge("post_page_loading") { Page(ThreadState.Loading) }
}
