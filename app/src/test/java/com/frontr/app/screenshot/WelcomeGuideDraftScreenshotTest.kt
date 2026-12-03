package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.feature.settings.SettingsIcons
import com.frontr.app.feature.welcome.WelcomeContent
import com.frontr.app.ui.component.DropdownMenuGroup
import com.frontr.app.ui.component.LoadingMark
import com.frontr.app.ui.component.SelectableDropdownMenuItem
import com.frontr.app.ui.component.SetupTile
import com.frontr.app.ui.component.SetupTileGrid
import com.frontr.app.ui.component.StartCookie
import com.frontr.app.ui.icon.FrontrIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT for the user's yes (requests.md point 9), nothing of app/src/main changes: Frontr's guide as MTGA's validated
 * layout: the original LoadingMark (160 dp, Frontr's dots) on top, "Reddit reader" in headlineMedium under it (no app
 * name, no Welcome, no "N left"), the tiles of Frontr's real choices (Save media, a tile that opens a GlassMenu of two
 * items, "Images and videos" and "Posts only"; Updates; New posts; Reddit links), the block centred in the height, Start
 * as an 80 dp cookie under the tiles, 40 dp below them (arrow_forward in onPrimary on the primary).
 * Pictures: welcome_guide_draft, welcome_guide_media_menu_draft (the menu open under the Save media tile),
 * welcome_guide_refused_draft (Updates "Installs not allowed", New posts "Notifications blocked", in the error colour),
 * welcome_guide_now
 * (today's WelcomeContent, WelcomeScreen.kt: "Frontr" in displaySmall, "N left", a small Start); the drafts with their
 * 200 % text and 360 dp edges. The GlassMenu is a Popup that Robolectric does not draw: MenuOverScreen stands for it
 * (HomeTopDraftScreenshotTest).
 * Ports:
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/screenshot/WelcomeGuideDraftScreenshotTest.kt#WelcomeGuideDraft
 * which take the layout from WhatsNewKit
 * https://github.com/SvenTiigi/WhatsNewKit/blob/main/Sources/View/WhatsNewView.swift#body
 * not ported: WelcomeGuideDraft's pinned footer (the cookie is part of the centred block, as the cookie variant of MTGA
 * keeps it), the plain Start button; WhatsNewView's footer band, secondary action sheet, version store, title and
 * feature helper views (the app's title and SetupTileGrid take their place)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class WelcomeGuideDraftScreenshotTest : ScreenshotBase() {

    private fun tile(
        id: String, name: String, icon: ImageVector, state: String, summary: String,
        done: Boolean, error: Boolean = false, menu: (@Composable () -> Unit)? = null
    ) = SetupTile(
        id = id, name = name, title = name, icon = icon, state = state, summary = summary, done = done,
        required = false, error = error, onClick = {}, menu = menu
    )

    private val mediaSummary = "Posts only keeps the text and the links of what you read on the phone. Images and videos " +
        "also saves the pictures and the videos, which spends your data. Tap to choose."
    private val updatesSummary = "When a new version is out, Frontr can install it when you leave the app. " +
        "Android's permission to install is needed once."
    private val notifySummary = "A notification when the subreddits you follow get new posts. Tap to turn on."
    private val linksSummary = "reddit.com links tapped anywhere open in Frontr once Android's \"Open supported links\" " +
        "is on for it. Tap to open that page."

    // Nothing refused: the best presets already set.
    private fun tilesDraft(media: (@Composable () -> Unit)? = null) = listOf(
        tile("media", "Save media", FrontrIcons.Download, "Posts only", mediaSummary, done = true, menu = media),
        tile("updates", "Updates", SettingsIcons.Update, "Install", updatesSummary, done = true),
        tile("notify", "New posts", FrontrIcons.Bell, "Off", notifySummary, done = true),
        tile("links", "Reddit links", SettingsIcons.Link, "Off", linksSummary, done = false)
    )

    // Android refused two things: each on its own tile, in the error colour, no message line.
    private val tilesRefused = listOf(
        tile("media", "Save media", FrontrIcons.Download, "Posts only", mediaSummary, done = true),
        tile("updates", "Updates", SettingsIcons.Update, "Installs not allowed",
            "Android does not let Frontr install updates. Tap to open its install page.", done = false, error = true),
        tile("notify", "New posts", FrontrIcons.Bell, "Notifications blocked",
            "Android blocks this app's notifications. Tap to open its notification page.", done = false, error = true),
        tile("links", "Reddit links", SettingsIcons.Link, "Off", linksSummary, done = false)
    )

    // Today's guide, the tiles WelcomeScreen builds on a first run.
    private val tilesNow = listOf(
        tile("media", "Save media", FrontrIcons.Download, "Never", "", done = true),
        tile("updates", "Updates", SettingsIcons.Update, "Install", "", done = true),
        tile("notify", "New posts", FrontrIcons.Bell, "Off", "", done = true),
        tile("links", "Reddit links", SettingsIcons.Link, "Off", "", done = false)
    )

    @Test
    fun draft() = capture("welcome_guide_draft") { WelcomeGuideDraft(tilesDraft(), onStart = {}) }

    @Test
    fun mediaMenu() = capture("welcome_guide_media_menu_draft") { MediaMenu() }

    @Test
    fun refused() = capture("welcome_guide_refused_draft") { WelcomeGuideDraft(tilesRefused, onStart = {}) }

    @Test
    fun now() = capture("welcome_guide_now") { WelcomeContent(tilesNow, reopened = false, onStart = {}) }

    @Test
    fun edge() = captureEdge("welcome_guide_draft") { WelcomeGuideDraft(tilesDraft(), onStart = {}) }

    @Test
    fun edgeRefused() = captureEdge("welcome_guide_refused_draft") { WelcomeGuideDraft(tilesRefused, onStart = {}) }

    @Test
    fun edgeMediaMenu() = captureEdge("welcome_guide_media_menu_draft") { MediaMenu() }

    // The menu of the Save media tile, open under it: the tile's own menu slot gives the point under its middle.
    @Composable
    private fun MediaMenu() {
        var anchor by remember { mutableStateOf(IntOffset.Zero) }
        val media: @Composable () -> Unit = {
            Box(
                Modifier.fillMaxSize().onGloballyPositioned {
                    val at = it.positionInRoot()
                    anchor = IntOffset((at.x + it.size.width / 2).toInt(), (at.y + it.size.height).toInt())
                }
            )
        }
        MenuOverScreen(
            open = true,
            anchor = anchor,
            // GlassMenu.kt's MenuContentOffset (private): the kit's default, this menu is anchored on a tile
            contentOffset = DpOffset(0.dp, 8.dp),
            screen = { WelcomeGuideDraft(tilesDraft(media), onStart = {}) }
        ) {
            DropdownMenuGroup(index = 0, count = 1) {
                SelectableDropdownMenuItem(selected = false, onClick = {}, text = "Images and videos")
                SelectableDropdownMenuItem(selected = true, onClick = {}, text = "Posts only")
            }
        }
    }
}

/**
 * WhatsNewView's body without the pinned footer: the cookie ends the content block, which is centred when shorter than
 * the screen, with no bottom reserve.
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/screenshot/WelcomeGuideDraftScreenshotTest.kt#WelcomeGuideDraft
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/screenshot/WelcomeCookieStartDraftScreenshotTest.kt#WelcomeCookieStartDraft
 * https://github.com/SvenTiigi/WhatsNewKit/blob/main/Sources/View/WhatsNewView.swift#body
 */
@Composable
private fun WelcomeGuideDraft(
    tiles: List<SetupTile>,
    onStart: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = maxHeight
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(max = 720.dp).fillMaxWidth().heightIn(min = screen)
                    .windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 8.dp)
            ) {
                LoadingMark(size = 160.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Reddit reader",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(24.dp))
                SetupTileGrid(tiles)
                Spacer(Modifier.height(40.dp))
                StartCookie(description = "Start", onClick = { onStart() })
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
