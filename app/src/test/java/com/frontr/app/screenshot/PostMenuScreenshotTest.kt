package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Intent
import com.frontr.app.core.link.SignedPackages
import org.junit.Assert.assertEquals
import org.robolectric.Shadows.shadowOf
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.ScreenBanner
import com.frontr.app.FrontrSurface
import com.frontr.app.data.settings.Settings
import com.frontr.app.data.settings.ThemeMode
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A post held in Home, as a finger does it: a real long press on the first card of a Home-like list, PostActions opens
 * the kit's HoldMenu, the screen blurred behind it (BlurBehind, the activity's own window), the card lifted crisp, its
 * actions as GlassMenu's groups. The menu is a Dialog, so the picture is the window's (captureScreenRoboImage), as
 * FoldersScreenshotTest's menu() took the folder's HoldMenu before point 63 drew that menu in the page.
 * Pictures post_menu on a phone and a tablet by day and by night, then post_menu_edge_font200.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersScreenshotTest.kt#FoldersScreenshotTest
 * (holdTech, menu with window = true); the posts and Koin as PostCardScreenshotTest here, the 200 % picture as
 * ScreenshotBase's captureEdge with the window's capture.
 * not ported: open, menuLow, menuEdge, holdLast, openEdge, scrolledToEnd, Page, three, empty, threeEdge, emptyEdge
 * (the folders' own pictures)
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostMenuScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The card writes the age against the clock, so the posts are dated from it.
    private val now = System.currentTimeMillis()

    private val first = Post(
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

    private val second = Post(
        id = "t3_1fghij",
        authorHandle = "grapheneos",
        authorName = "r/GrapheneOS",
        relatedHandle = "strcat",
        text = "Release notes for the latest build\n\nFixes for the camera app, a newer kernel and the monthly security " +
            "patches.",
        publishedAtMillis = now - 26 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/GrapheneOS/comments/1fghij/release_notes_for_the_latest_build/",
        stats = PostStats(replies = 41, likes = 2_100)
    )

    private val third = Post(
        id = "t3_1klmno",
        authorHandle = "linux",
        authorName = "r/linux",
        relatedHandle = "kernelfan",
        text = "Linux 7.2 released\n\nThe merge window brought a new scheduler and faster suspend on laptops.",
        publishedAtMillis = now - 5 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/linux/comments/1klmno/linux_72_released/",
        stats = PostStats(replies = 310, likes = 4_800)
    )

    private val posts = listOf(first, second, third)

    // FoldersScreenshotTest's holdTech: Compose's own longClick on the card's title (its middle is the picture, whose own
    // tap would take the press), then frames for the lift, the blur and the groups to settle.
    private fun holdPost() {
        compose.onNodeWithText("Android 17 beta 2 is out", useUnmergedTree = true).performTouchInput { longClick() }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    @Test
    fun menu() = capture("post_menu", interact = ::holdPost, window = true) { Home() }

    // Point 99: Language there, as a debug sister signed as this app is: a post offers Translate after Copy link, and
    // its words reach Language. Installed as OurReadersCheckTest does:
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/core/link/OurReadersCheckTest.kt#OurReadersCheckTest
    private fun installLanguage() {
        SignedPackages.signThisApp(compose.activity, SignedPackages.OURS)
        SignedPackages.install("com.yaz.language.debug", SignedPackages.OURS)
        SignedPackages.addProcessText("com.yaz.language.debug")
    }

    @Test
    fun translate() {
        installLanguage()
        capture("post_menu_translate", interact = {
            holdPost()
            compose.onNodeWithText("Translate").performClick()
            repeat(30) { compose.mainClock.advanceTimeByFrame() }
            compose.waitForIdle()
            val sent = shadowOf(compose.activity.application).nextStartedActivity
            assertEquals(Intent.ACTION_PROCESS_TEXT, sent.action)
            assertEquals(first.text, sent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT).toString())
            holdPost()
        }, window = true, phoneOnly = true) { Home() }
    }

    @Test
    fun translateEdge() {
        installLanguage()
        captureEdge("post_menu_translate", interact = ::holdPost, window = true, small200 = true) { Home() }
    }

    // ScreenshotBase's captureEdge at 200 % text, the window captured since the menu is a Dialog.
    @Test
    fun menuFont200() {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
            RuntimeEnvironment.setFontScale(2f)
            compose.activity.setContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    FrontrSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) {
                        ReadableScroll { Home() }
                    }
                }
            }
            compose.waitForIdle()
            holdPost()
            captureScreenRoboImage("src/test/screenshots/post_menu_edge_font200.png", roborazziOptions = edgeOptions)
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }

    // ScreenshotBase's options: pixel-perfect, recorded at half size.
    private val edgeOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
    )

    // Home as TimelineScreen lays it: the banner, then the cards in a lazy list under the status bar, pushed into the
    // readable column on a wide window by LocalReadableInset.
    @Composable
    private fun Home() {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = LocalReadableInset.current,
                end = LocalReadableInset.current,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                bottom = 16.dp
            )
        ) {
            item(key = "home-header") { ScreenBanner(title = "Home", subtitle = "All subreddits") }
            items(posts, key = { it.id }) { post ->
                PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {}, unread = post == first)
            }
        }
    }
}
