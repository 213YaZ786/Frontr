package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.link.RedditLink
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.QuotedPost
import com.frontr.app.di.appModule
import com.frontr.app.feature.feed.CommentCard
import com.frontr.app.feature.feed.ProfileHeader
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.PostCard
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
 * A Reddit user's page as FeedScreen lists it (requests.md point 53), with fixed data: the real ProfileHeader with its
 * u/ handle and no Follow, the real PostCard for a post and the real CommentCard for a comment, in the order of the
 * page. Its pictures are the draft's (UserPageDraftScreenshotTest), which this replaces as the screen's proof.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/UserPageDraftScreenshotTest.kt#UserPageDraftScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
 * not ported: FeedScreen (its pull, sort, footer and viewer need the network and a ViewModel; the list's rows are the screen's own)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class UserPageScreenshotTest : ScreenshotBase() {

    // PostCard reads the post marks through Koin.
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val comment = Post(
        id = "t1_c1",
        authorHandle = "r/android",
        authorName = "r/Android",
        text = "The new lock screen clock is the first thing I noticed, and the battery drain is gone on my phone.",
        publishedAtMillis = FIXED_NOW - 3 * 3_600_000L,
        permalink = "https://www.reddit.com/r/Android/comments/abc123/android_17_beta_2_is_out/comment/c1/",
        kind = PostKind.REPLY,
        quoted = QuotedPost("r/android", "Android 17 beta 2 is out", "", "https://www.reddit.com/r/Android/comments/abc123/android_17_beta_2_is_out/comment/c1/")
    )

    private fun feed(posts: List<Post>) = Feed(
        handle = RedditLink.userKey("pixelfan"),
        displayName = "pixelfan",
        posts = posts,
        fetchedFromHost = "www.reddit.com",
        fetchedAtMillis = FIXED_NOW
    )

    @Test
    fun page() = capture("user_page") { UserPage(feed(listOf(DraftPosts[0], comment, DraftPosts[2]))) }

    // A sub's page, followed (Follow drawn as Material's outlined button), "Glass effects" off: stock Material 3 (Suite
    // U19); page with a sub's feed and ScreenshotBase's plain.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/UserPageScreenshotTest.kt#page
    @Test
    fun subPagePlain() = capture("sub_page", plain = true) {
        UserPage(
            feed(listOf(DraftPosts[0], DraftPosts[2])).copy(handle = "android", displayName = "Android"),
            handle = "Android",
            isUser = false,
            following = true
        )
    }

    // Point 83: a community's page where the launcher can pin, "Add to home screen" before Follow among its actions, as
    // FeedScreen offers it (Infinity's ShortcutManager through androidx's ShortcutManagerCompat).
    // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/subreddit/shortcut/ShortcutManager.java#requestPinShortcut
    @Test
    fun subPageHome() = capture("sub_page_home") { SubPageHome() }

    @Test
    fun subPageHomeEdge() = captureEdge("sub_page_home") { SubPageHome() }

    @Composable
    private fun SubPageHome() = UserPage(
        feed(listOf(DraftPosts[0], DraftPosts[2])).copy(handle = "android", displayName = "Android", bio = "News about Android"),
        handle = "Android",
        isUser = false,
        onAddToHome = {}
    )

    @Test
    fun empty() = capture("user_page_empty") { UserPage(feed(emptyList())) }

    @Test
    fun pageEdge() = captureEdge("user_page") { UserPage(feed(listOf(DraftPosts[0], comment, DraftPosts[2]))) }

    @Test
    fun emptyEdge() = captureEdge("user_page_empty") { UserPage(feed(emptyList())) }

    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
    @Composable
    private fun UserPage(
        feed: Feed,
        handle: String = "pixelfan",
        isUser: Boolean = true,
        following: Boolean = false,
        onAddToHome: (() -> Unit)? = null
    ) {
        val readable = LocalReadableInset.current
        val header: @Composable () -> Unit = {
            ProfileHeader(
                handle = handle,
                isUser = isUser,
                name = feed.displayName,
                feed = feed,
                isFollowing = following,
                onToggleFollow = {},
                onOpenAvatar = {},
                onOpenBanner = {},
                onAddToHome = onAddToHome
            )
        }
        if (feed.posts.isEmpty()) {
            Column(Modifier.fillMaxSize()) {
                header()
                EmptyZone(title = "No posts or comments yet", message = "", modifier = Modifier.weight(1f))
            }
            return
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "header") { header() }
            items(feed.posts, key = { it.id }) { post ->
                if (post.kind == PostKind.REPLY) {
                    CommentCard(post, onClick = {}, modifier = Modifier.padding(horizontal = readable))
                } else {
                    PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {}, modifier = Modifier.padding(horizontal = readable))
                }
            }
        }
    }
}
