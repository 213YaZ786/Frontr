package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.PostStats
import com.frontr.app.core.model.QuotedPost
import com.frontr.app.di.appModule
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

// Test protocol: Roborazzi (https://github.com/takahirom/roborazzi) on Robolectric, as Now in Android's
// core/screenshot-testing and this app's ScreenshotBase; ported from LinkedOut's ArabicQuoteScreenshotTest (its point 72,
// local commit b8d21a0, itself MTGA's f56fa62), the cards drawn as this app's PostCardScreenshotTest draws its Arabic
// cards, the right-to-left layout as its arabicRtl provides LocalLayoutDirection.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
// The posts are dated from ScreenshotBase's FIXED_NOW, as UserPageScreenshotTest dates its comment, so the times read
// "2h", "3h" and "5h".
/**
 * Point 86: quotes as Reddit gives them (RedditParser.profileComment: a comment of a user's page quoting its thread's
 * title as the name and its sub or profile as the handle), drawn by the real PostCard over fixed data, in a left-to-right
 * layout (post_card_arabic_quote) and in a right-to-left one, an Arabic phone (post_card_arabic_quote_rtl): an Arabic
 * comment quoting an Arabic title, a Latin comment quoting a long Arabic title in a sub with a long name (the title stops
 * at 70 % of the row, the sub is cut first), and a Latin comment quoting a thread whose title the page did not give (its
 * handle alone). Every "@r/sub" reads from the left in both layouts. Each on a phone and a tablet by day and by night,
 * then at 200 % text and on a 360 dp phone.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ArabicQuoteScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // A comment of a user's page as the parser reads it: its sub (or u/ profile) as the author, the thread's title in
    // the quote, the quote's own text empty.
    private fun post(
        id: String,
        where: String,
        text: String,
        hoursAgo: Int,
        title: String,
        thread: String
    ): Post {
        val permalink = "https://www.reddit.com/$where/comments/$thread/comment/${id.removePrefix("t1_")}/"
        return Post(
            id = id,
            authorHandle = where.lowercase(),
            authorName = where,
            text = text,
            publishedAtMillis = FIXED_NOW - hoursAgo * 60 * 60 * 1000L,
            permalink = permalink,
            kind = PostKind.REPLY,
            quoted = QuotedPost(handle = where.lowercase(), name = title, text = "", permalink = permalink),
            stats = PostStats(likes = 12)
        )
    }

    private val arabicQuotingArabic = post(
        "t1_kq1ara", "r/arabs",
        "شكرا على الخبر، سأكون هناك يوم السبت مع أصدقائي.", 2,
        title = "افتتاح مكتبة جديدة في وسط المدينة",
        thread = "1arabc"
    )

    private val latinQuotingLongArabic = post(
        "t1_kq2lat", "r/ArabicCalligraphyArt",
        "Beautiful work, the third panel is my favourite.", 3,
        title = "معرض الخط العربي السنوي في المكتبة الوطنية بالرباط يفتح أبوابه للزوار هذا الأسبوع",
        thread = "1calig"
    )

    private val latinQuotingNoName = post(
        "t1_kq3nmn", "u/noura_writes",
        "Read this before the weekend.", 5,
        title = "",
        thread = "1noura"
    )

    @Composable
    private fun Cards() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            listOf(arabicQuotingArabic, latinQuotingLongArabic, latinQuotingNoName).forEach {
                PostCard(post = it, onClick = {}, onOpenLink = {}, onDownload = {}, onOpenUser = {})
            }
        }
    }

    @Composable
    private fun RightToLeft(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { content() }
    }

    @Test
    fun arabicQuote() = capture("post_card_arabic_quote") { Cards() }

    @Test
    fun arabicQuoteEdge() = captureEdge("post_card_arabic_quote") { Cards() }

    @Test
    fun arabicQuoteRtl() = capture("post_card_arabic_quote_rtl") { RightToLeft { Cards() } }

    @Test
    fun arabicQuoteRtlEdge() = captureEdge("post_card_arabic_quote_rtl") { RightToLeft { Cards() } }
}
