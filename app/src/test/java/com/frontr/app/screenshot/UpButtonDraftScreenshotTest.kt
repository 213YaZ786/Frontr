package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.LocalDockPadding
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.ScrollUpButton
import com.frontr.app.ui.icon.FrontrIcons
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
 * DRAFT for the user's yes (requests.md point 47), nothing of app/src/main changes: the back to the top button centred
 * at the bottom, above the dock, for either hand. Home scrolled into its posts (the capsule is out of sight, the first
 * card cut at the top), the real ScrollUpButton (TimelineScreen.kt:515) with its arrow alone, then in its extended form
 * "12 new". Today the button is aligned BottomEnd; the draft aligns it BottomCenter, 16 dp over the dock's room.
 * Pictures: up_button_arrow_draft, up_button_new_draft (phone and tablet, light and dark), with _edge_font200 and
 * _edge_narrow. The dock is not drawn (FloatingDock needs the app's navigation): its room is LocalDockPadding's, which
 * is 0 here, so a 72 dp stand-in is added; in a picture the button has no glass backdrop and draws filled, as
 * FloatingRoundButton does without one.
 * Ported from HomeTopDraftScreenshotTest (its Koin start, its sample cards DraftPosts, its capture and captureEdge
 * pairs):
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/HomeTopDraftScreenshotTest.kt#HomeTopDraftScreenshotTest
 * not ported: the capsule, its menu, the pull and the alert (not part of this point), MenuOverScreen, FolderRows
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class UpButtonDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    @Test
    fun arrow() = capture("up_button_arrow_draft") { Scrolled(text = null) }

    @Test
    fun arrowEdge() = captureEdge("up_button_arrow_draft") { Scrolled(text = null) }

    @Test
    fun newPosts() = capture("up_button_new_draft") { Scrolled(text = "12 new") }

    @Test
    fun newPostsEdge() = captureEdge("up_button_new_draft") { Scrolled(text = "12 new") }

    // Home inside its posts, the button over them at the bottom centre.
    @Composable
    private fun Scrolled(text: String?) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.systemBarsPadding().padding(horizontal = LocalReadableInset.current).offset(y = (-96).dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DraftPosts.forEach { PostCard(post = it, onClick = {}, onOpenLink = {}, onDownload = {}) }
            }
            ScrollUpButton(
                visible = true,
                icon = FrontrIcons.ArrowUp,
                text = text,
                label = if (text != null) "12 new posts above, back to the top" else "Back to the top",
                onClick = {},
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(bottom = LocalDockPadding.current + 72.dp + 16.dp)
            )
        }
    }
}
