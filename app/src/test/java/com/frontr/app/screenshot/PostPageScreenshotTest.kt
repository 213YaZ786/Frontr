package com.frontr.app.screenshot

import android.view.View
import androidx.activity.compose.setContent
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.glassGround
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.robolectric.RuntimeEnvironment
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

    // The "none" page's post carries 0 comments, so its counts agree with the line where the comments would be.
    private val postWithoutComments = post.copy(stats = PostStats(replies = 0, likes = 9_300))

    private fun ready(comments: List<CommentLine>) = ThreadState.Ready(
        Conversation(ancestors = emptyList(), main = post, continuation = emptyList(), comments = comments, host = "www.reddit.com")
    )

    @Composable
    private fun Page(thread: ThreadState, shown: Post = post) {
        PostPage(
            listState = rememberLazyListState(),
            post = shown,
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

    // "Glass effects" off: stock Material 3 (Suite U19); withComments with ScreenshotBase's plain.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#withComments
    @Test
    fun withCommentsPlain() = capture("post_page_comments", plain = true) { Page(ready(lines)) }

    @Test
    fun none() = capture("post_page_none") { Page(ready(emptyList()), postWithoutComments) }

    @Test
    fun loading() = capture("post_page_loading") { Page(ThreadState.Loading) }

    // Scrolled by a real swipe up (point 78): every row shows up to the window's top, no band under the status bar.
    @Test
    fun scrolled() = capture("post_page_scrolled", interact = ::statusBarThenSwipe) { Page(ready(longLines)) }

    // A phone's status bar, 48 dp, sent to the page before the swipe, so what scrolls under it is seen.
    private fun statusBarThenSwipe() {
        val top = (48 * compose.activity.resources.displayMetrics.density).roundToInt()
        sendInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0))
        compose.waitForIdle()
        swipe()
    }

    // Ported from https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation-layout/src/androidDeviceTest/kotlin/androidx/compose/foundation/layout/WindowInsetsPaddingTest.kt#sendInsets
    // not ported: the rest of WindowInsetsPaddingTest (InsetsView, its padding tests, setUseTestInsets: internal to
    // foundation-layout), only sendInsets and dispatchApplyWindowInsets; the insets go to the activity's content view.
    private fun sendInsets(type: Int, sentInsets: Insets): WindowInsetsCompat {
        val insets = WindowInsetsCompat.Builder().setInsets(type, sentInsets).build()
        return dispatchApplyWindowInsets(insets)
    }

    private fun dispatchApplyWindowInsets(insets: WindowInsetsCompat): WindowInsetsCompat {
        return compose.runOnIdle {
            val windowInsets = insets.toWindowInsets()!!
            val view = compose.activity.findViewById<View>(android.R.id.content)
            val returnedInsets = view.dispatchApplyWindowInsets(windowInsets)
            WindowInsetsCompat.toWindowInsetsCompat(returnedInsets, view)
        }
    }

    // Enough comments for the page to scroll on the tablet too.
    private val longLines: List<CommentLine> = lines + (1..12).map { n ->
        CommentLine.Reply(comment("t1_d$n", "reader$n", "Updated last night, the new clock and the battery look fine so far.", n, 40 - n), n % 2)
    }

    // A real swipe up on the root, then idle, as the draft scrolls its page.
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/ScrollFullScreenDraftScreenshotTest.kt#swipe
    private fun swipe() {
        compose.onRoot().performTouchInput { swipeUp() }
        compose.waitForIdle()
    }

    @Test
    fun withCommentsEdge() = captureEdge("post_page_comments") { Page(ready(lines)) }

    @Test
    fun noneEdge() = captureEdge("post_page_none") { Page(ready(emptyList()), postWithoutComments) }

    @Test
    fun loadingEdge() = captureEdge("post_page_loading") { Page(ThreadState.Loading) }

    // 300 dp wide at 200 % text: the three actions no longer fit beside the counts and wrap under them, at the end.
    // Ported from ScreenshotBase.captureEdge, one more size
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/ScreenshotBase.kt#captureEdge
    @Test
    fun wrapEdge() {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            RuntimeEnvironment.setQualifiers("w300dp-h760dp-xhdpi")
            RuntimeEnvironment.setFontScale(2f)
            compose.activity.setContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    FrontrTheme(darkTheme = false, dynamicColor = false) {
                        val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                        CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                            Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                                ReadableScroll { Page(ready(lines)) }
                            }
                        }
                    }
                }
            }
            compose.waitForIdle()
            compose.onRoot().captureRoboImage(
                "src/test/screenshots/post_page_comments_edge_wrap.png",
                roborazziOptions = RoborazziOptions(
                    compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
                    recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
                )
            )
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }
}
