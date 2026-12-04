package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.activity.compose.setContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.PostStats
import com.frontr.app.core.model.TextRange
import com.frontr.app.di.appModule
import com.frontr.app.feature.feed.SensitiveCommunity
import com.frontr.app.feature.post.PostPage
import com.frontr.app.feature.post.SensitivePost
import com.frontr.app.feature.post.ThreadState
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.rememberInlineTarget
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What Reddit's marks change on screen (requests.md point 60), drawn by the real composables over fixed data, neutral
 * words only: a spoiler's card closed and shown, its post page closed and shown, a comment with an inline spoiler
 * covered and shown, and the two pages that say a post or a community is marked sensitive. Each on a phone and a tablet
 * by day and by night, then at 200 % text and on a 360 dp phone; then Show tapped on the real card.
 * Set up as https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * (Koin with the app's module, the capture ScreenshotBase's), the page as PostPageScreenshotTest draws it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SpoilerScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // A spoiler with a body, a picture and nothing else; a plain post under it, to see the two side by side.
    private val spoiler = Post(
        id = "t3_sp0001",
        authorHandle = "movies",
        authorName = "r/Movies",
        relatedHandle = "filmgoer",
        text = "The ending of the new space film, explained\n\nThe last scene shows who built the station, and why the crew " +
            "never came back to it.",
        publishedAtMillis = FIXED_NOW - 3 * 60 * 60 * 1000L,
        permalink = "https://www.reddit.com/r/Movies/comments/sp0001/the_ending/",
        media = listOf(MediaItem("https://preview.redd.it/example.jpg", "https://i.redd.it/example.jpg", MediaType.PHOTO)),
        stats = PostStats(replies = 214, likes = 3_400),
        spoiler = true
    )

    // A link post marked spoiler: its card waits under the pane too.
    private val spoilerLink = Post(
        id = "t3_sp0002",
        authorHandle = "books",
        authorName = "r/Books",
        relatedHandle = "reader",
        text = "Who wrote the letters in the third book",
        links = listOf("https://example.org/article"),
        publishedAtMillis = FIXED_NOW - 5 * 60 * 60 * 1000L,
        permalink = "https://www.reddit.com/r/Books/comments/sp0002/who_wrote_the_letters/",
        card = LinkCard(title = "example.org/article", description = null, destination = "example.org", imageUrl = null, url = "https://example.org/article"),
        stats = PostStats(replies = 18, likes = 260),
        spoiler = true
    )

    private val plain = DraftPosts[1]

    private fun comment(id: String, author: String, text: String, runs: List<TextRange>, depth: Int) = CommentLine.Reply(
        Post(
            id = id,
            authorHandle = author,
            authorName = "u/$author",
            text = text,
            publishedAtMillis = FIXED_NOW - 60 * 60 * 1000L,
            permalink = "https://www.reddit.com/r/Movies/comments/sp0001/the_ending/$id/",
            kind = PostKind.REPLY,
            stats = PostStats(likes = 40),
            spoilerRuns = runs
        ),
        depth
    )

    private val covered = "I did not expect the pilot to be the one who stayed behind on the station."
    private val lines = listOf(
        comment(
            "t1_s1", "filmgoer", covered,
            listOf(TextRange(covered.indexOf("the pilot"), covered.indexOf(" on the station"))), 0
        ),
        comment("t1_s2", "reader", "Same, the music in that scene is wonderful.", emptyList(), 1)
    )

    private fun ready(main: Post, comments: List<CommentLine>) = ThreadState.Ready(
        Conversation(ancestors = emptyList(), main = main, continuation = emptyList(), comments = comments, host = "www.reddit.com")
    )

    @Composable
    private fun Cards() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            PostCard(post = spoiler, onClick = {}, onOpenLink = {}, onDownload = {})
            PostCard(post = spoilerLink, onClick = {}, onOpenLink = {}, onDownload = {})
            PostCard(post = plain, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    @Composable
    private fun Page(main: Post = spoiler, comments: List<CommentLine> = lines) {
        PostPage(
            listState = rememberLazyListState(),
            post = main,
            thread = ready(main, comments),
            loadingMore = emptySet(),
            failedMore = emptySet(),
            onLoadMore = {},
            onOpenProfile = {},
            onOpenPost = {},
            onRetry = {},
            shareLink = main.permalink
        )
    }

    // Show on the first card, as the reader taps it.
    private val showFirst = {
        compose.onNodeWithTag("spoiler_${spoiler.id}").performClick()
        compose.waitForIdle()
    }

    // The covered words of the first comment, tapped.
    private val revealComment = {
        compose.onNodeWithTag("covered_t1_s1").performClick()
        compose.waitForIdle()
    }

    @Test
    fun cardClosed() = capture("spoiler_card_closed") { Cards() }

    @Test
    fun cardClosedEdge() = captureEdge("spoiler_card_closed") { Cards() }

    @Test
    fun cardShown() = capture("spoiler_card_shown", interact = showFirst) { Cards() }

    @Test
    fun cardShownEdge() = captureEdge("spoiler_card_shown", interact = showFirst) { Cards() }

    @Test
    fun pageClosed() = capture("spoiler_page_closed") { Page() }

    @Test
    fun pageClosedEdge() = captureEdge("spoiler_page_closed") { Page() }

    @Test
    fun pageShown() = capture("spoiler_page_shown", interact = {
        showFirst()
        revealComment()
    }) { Page() }

    @Test
    fun pageShownEdge() = captureEdge("spoiler_page_shown", interact = {
        showFirst()
        revealComment()
    }) { Page() }

    @Test
    fun sensitivePost() = capture("sensitive_post") { SensitivePost(Modifier.fillMaxSize()) }

    @Test
    fun sensitivePostEdge() = captureEdge("sensitive_post") { SensitivePost(Modifier.fillMaxSize()) }

    @Test
    fun sensitiveCommunity() = capture("sensitive_community") { SensitiveCommunity(isFollowing = false, onAction = {}, modifier = Modifier.fillMaxSize()) }

    @Test
    fun sensitiveCommunityEdge() = captureEdge("sensitive_community") { SensitiveCommunity(isFollowing = false, onAction = {}, modifier = Modifier.fillMaxSize()) }

    // Already followed: its one action is Unfollow.
    @Test
    fun sensitiveCommunityFollowed() = capture("sensitive_community_followed") { SensitiveCommunity(isFollowing = true, onAction = {}, modifier = Modifier.fillMaxSize()) }

    @Test
    fun sensitiveCommunityFollowedEdge() = captureEdge("sensitive_community_followed") { SensitiveCommunity(isFollowing = true, onAction = {}, modifier = Modifier.fillMaxSize()) }

    // Show on the real card: before it, neither the body nor the picture's save button is in the tree (nothing of the
    // media is composed, so nothing is requested); TalkBack reads the pane and the button; after it, both are there.
    @Test
    fun showOnTheRealCard() {
        compose.activity.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                    Cards()
                }
            }
        }
        compose.waitForIdle()
        val body = "The last scene shows who built the station"
        assertEquals(0, compose.onAllNodes(hasText(body, substring = true)).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodes(hasContentDescription("Save to Downloads")).fetchSemanticsNodes().size)
        compose.onNodeWithText("The ending of the new space film, explained").assertIsDisplayed()
        assertEquals(2, compose.onAllNodes(hasContentDescription("Spoiler, hidden")).fetchSemanticsNodes().size)
        compose.onAllNodes(hasContentDescription("Show spoiler"))[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText(body, substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Save to Downloads").assertIsDisplayed()
        // The other spoiler stays covered.
        assertEquals(1, compose.onAllNodes(hasContentDescription("Spoiler, hidden")).fetchSemanticsNodes().size)
    }

    // Point 88: with Settings' Sensitive communities on, a post Reddit marks reaches a card and waits under the same pane,
    // named "Sensitive", its community's letter for an avatar (its icon never fetched). Neutral words only; a plain post
    // under it. Drawn as this file's spoiler cards, the pane's Show as showOnTheRealCard taps it
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SpoilerScreenshotTest.kt#SpoilerScreenshotTest
    private val sensitive = Post(
        id = "t3_ns0001",
        authorHandle = "examples",
        authorName = "r/Examples",
        relatedHandle = "someone",
        text = "A post its community marks sensitive\n\nIts words and its picture wait under the pane until Show.",
        publishedAtMillis = FIXED_NOW - 2 * 60 * 60 * 1000L,
        permalink = "https://www.reddit.com/r/Examples/comments/ns0001/a_post/",
        avatarUrl = "https://styles.redditmedia.com/t5_1/styles/communityIcon_x.png",
        media = listOf(MediaItem("https://preview.redd.it/example2.jpg", "https://i.redd.it/example2.jpg", MediaType.PHOTO)),
        stats = PostStats(replies = 12, likes = 90),
        sensitive = true
    )

    @Composable
    private fun SensitiveCards() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            PostCard(post = sensitive, onClick = {}, onOpenLink = {}, onDownload = {})
            PostCard(post = plain, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    @Test
    fun sensitiveCardClosed() = capture("sensitive_card_closed") { SensitiveCards() }

    @Test
    fun sensitiveCardClosedEdge() = captureEdge("sensitive_card_closed") { SensitiveCards() }

    // Before Show neither the body nor the picture's save button is in the tree (nothing of the media is composed, so
    // nothing is requested), the avatar is the community's letter, TalkBack reads the pane; after Show both are there.
    @Test
    fun showOnTheSensitiveCard() {
        compose.activity.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                    PostCard(post = sensitive, onClick = {}, onOpenLink = {}, onDownload = {})
                }
            }
        }
        compose.waitForIdle()
        val body = "Its words and its picture wait under the pane"
        assertEquals(0, compose.onAllNodes(hasText(body, substring = true)).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodes(hasContentDescription("Save to Downloads")).fetchSemanticsNodes().size)
        compose.onNodeWithText("A post its community marks sensitive").assertIsDisplayed()
        compose.onNodeWithText("E").assertIsDisplayed()
        assertEquals(1, compose.onAllNodes(hasContentDescription("Sensitive, hidden")).fetchSemanticsNodes().size)
        compose.onAllNodes(hasContentDescription("Show sensitive"))[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText(body, substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Save to Downloads").assertIsDisplayed()
        assertEquals(0, compose.onAllNodes(hasContentDescription("Sensitive, hidden")).fetchSemanticsNodes().size)
    }

    // rememberInlineTarget passes a marked post's video by, as a spoiler's: the first playable post on screen is the
    // plain one under it, and a list of the marked one alone plays nothing.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/InlinePlayback.kt#rememberInlineTarget
    @Test
    fun inlinePlaybackSkipsAMarkedPost() {
        val video = listOf(MediaItem("https://preview.redd.it/example3.jpg", "https://v.redd.it/example/DASH_720.mp4", MediaType.VIDEO))
        val markedVideo = sensitive.copy(id = "t3_ns0002", media = video)
        val plainVideo = plain.copy(id = "t3_pv0001", media = video)
        val targets = mutableMapOf<Int, String?>()
        compose.activity.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                Column {
                    listOf(listOf(markedVideo, plainVideo), listOf(markedVideo)).forEachIndexed { at, posts ->
                        val listState = rememberLazyListState()
                        targets[at] = rememberInlineTarget(listState = listState, posts = posts, keyOf = { it.id }, paused = false)
                        LazyColumn(state = listState, modifier = Modifier.height(400.dp)) {
                            items(posts, key = { it.id }) { Spacer(Modifier.fillMaxWidth().height(150.dp)) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(plainVideo.id, targets[0])
        assertEquals(null, targets[1])
    }
}
