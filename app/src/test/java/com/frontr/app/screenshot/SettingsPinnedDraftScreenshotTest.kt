package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.feature.settings.SettingsIcons
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.WidthClass
import com.frontr.app.ui.component.DockClearance
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.FloatingTop
import com.frontr.app.ui.component.SettingsActionTile
import com.frontr.app.ui.component.SettingsFoldedSections
import com.frontr.app.ui.component.SettingsHeaderSpacer
import com.frontr.app.ui.component.SettingsListDetail
import com.frontr.app.ui.component.SettingsSection
import com.frontr.app.ui.component.SettingsSectionTitle
import com.frontr.app.ui.component.SettingsSwitchTile
import com.frontr.app.ui.component.SettingsTile
import com.frontr.app.ui.component.SettingsTileGrid
import com.frontr.app.ui.component.SideDockClearance
import com.frontr.app.ui.icon.FrontrIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT (requests.md), nothing of app/src/main changes: Settings with its title pinned. "Settings" never moves (no
 * enterAlways behaviour: today's SettingsScreen offsets the row by topBarScroll), and FloatingFrame gets softEdge = true
 * so the sections fade under the title (today softEdge = false). The About section is open, as SettingsScreenshotTest
 * draws settings_about. Pictures: settings_pinned_draft_top, settings_pinned_draft_scrolled (a drag of 600 px; a page
 * that fits scrolls less, the scroll stops at its end), each with its _edge_ pictures at 200 % text and on 360 dp.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#SettingsScreen
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/FloatingPane.kt#FloatingFrame
 * The screen's own frame, sections and tiles are SettingsScreen's (its groups are private there: a copy with fixed
 * data, About's tiles as SettingsScreen builds them).
 * not ported: SettingsScreen's view model, every section but About's tiles, the dialogs, topBarScroll (the point of the draft),
 * the dock padding's live value (DockClearance stands in), the saved section state
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SettingsPinnedDraftScreenshotTest : ScreenshotBase() {

    private val about = SettingsSection("about", "About", FrontrIcons.Info)
    private val sections = listOf(
        SettingsSection("appearance", "Appearance", SettingsIcons.Palette),
        SettingsSection("media", "Media", SettingsIcons.Image),
        SettingsSection("reading", "Reading", FrontrIcons.Comment),
        SettingsSection("background", "Background updates", FrontrIcons.Refresh),
        SettingsSection("storage", "Storage", FrontrIcons.Folder),
        SettingsSection("list", "Subreddits", FrontrIcons.Person),
        SettingsSection("support", "Support", SettingsIcons.Warning),
        about
    )

    // About's tiles, as SettingsScreen's sectionTiles lists them: the actions first, then the switch.
    private val aboutTiles: List<SettingsTile> = listOf(
        SettingsActionTile(
            id = "guide", name = "Guide", title = "Guide", icon = FrontrIcons.Play,
            value = "2 left", summary = "See the welcome pages again", onClick = {}
        ),
        SettingsActionTile(
            id = "updates", name = "Updates", title = "Updates", icon = SettingsIcons.Update,
            value = "Install", summary = "Install", onClick = {}
        ),
        SettingsActionTile(
            id = "version", name = "Frontr", title = "Frontr 0.5.37", icon = FrontrIcons.Info,
            value = "0.5.37", summary = "Read public Reddit communities with no account, no tracking and no ads."
        ),
        SettingsActionTile(
            id = "source", name = "Source code", title = "Source code", icon = SettingsIcons.Code,
            value = "github.com/213YaZ786/Frontr", summary = "github.com/213YaZ786/Frontr", onClick = {}
        ),
        SettingsActionTile(
            id = "thanks", name = "Thanks", title = "Thanks", icon = FrontrIcons.Heart,
            value = "Reddit", summary = "To the communities that make Reddit worth reading."
        ),
        SettingsSwitchTile(
            id = "self", name = "Update by itself", title = "Update by itself", icon = SettingsIcons.Update,
            summary = "Store is not installed", checked = true, enabled = false, onChange = {}
        )
    )

    // A drag of 600 px up on the page, slow so the fling adds little; the frame's fade reads the nested scroll.
    private fun drag() {
        compose.onRoot().performTouchInput {
            val x = width * 0.75f
            swipe(Offset(x, height * 0.9f), Offset(x, height * 0.9f - 600f), durationMillis = 3000)
        }
        compose.waitForIdle()
    }

    @Test
    fun top() = capture("settings_pinned_draft_top") { Settings() }

    @Test
    fun scrolled() = capture("settings_pinned_draft_scrolled", interact = ::drag) { Settings() }

    @Test
    fun topEdge() = captureEdge("settings_pinned_draft_top") { Settings() }

    @Test
    fun scrolledEdge() = captureEdge("settings_pinned_draft_scrolled", interact = ::drag) { Settings() }

    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#SettingsScreen
    @Composable
    private fun Settings() {
        val compactScroll = rememberScrollState()
        val detailScroll = rememberScrollState()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = WidthClass.of(maxWidth) != WidthClass.COMPACT
            val inset = LocalReadableInset.current
            val dockRoom = if (wide && inset >= SideDockClearance) SideDockClearance else 0.dp
            CompositionLocalProvider(LocalReadableInset provides if (wide) 0.dp else inset) {
                Box(Modifier.fillMaxSize().padding(start = dockRoom)) {
                    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/FloatingPane.kt#FloatingFrame
                    FloatingFrame(
                        bottom = 0.dp,
                        scroll = if (wide) detailScroll else compactScroll,
                        // The draft: the sections fade under the title, which stays where it is.
                        softEdge = true,
                        top = { FloatingTop("Settings") }
                    ) { padding ->
                        if (wide) {
                            SettingsListDetail(
                                padding = PaddingValues(top = (padding.calculateTopPadding() - 8.dp).coerceAtLeast(0.dp)),
                                sections = sections,
                                section = about,
                                onSection = {},
                                detailScroll = detailScroll,
                                detail = {
                                    SettingsSectionTitle(about.title)
                                    SettingsTileGrid(aboutTiles) {}
                                }
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(compactScroll)
                                    .padding(horizontal = LocalReadableInset.current)
                            ) {
                                SettingsHeaderSpacer(padding)
                                Spacer(Modifier.height(16.dp))
                                SettingsFoldedSections(sections, open = about, onOpen = {}) {
                                    SettingsTileGrid(aboutTiles) {}
                                }
                                Spacer(Modifier.height(24.dp))
                                // The floating dock covers the bottom: the last section stays above it.
                                Spacer(Modifier.height(DockClearance))
                            }
                        }
                    }
                }
            }
        }
    }
}
