package com.frontr.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.QuotedPost
import com.frontr.app.di.appModule
import com.frontr.app.feature.post.PostPage
import com.frontr.app.feature.post.ThreadState
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 85: a post's title, body, link card and quote, a comment's text, and the names and handles take the direction
 * of their first strong letter, so an Arabic post is laid out from the right in a left-to-right app, a Latin one from
 * the left in a right-to-left app, and "u/name" stays whole in both.
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
 * not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified, valueOf, isSpecified, takeOrElse (the app needs
 * Content only).
 * Each text's direction read as androidx's own test reads it, getParagraphDirection(0):
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/androidDeviceTest/kotlin/androidx/compose/ui/text/ParagraphIntegrationTextDirectionTest.kt#unspecifiedTextDirection_withRtlLocale_resolvesToRtl
 * not ported: its locale cases (the app sets Content, which the locale does not decide while a strong letter is there)
 * Ported from MTGA's and LinkedOut's ContentDirectionTest (their points 80 and 71), set up as this app's
 * PostCardHeaderTapTest (Koin with the app's module, the theme and glass look around the card), each text's
 * TextLayoutResult read through its node's GetTextLayoutResult action.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ContentDirectionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The parser's text for a post: the title, a blank line, the body.
    private val arabic = Post(
        id = "t3_1arabc",
        authorHandle = "arabs",
        authorName = "r/arabs",
        relatedHandle = "omar_k",
        text = "أخبار اليوم\n\nتغطية مباشرة.",
        publishedAtMillis = 0L,
        permalink = "https://www.reddit.com/r/arabs/comments/1arabc/",
        card = LinkCard(
            title = "تقرير خاص",
            description = "أرقام العام.",
            destination = "aljazeera.net",
            imageUrl = null,
            url = "https://www.aljazeera.net/"
        ),
        quoted = QuotedPost(
            handle = "arabs",
            name = "r/arabs",
            text = "شكرا للفريق.",
            permalink = "https://www.reddit.com/r/arabs/comments/1arabd/"
        )
    )

    private val latin = Post(
        id = "t3_1latin",
        authorHandle = "android",
        authorName = "r/Android",
        relatedHandle = "pixelfan",
        text = "Beta 2 is out\n\nThe crew is on it.",
        publishedAtMillis = 0L,
        permalink = "https://www.reddit.com/r/Android/comments/1latin/"
    )

    private val arabicComment = Post(
        id = "t1_kl1arb",
        authorHandle = "layla_dz",
        authorName = "u/layla_dz",
        text = "شكرا على الخبر.",
        publishedAtMillis = 0L,
        permalink = "https://www.reddit.com/r/arabs/comments/1arabc/kl1arb/",
        kind = PostKind.REPLY
    )

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                FrontrTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(
                        LocalGlass provides look,
                        LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                        LocalLayoutDirection provides direction
                    ) {
                        content()
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun card(post: Post, direction: LayoutDirection = LayoutDirection.Ltr) = show(direction) {
        PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {}, onOpenUser = {})
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single()
    }

    // One short line on its own width: it ends at the right edge and leaves room on the left.
    private fun assertFromTheRight(layout: TextLayoutResult) {
        assertEquals(ResolvedTextDirection.Rtl, layout.getParagraphDirection(0))
        assertEquals(1, layout.lineCount)
        assertEquals(layout.size.width.toFloat(), layout.getLineRight(0), 1f)
        assertTrue("the line starts at ${layout.getLineLeft(0)} px", layout.getLineLeft(0) > 0f)
    }

    // One short line on its own width: it starts at the left edge and leaves room on the right.
    private fun assertFromTheLeft(layout: TextLayoutResult) {
        assertEquals(ResolvedTextDirection.Ltr, layout.getParagraphDirection(0))
        assertEquals(1, layout.lineCount)
        assertEquals(0f, layout.getLineLeft(0), 1f)
        assertTrue("the line ends at ${layout.getLineRight(0)} px", layout.getLineRight(0) < layout.size.width)
    }

    @Test
    fun anArabicPostIsLaidOutFromTheRight() {
        card(arabic)
        val card = arabic.card!!
        assertFromTheRight(layoutOf("أخبار اليوم"))
        assertFromTheRight(layoutOf("تغطية مباشرة."))
        assertFromTheRight(layoutOf(card.title))
        assertFromTheRight(layoutOf(card.description!!))
        assertFromTheRight(layoutOf(arabic.quoted!!.text))
    }

    @Test
    fun aLatinPostIsLaidOutFromTheLeft() {
        card(latin)
        assertFromTheLeft(layoutOf("Beta 2 is out"))
        assertFromTheLeft(layoutOf("The crew is on it."))
    }

    // An Arabic phone: the layout is right to left, a Latin post still reads from the left, an Arabic one from the
    // right, and the handle keeps its "u/" in front ("u/name", never "name/u"). One setContent per test, as the rule
    // allows. Each written as androidx's
    // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/androidDeviceTest/kotlin/androidx/compose/ui/text/ParagraphIntegrationTextDirectionTest.kt#unspecifiedTextDirection_withRtlLocale_resolvesToRtl
    @Test
    fun inARightToLeftLayoutALatinPostKeepsItsDirection() {
        card(latin, LayoutDirection.Rtl)
        assertFromTheLeft(layoutOf("The crew is on it."))
        assertEquals(ResolvedTextDirection.Ltr, layoutOf("u/pixelfan").getParagraphDirection(0))
        assertEquals(ResolvedTextDirection.Ltr, layoutOf("r/Android").getParagraphDirection(0))
    }

    // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/androidDeviceTest/kotlin/androidx/compose/ui/text/ParagraphIntegrationTextDirectionTest.kt#unspecifiedTextDirection_withRtlLocale_resolvesToRtl
    @Test
    fun inARightToLeftLayoutAnArabicPostKeepsItsHandleWhole() {
        card(arabic, LayoutDirection.Rtl)
        assertFromTheRight(layoutOf("تغطية مباشرة."))
        assertEquals(ResolvedTextDirection.Ltr, layoutOf("u/omar_k").getParagraphDirection(0))
    }

    // A comment's name line is its author, "u/name": whole in a right-to-left layout, its Arabic text from the right.
    @Test
    fun aCommentsAuthorStaysWholeInARightToLeftLayout() {
        card(arabicComment, LayoutDirection.Rtl)
        assertEquals(ResolvedTextDirection.Ltr, layoutOf("u/layla_dz").getParagraphDirection(0))
        assertFromTheRight(layoutOf(arabicComment.text))
    }

    // The post's own page: its title and body, a comment's text and its author.
    @Test
    fun thePostPageLaysOutArabicFromTheRight() {
        val lines = listOf(CommentLine.Reply(arabicComment, 0))
        show {
            PostPage(
                listState = rememberLazyListState(),
                post = arabic,
                thread = ThreadState.Ready(
                    Conversation(ancestors = emptyList(), main = arabic, continuation = emptyList(), comments = lines, host = "www.reddit.com")
                ),
                loadingMore = emptySet(),
                failedMore = emptySet(),
                onLoadMore = {},
                onOpenProfile = {},
                onOpenPost = {},
                onRetry = {},
                shareLink = arabic.permalink
            )
        }
        assertFromTheRight(layoutOf("أخبار اليوم"))
        assertFromTheRight(layoutOf("تغطية مباشرة."))
        assertFromTheRight(layoutOf(arabicComment.text))
        assertEquals(ResolvedTextDirection.Ltr, layoutOf("u/layla_dz").getParagraphDirection(0))
    }
}
