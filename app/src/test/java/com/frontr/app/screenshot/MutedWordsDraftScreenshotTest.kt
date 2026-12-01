package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.data.mute.MutedWord
import com.frontr.app.di.appModule
import com.frontr.app.feature.settings.SettingsIcons
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.WidthClass
import com.frontr.app.ui.component.DropdownMenuGroup
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.FloatingTop
import com.frontr.app.ui.component.FoldedPost
import com.frontr.app.ui.component.MuteDuration
import com.frontr.app.ui.component.MutedWordsPane
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.SelectableDropdownMenuItem
import com.frontr.app.ui.component.SettingsActionTile
import com.frontr.app.ui.component.SettingsListDetail
import com.frontr.app.ui.component.SettingsSection
import com.frontr.app.ui.component.SettingsSectionTitle
import com.frontr.app.ui.component.SettingsTileGrid
import com.frontr.app.ui.component.SideDockClearance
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
 * DRAFT for the user's yes (requests.md point 38), nothing of app/src/main changes: muted words.
 * muted_post_draft: Home's list, the second post folded by the kit's FoldedPost("crypto") (Bluesky's PostHider)
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/components/moderation/PostHider.tsx#PostHider
 * muted_words_dialog_draft, muted_words_dialog_empty_draft, muted_words_duration_draft: the kit's MutedWordsPane
 * (Bluesky's MutedWordsInner), with three words, with none, and with the duration menu open over it
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/components/dialogs/MutedWords.tsx#MutedWordsInner
 * muted_words_tile_draft: Settings > Reading with the new tile "Muted words", icon Material Symbols Rounded
 * visibility_off
 * https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/visibility_off/materialsymbolsrounded/visibility_off_24px.svg
 * Each draft also with its 200 % text and 360 dp edges. The menu is a Popup that Robolectric does not draw:
 * MenuOverScreen (HomeTopDraftScreenshotTest) stands for it.
 * not ported: PostHider's Link, hiderStyle, the cause's icon and the moderation dialog; MutedWordsInner's explanation
 * texts, targets, exclude-following toggle, error box and MutedWordRow's renew menu (as the kit's notes say)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class MutedWordsDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val day = 24 * 60 * 60 * 1000L

    private val words = listOf(
        MutedWord("crypto"),
        MutedWord("spoiler alert"),
        MutedWord("election", expiresAt = FIXED_NOW + 6 * day - 3 * 60 * 60 * 1000L)
    )

    @Test
    fun post() = capture("muted_post_draft") { Home() }

    @Test
    fun postEdge() = captureEdge("muted_post_draft") { Home() }

    @Test
    fun dialog() = capture("muted_words_dialog_draft") { MutedWordsInner(words) }

    @Test
    fun dialogEdge() = captureEdge("muted_words_dialog_draft") { MutedWordsInner(words) }

    @Test
    fun dialogEmpty() = capture("muted_words_dialog_empty_draft") { MutedWordsInner(emptyList()) }

    @Test
    fun duration() = capture("muted_words_duration_draft") { DurationMenu() }

    @Test
    fun tile() = capture("muted_words_tile_draft") { Settings() }

    @Test
    fun tileEdge() = captureEdge("muted_words_tile_draft") { Settings() }

    // Home's list: the second post is the one holding "crypto", folded in place.
    @Composable
    private fun Home() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(
                Modifier.padding(horizontal = LocalReadableInset.current),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DraftPosts.forEachIndexed { i, post ->
                    if (i == 1) PostHider("crypto")
                    else PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {}, unread = i == 0)
                }
            }
        }
    }

    @Composable
    private fun PostHider(word: String) = FoldedPost(word = word, onShow = {})

    // The pane as the dialog's window holds it: the dialog's width, centred.
    @Composable
    private fun MutedWordsInner(list: List<MutedWord>, pillModifier: Modifier = Modifier) {
        Box(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.widthIn(max = 560.dp)) {
                MutedWordsPane(
                    words = list,
                    now = FIXED_NOW,
                    timerIcon = SettingsIcons.Timer,
                    onAdd = { _, _ -> true },
                    onRemove = {},
                    onDone = {},
                    pillModifier = pillModifier
                )
            }
        }
    }

    // The duration's GlassMenu, drawn under the pill as GlassMenu.kt does (Forever selected).
    @Composable
    private fun DurationMenu() {
        var anchor by remember { mutableStateOf(IntOffset.Zero) }
        MenuOverScreen(
            open = true,
            anchor = anchor,
            contentOffset = DpOffset(0.dp, 8.dp),
            screen = {
                MutedWordsInner(
                    words,
                    Modifier.onGloballyPositioned {
                        val at = it.positionInRoot()
                        anchor = IntOffset((at.x + it.size.width / 2).toInt(), (at.y + it.size.height).toInt())
                    }
                )
            }
        ) {
            DropdownMenuGroup(index = 0, count = 1) {
                MuteDuration.entries.forEach {
                    SelectableDropdownMenuItem(selected = it == MuteDuration.Forever, onClick = {}, text = it.label)
                }
            }
        }
    }

    private val reading = SettingsSection("reading", "Reading", FrontrIcons.Comment)
    private val sections = listOf(
        SettingsSection("appearance", "Appearance", SettingsIcons.Palette),
        SettingsSection("media", "Media", SettingsIcons.Image),
        reading,
        SettingsSection("background", "Background updates", FrontrIcons.Refresh),
        SettingsSection("storage", "Storage", FrontrIcons.Folder),
        SettingsSection("list", "Subreddits", FrontrIcons.Person),
        SettingsSection("support", "Support", SettingsIcons.Warning),
        SettingsSection("about", "About", FrontrIcons.Info)
    )

    // Reading's tiles as SettingsScreen builds them, then the new one.
    private val tiles = listOf(
        SettingsActionTile(
            id = "startTab", name = "Start on", title = "Start on", icon = FrontrIcons.Home,
            value = "Home", summary = "Home", onClick = {}
        ),
        SettingsActionTile(
            id = "refreshLaunch", name = "Refresh at launch", title = "Refresh at launch", icon = SettingsIcons.Timer,
            value = "1 h", summary = "When the last read is over an hour old.", onClick = {}
        ),
        SettingsActionTile(
            id = "redditLinks", name = "Reddit links", title = "Open Reddit links in Frontr", icon = SettingsIcons.Link,
            value = "On", summary = "On. reddit.com links open here.", onClick = {}
        ),
        SettingsActionTile(
            id = "mutedWords", name = "Muted words", title = "Muted words", icon = FrontrIcons.VisibilityOff,
            value = "3 words", summary = "3 words", onClick = {}
        )
    )

    // Settings drawn as KeepPlaceDraftScreenshotTest does (SettingsScreen's groups and tiles are private there).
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
                    FloatingFrame(
                        bottom = 0.dp,
                        scroll = if (wide) detailScroll else compactScroll,
                        top = { FloatingTop("Settings") }
                    ) { padding ->
                        if (wide) {
                            SettingsListDetail(
                                padding = PaddingValues(top = (padding.calculateTopPadding() - 8.dp).coerceAtLeast(0.dp)),
                                sections = sections,
                                section = reading,
                                onSection = {},
                                detailScroll = detailScroll,
                                detail = {
                                    SettingsSectionTitle(reading.title)
                                    SettingsTileGrid(tiles) {}
                                }
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(compactScroll)
                                    .padding(horizontal = LocalReadableInset.current)
                            ) {
                                com.frontr.app.ui.component.SettingsHeaderSpacer(padding)
                                Spacer(Modifier.height(16.dp))
                                SettingsSectionTitle(reading.title)
                                SettingsTileGrid(tiles) {}
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
