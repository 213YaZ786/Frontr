package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.ScreenBanner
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
 * Home's banner and post cards as drawn on a phone and a tablet, by day and by night, with fixed posts: a sub's post
 * with its title, body and picture that arrived since the last visit (the dot at the end of its name line), a text
 * post, and a comment. Ported from LinkedOut's PostCardScreenshotTest (its local checkout, app/src/test/java/com/
 * linkedout/app/screenshot/PostCardScreenshotTest.kt, commit 6f8bbce and after), itself written as Language's
 * https://github.com/213YaZ786/Language/blob/main/app/src/test/java/com/yaz/language/screenshot/WelcomeScreenshotTest.kt#WelcomeScreenshotTest
 * (Koin started with the app's module, since a card asks for the post marks; fixed data handed to the screen, the
 * capture itself ScreenshotBase's).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostCardScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The card writes the age against the clock, so the posts are dated from it: the words stay "2h" and "1d".
    private val now = System.currentTimeMillis()

    // The parser's text for a post: the title, a blank line, the body.
    private val unread = Post(
        id = "t3_1abcde",
        authorHandle = "android",
        authorName = "r/Android",
        relatedHandle = "pixelfan",
        text = "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock and fixes the battery drain " +
            "some of you reported on the first one.",
        publishedAtMillis = now - 2 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/",
        media = listOf(MediaItem("https://preview.redd.it/example.jpg", "https://i.redd.it/example.jpg", MediaType.PHOTO)),
        stats = PostStats(replies = 128, likes = 9_300)
    )

    private val textPost = Post(
        id = "t3_1fghij",
        authorHandle = "grapheneos",
        authorName = "r/GrapheneOS",
        relatedHandle = "strcat",
        text = "Release notes for the latest build",
        publishedAtMillis = now - 26 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/GrapheneOS/comments/1fghij/release_notes_for_the_latest_build/",
        stats = PostStats(replies = 41, likes = 2_100)
    )

    // A comment has no title, no sub: its author is the name, only the time sits under it.
    private val comment = Post(
        id = "t1_kl1mno",
        authorHandle = "pixelfan",
        authorName = "pixelfan",
        text = "Same here, the clock is the first thing I noticed.",
        publishedAtMillis = now - 3 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/kl1mno/",
        kind = PostKind.REPLY,
        stats = PostStats(likes = 57)
    )

    // A text post as long as Reddit's release threads run: a title, then thirty-two lines of notes.
    private val longText = Post(
        id = "t3_1lmnop",
        authorHandle = "grapheneos",
        authorName = "r/GrapheneOS",
        relatedHandle = "strcat",
        text = "Changelog for the December release\n\n" + listOf(
            "Tags for every supported device are out now.", "Highlights of this release:",
            "- full monthly security patch level", "- kernel updated to the latest LTS branch",
            "- Vanadium updated with the newest fixes", "- the camera app gains a new night mode",
            "- improved battery life on the newest phones", "- the network permission toggle covers more APIs",
            "- the storage scopes picker remembers its folder", "- contact scopes work with more apps",
            "- the sandboxed Play services layer is updated", "- auto reboot can be set in minutes",
            "- the USB-C port can turn off while locked", "- the PIN scramble option is on more screens",
            "- duress PIN wipes faster on every device", "- Wi-Fi privacy uses new random addresses",
            "- the Bluetooth timeout has more choices", "- exploit protection compatibility mode per app",
            "- hardened memory allocator fixes", "- the app installer shows more about updates",
            "- the system updater resumes faster", "- the info app explains each new feature",
            "- the PDF viewer opens larger files", "- the TalkBack labels of the dock are clearer",
            "- the keyboard learns nothing by default", "- the clock app keeps alarms through reboots",
            "- several translations are updated", "- many small fixes across the system",
            "Read the full notes on the project's site.", "Thanks to everyone who tested the beta.",
            "Report any problem in the issue tracker.", "Enjoy the release."
        ).joinToString("\n"),
        publishedAtMillis = now - 5 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/GrapheneOS/comments/1lmnop/changelog_for_the_december_release/",
        stats = PostStats(replies = 230, likes = 4_800)
    )

    // Point 82's pictures, each written as this class's cards()
    // (https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#cards):
    // fixed data handed to the real card, ScreenshotBase's capture; [interact] scrolls and taps before the picture, as
    // Roborazzi's captureRoboImage after performClick (https://github.com/takahirom/roborazzi/blob/main/README.md).
    // (1) a post already read beside one not read, in the feed as Home lays them out.
    @Test
    fun read() = capture("home_read") {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            PostCard(post = unread, onClick = {}, onOpenLink = {}, onDownload = {}, unread = true)
            PostCard(post = textPost.copy(text = textPost.text + "\n\nThe update is rolling out over the week."), onClick = {}, onOpenLink = {}, onDownload = {}, read = true)
        }
    }

    // (2) the long text folded at 25 lines with Show more, then opened with Show less; the page scrolled to the action.
    @Composable
    private fun LongText() {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            PostCard(post = longText, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    @Test
    fun longTextFolded() = capture("home_long_text", interact = {
        compose.onNodeWithText("Show more").performScrollTo()
        compose.waitForIdle()
    }) { LongText() }

    @Test
    fun longTextOpen() = capture("home_long_text_open", interact = {
        compose.onNodeWithText("Show more").performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        compose.onNodeWithText("Show less").performScrollTo()
        compose.waitForIdle()
    }) { LongText() }

    // Point 85: a post written in Arabic in the app's left-to-right layout, its title and body laid out from the right by
    // their first strong letter, over a Latin post laid out from the left and an Arabic comment; then the same three
    // cards in a right-to-left layout (an Arabic phone), where "u/omar_k", "u/strcat" and "u/layla_dz" stay whole.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
    // Ported from LinkedOut's PostCardScreenshotTest arabic and arabicRtl (its point 71), this class's textPost reused.
    // not ported: LinkedOut's link card and quote in the Arabic post (a Reddit link card's title is its address, a
    // Reddit post quotes none; ContentDirectionTest checks both)
    private val arabicPost = Post(
        id = "t3_1arabc",
        authorHandle = "arabs",
        authorName = "r/arabs",
        relatedHandle = "omar_k",
        text = "افتتاح مكتبة جديدة في وسط المدينة\n\nتفتح المكتبة أبوابها يوم السبت، مع قاعة للقراءة مفتوحة للجميع.",
        publishedAtMillis = now - 3 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/arabs/comments/1arabc/",
        stats = PostStats(replies = 18, likes = 640)
    )

    private val arabicComment = Post(
        id = "t1_kl1arb",
        authorHandle = "layla_dz",
        authorName = "u/layla_dz",
        text = "شكرا على الخبر.",
        publishedAtMillis = now - 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/arabs/comments/1arabc/kl1arb/",
        kind = PostKind.REPLY,
        stats = PostStats(likes = 12)
    )

    @Composable
    private fun ArabicCards() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            PostCard(post = arabicPost, onClick = {}, onOpenLink = {}, onDownload = {}, onOpenUser = {})
            PostCard(post = textPost, onClick = {}, onOpenLink = {}, onDownload = {}, onOpenUser = {})
            PostCard(post = arabicComment, onClick = {}, onOpenLink = {}, onDownload = {}, onOpenUser = {})
        }
    }

    @Test
    fun arabic() = capture("home_card_arabic") { ArabicCards() }

    @Test
    fun arabicRtl() = capture("home_card_arabic_rtl") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { ArabicCards() }
    }

    @Test
    fun cards() = capture("home_cards") {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            ScreenBanner(title = "Home", subtitle = "All subreddits")
            Spacer(Modifier.height(8.dp))
            PostCard(post = unread, onClick = {}, onOpenLink = {}, onDownload = {}, unread = true)
            PostCard(post = textPost, onClick = {}, onOpenLink = {}, onDownload = {})
            PostCard(post = comment, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }
}
