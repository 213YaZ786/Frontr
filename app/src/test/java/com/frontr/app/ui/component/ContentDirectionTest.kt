package com.frontr.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.QuotedPost
import com.frontr.app.data.reddit.RedditParser
import com.frontr.app.di.appModule
import com.frontr.app.feature.post.PostPage
import com.frontr.app.feature.post.ThreadState
import com.frontr.app.FrontrSurface
import com.frontr.app.data.settings.Settings
import com.frontr.app.data.settings.ThemeMode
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
 * Point 86: a quote's header is Bluesky's PostMeta row, the name (Reddit's thread title) and the handle two Texts, so an
 * Arabic name reads from the right with its "@r/sub" from the left beside it, the name at most 70 % of the row and the
 * handle shrinking first.
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
 * https://github.com/bluesky-social/social-app/blob/main/src/view/com/util/PostMeta.tsx#PostMeta
 * not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified, valueOf, isSpecified, takeOrElse (the app needs
 * Content only).
 * Each text's direction read as androidx's own test reads it, getParagraphDirection(0):
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/androidDeviceTest/kotlin/androidx/compose/ui/text/ParagraphIntegrationTextDirectionTest.kt#unspecifiedTextDirection_withRtlLocale_resolvesToRtl
 * not ported: its locale cases (the app sets Content, which the locale does not decide while a strong letter is there)
 * Ported from MTGA's and LinkedOut's ContentDirectionTest (their points 80 and 71), set up as this app's
 * PostCardHeaderTapTest (Koin with the app's module, the theme and glass look around the card), each text's
 * TextLayoutResult read through its node's GetTextLayoutResult action. The quote's cases, directionOf, boundsOf and
 * rootWidth are LinkedOut's (its point 72, local commit b8d21a0, itself MTGA's f56fa62), with Reddit's quote: a thread's
 * title as the name, its sub as the handle (RedditParser.profileComment).
 * not ported: LinkedOut's handle cases of the card, the post page and a profile (Frontr's "u/name" and "r/Sub" are read
 * in both layouts here since point 85).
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

    // Reddit's quote (RedditParser.profileComment): the thread's title in Arabic as the name, its sub as the handle.
    private val quoted = QuotedPost(
        handle = "r/books",
        name = "افتتاح مكتبة جديدة",
        text = "شكرا على الخبر.",
        permalink = "https://www.reddit.com/r/books/comments/1arabe/"
    )

    private val arabicQuoting = arabic.copy(id = "t3_1arabq", quoted = quoted)

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                FrontrSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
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

    // As LinkedOut's ContentDirectionTest (its point 72): a text's place in the window, the direction it asks for and
    // the window's width.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
    private fun boundsOf(text: String): Rect = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    // The direction a text from the network is laid out in, which it must ask as TextDirection.Content: the node's
    // GetTextLayoutResult lays the text out again with its style unresolved (androidx
    // ParagraphLayoutCache.slowCreateTextLayoutResultOrNull), where a text with no direction reads its first strong letter
    // too, so the paragraph's direction alone would not tell a Content text from one left to the layout's direction.
    private fun directionOf(text: String): ResolvedTextDirection {
        val layout = layoutOf(text)
        assertEquals("$text asks its own direction", TextDirection.Content, layout.layoutInput.style.textDirection)
        return layout.getParagraphDirection(0)
    }

    private fun rootWidth() = compose.onRoot().fetchSemanticsNode().boundsInRoot.width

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

    // Point 86, LinkedOut's aQuotesNameAndHandleTakeTheirOwnDirections: the quote's name and handle are two Texts (one
    // Text "name  @handle" would not be found by either alone), the Arabic name from the right, the handle from the left,
    // after the name on the layout's end side.
    // https://github.com/bluesky-social/social-app/blob/main/src/view/com/util/PostMeta.tsx#PostMeta
    @Test
    fun aQuotesNameAndHandleTakeTheirOwnDirections() {
        card(arabicQuoting)
        val handle = quoted.handle
        assertEquals(ResolvedTextDirection.Rtl, directionOf(quoted.name))
        assertEquals(ResolvedTextDirection.Ltr, directionOf(handle))
        assertTrue("the handle sits right of the name", boundsOf(handle).left >= boundsOf(quoted.name).right)
        assertFromTheRight(layoutOf(quoted.text))
    }

    @Test
    fun inARightToLeftLayoutAQuotesHandleFollowsItsNameOnTheLeft() {
        card(arabicQuoting, LayoutDirection.Rtl)
        val handle = quoted.handle
        assertEquals(ResolvedTextDirection.Rtl, directionOf(quoted.name))
        assertEquals(ResolvedTextDirection.Ltr, directionOf(handle))
        assertTrue("the handle sits left of the name", boundsOf(handle).right <= boundsOf(quoted.name).left)
        assertFromTheRight(layoutOf(quoted.text))
    }

    // PostMeta's maxWidth: '70%' and flexShrink: 10: a long title stops at 70 % of the row on one line, the sub takes
    // the rest and is cut first (a sub's name runs to 21 letters).
    @Test
    fun aLongQuoteNameTakesAtMostSeventyPercent() {
        val long = quoted.copy(
            name = "معرض الخط العربي السنوي في المكتبة الوطنية بالرباط يفتح أبوابه للزوار هذا الأسبوع",
            handle = "r/arabiccalligraphyart"
        )
        card(arabicQuoting.copy(quoted = long))
        val handle = long.handle
        val name = boundsOf(long.name)
        val row = boundsOf(handle).right - name.left
        assertEquals(0.7f * row, name.width, 2f)
        assertEquals(1, layoutOf(long.name).lineCount)
        assertTrue(layoutOf(long.name).isLineEllipsized(0))
        assertEquals(1, layoutOf(handle).lineCount)
        assertTrue(layoutOf(handle).isLineEllipsized(0))
    }

    // PostMeta writes the handle as the name when there is none, then again; here the handle shows once, alone, whole
    // in a right-to-left layout (a thread whose title the page did not give).
    @Test
    fun aQuoteWithoutANameShowsItsHandleOnce() {
        card(arabicQuoting.copy(quoted = quoted.copy(name = "")), LayoutDirection.Rtl)
        val handle = quoted.handle
        assertEquals(1, compose.onAllNodesWithText(handle, useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(ResolvedTextDirection.Ltr, directionOf(handle))
        assertTrue("the handle starts on the right", boundsOf(handle).right > rootWidth() / 2)
    }

    // Point 103: a quote names its sub or its author as the card's own header does, "r/name" or "u/name", in Reddit's
    // spelling, and never with an "@": read from Reddit, or from a saved post, which keeps the sub's name alone.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#NameRow
    @Test
    fun aQuoteIsNamedAsTheCardsOwnHeader() {
        val page = """<shreddit-profile-comment comment-id="t1_kq9" href="/r/Android/comments/1abc/comment/kq9/">""" +
            """<h2><a href="/r/Android/comments/1abc/">Beta 2 is out</a></h2></shreddit-profile-comment>"""
        val read = RedditParser.profileItems(page).single()
        assertEquals("r/Android", read.authorName)
        assertEquals("Beta 2 is out", read.quoted?.name)
        card(read)
        assertEquals("the header and the quote", 2, compose.onAllNodesWithText("r/Android", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("no @", 0, compose.onAllNodesWithText("@", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    // A saved post's quote holds the sub's name alone (SavedPost#checked, FollowedAccount.normalise).
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#NameRow
    @Test
    fun aQuoteKeptWithoutItsPrefixIsWrittenWithIt() {
        val written = listOf("linux" to "r/linux", "u/layla_dz" to "u/layla_dz", "r/books" to "r/books")
        show {
            Column { written.forEach { (handle, _) -> QuoteBlock(handle = handle, name = "Beta 2 is out", text = "", onClick = {}) } }
        }
        written.forEach { (_, name) -> assertEquals(name, 1, compose.onAllNodesWithText(name, useUnmergedTree = true).fetchSemanticsNodes().size) }
        assertEquals("no @", 0, compose.onAllNodesWithText("@", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    // The same writing in the line above an answer.
    @Test
    fun anAnswerNamesItsAuthorWithoutAnAt() {
        assertEquals("Replying to u/omar_k", latin.copy(kind = PostKind.REPLY, relatedHandle = "omar_k").contextLine())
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
