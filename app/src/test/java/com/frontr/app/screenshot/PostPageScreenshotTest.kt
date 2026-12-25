package com.frontr.app.screenshot

import android.view.View
import androidx.activity.compose.setContent
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import android.content.Intent
import com.frontr.app.core.link.SignedPackages
import org.junit.Assert.assertEquals
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.FrontrSurface
import com.frontr.app.data.settings.Settings
import com.frontr.app.data.settings.ThemeMode
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.robolectric.RuntimeEnvironment
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.PostStats
import com.frontr.app.data.mute.MutedWordStore
import com.frontr.app.di.appModule
import org.koin.core.context.GlobalContext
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
    private fun Page(thread: ThreadState, shown: Post = post, lastVisit: Long? = null) {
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
            shareLink = post.permalink,
            lastVisit = lastVisit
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

    // Point 81: two threads, replies up to three levels deep; a tap on the first top comment and one on the second
    // thread's reply of depth 2 fold them to their "u/name, +N" line (Jerboa's commentNodeItem, isExpanded), the
    // thread lines of depth 1 and 2 left in their colours.
    // https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
    private val threadLines: List<CommentLine> = listOf(
        CommentLine.Reply(comment("t1_f1", "strcat", "The clock is the first thing I noticed, and the battery drain is gone.", 1, 57), 0),
        CommentLine.Reply(comment("t1_f2", "pixelfan", "Same here. Did the gesture bar change as well?", 1, 12), 1),
        CommentLine.Reply(comment("t1_f3", "strcat", "It is thinner and it hides in games now.", 1, 9), 2),
        CommentLine.Reply(comment("t1_f4", "maintainer", "Release notes are linked in the sticky post.", 2, 31), 0),
        CommentLine.Reply(comment("t1_f5", "reader1", "The notes skip the new lock screen widgets.", 2, 8), 1),
        CommentLine.Reply(comment("t1_f6", "pixelfan", "They are in the second part of the notes.", 2, 6), 2),
        CommentLine.Reply(comment("t1_f7", "reader2", "Found them, thanks.", 2, 3), 3),
        CommentLine.Reply(comment("t1_f8", "reader3", "Waiting for the stable build before I update.", 3, 4), 1)
    )

    private fun foldTwo() {
        compose.onNodeWithText("The clock is the first thing I noticed, and the battery drain is gone.", useUnmergedTree = true).performClick()
        compose.onNodeWithText("They are in the second part of the notes.", useUnmergedTree = true).performClick()
        compose.waitForIdle()
    }

    @Test
    fun folded() = capture("post_page_folded", interact = ::foldTwo) { Page(ready(threadLines)) }

    @Test
    fun foldedEdge() = captureEdge("post_page_folded", interact = ::foldTwo) { Page(ready(threadLines)) }

    // A comment held: the kit's HoldMenu with Copy text and Share, the comment lifted over the blurred page. The menu
    // is a Dialog, so the picture is the window's, as PostMenuScreenshotTest's holdPost takes the post's.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostMenuScreenshotTest.kt#holdPost
    private fun holdComment() {
        compose.onNodeWithText("Same here. Did the gesture bar change as well?", useUnmergedTree = true).performTouchInput { longClick() }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    @Test
    fun commentMenu() = capture("post_page_comment_menu", interact = ::holdComment, window = true) { Page(ready(lines)) }

    // Point 99: the same with Language there, a debug sister signed as this app is: Translate after Share, the comment's
    // words sent to it. Installed as OurReadersCheckTest does:
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/core/link/OurReadersCheckTest.kt#OurReadersCheckTest
    private fun installLanguage() {
        SignedPackages.signThisApp(compose.activity, SignedPackages.OURS)
        SignedPackages.install("com.yaz.language.debug", SignedPackages.OURS)
        SignedPackages.addProcessText("com.yaz.language.debug")
    }

    @Test
    fun commentTranslate() {
        installLanguage()
        capture("post_page_comment_translate", interact = {
            holdComment()
            compose.onNodeWithText("Translate").performClick()
            repeat(30) { compose.mainClock.advanceTimeByFrame() }
            compose.waitForIdle()
            val sent = shadowOf(compose.activity.application).nextStartedActivity
            assertEquals(Intent.ACTION_PROCESS_TEXT, sent.action)
            assertEquals("Same here. Did the gesture bar change as well?", sent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT).toString())
            holdComment()
        }, window = true, phoneOnly = true) { Page(ready(lines)) }
    }

    @Test
    fun commentTranslateEdge() {
        installLanguage()
        captureEdge("post_page_comment_translate", interact = {
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Same here. Did the gesture bar change as well?"))
            holdComment()
        }, window = true, small200 = true) { Page(ready(lines)) }
    }

    // Point 83: Find in comments open, "battery" typed and Next tapped once: seven comments hold it, the second is the one
    // found (marked in the accent), the others in the app's own marks; then a word no comment holds, "No match".
    // Infinity's searchComment walks the comments the same way.
    // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/ViewPostDetailFragment.java#searchComment
    private val findLines: List<CommentLine> = listOf(
        CommentLine.Reply(comment("t1_g1", "strcat", "The battery drain is gone since the beta.", 1, 57), 0),
        CommentLine.Reply(comment("t1_g2", "pixelfan", "Battery life is better here too, about a day and a half.", 1, 12), 1),
        CommentLine.Reply(comment("t1_g3", "maintainer", "The release notes say nothing about the battery.", 2, 31), 0),
        CommentLine.Reply(comment("t1_g4", "reader1", "Mine lost 10 % of battery overnight, battery saver on.", 2, 8), 1),
        CommentLine.Reply(comment("t1_g5", "reader2", "The new clock is nice.", 2, 6), 0),
        CommentLine.Reply(comment("t1_g6", "reader3", "Does the battery widget show the case?", 3, 4), 0),
        CommentLine.Reply(comment("t1_g7", "reader4", "BATTERY health is in Settings now.", 3, 3), 1),
        CommentLine.Reply(comment("t1_g8", "reader5", "Adaptive battery learns faster.", 4, 2), 0)
    )

    private fun findBattery() {
        compose.onNodeWithContentDescription("Find in comments").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("battery")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Next match").performClick()
        compose.waitForIdle()
    }

    private fun findNothing() {
        compose.onNodeWithContentDescription("Find in comments").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("bootloader")
        compose.waitForIdle()
    }

    @Test
    fun find() = capture("post_page_find", interact = ::findBattery) { Page(ready(findLines)) }

    @Test
    fun findEdge() = captureEdge("post_page_find", interact = ::findBattery) { Page(ready(findLines)) }

    @Test
    fun findNone() = capture("post_page_find_none", interact = ::findNothing) { Page(ready(findLines)) }

    @Test
    fun findNoneEdge() = captureEdge("post_page_find_none", interact = ::findNothing) { Page(ready(findLines)) }

    // Point 83: the post last opened 90 minutes ago; the two comments written in the last hour carry the readers' new dot
    // at the end of their name line, the one of two hours ago none. ReadMarks' previous visit, per post.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/read/ReadMarks.kt#markReadIfOld
    @Test
    fun newComments() = capture("post_page_new_comments") { Page(ready(lines), lastVisit = FIXED_NOW - 90 * 60 * 1000L) }

    @Test
    fun newCommentsEdge() = captureEdge("post_page_new_comments") { Page(ready(lines), lastVisit = FIXED_NOW - 90 * 60 * 1000L) }

    // Point 85: comments written in Arabic under the Latin post, each laid out from the right by its first strong letter
    // on the comment's width (a short one sits on the right), a Latin reply between them from the left, every author's
    // "u/name" as it is. This class's comment() and Page reused, as withComments draws them.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#withComments
    private val arabicLines: List<CommentLine> = listOf(
        CommentLine.Reply(comment("t1_a1", "layla_dz", "تحديث ممتاز، البطارية تدوم أطول بكثير منذ النسخة التجريبية الأولى.", 1, 44), 0),
        CommentLine.Reply(comment("t1_a2", "strcat", "Same here, the clock is the first thing I noticed.", 1, 12), 1),
        CommentLine.Reply(comment("t1_a3", "omar_k", "شكرا.", 2, 5), 0)
    )

    @Test
    fun arabicComments() = capture("post_page_arabic_comments") { Page(ready(arabicLines)) }

    @Test
    fun arabicCommentsEdge() = captureEdge("post_page_arabic_comments") { Page(ready(arabicLines)) }

    // Point 93: "gesture" muted, the answer holding it is folded at its depth, the comments around it as they are. Muted
    // in the app's own store as Settings mutes a word, taken back after.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#withComments
    private fun withMuted(block: () -> Unit) {
        val store = GlobalContext.get().get<MutedWordStore>()
        store.addMutedWord("gesture")
        try {
            block()
        } finally {
            store.removeMutedWord("gesture")
        }
    }

    @Test
    fun mutedComment() = withMuted { capture("post_page_muted") { Page(ready(lines)) } }

    @Test
    fun mutedCommentEdge() = withMuted { captureEdge("post_page_muted") { Page(ready(lines)) } }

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
                    FrontrSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) {
                        ReadableScroll { Page(ready(lines)) }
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
