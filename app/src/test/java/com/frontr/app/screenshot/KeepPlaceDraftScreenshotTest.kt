package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.LocalGlassBackdrop
import com.frontr.app.ui.glass.glassSource
import com.frontr.app.ui.glass.rememberGlassBackdrop
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.feature.settings.SettingsIcons
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.WidthClass
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.FloatingTop
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.ScrollUpButton
import com.frontr.app.ui.component.SettingsActionTile
import com.frontr.app.ui.component.SettingsListDetail
import com.frontr.app.ui.component.SettingsSection
import com.frontr.app.ui.component.SettingsSectionTitle
import com.frontr.app.ui.component.SettingsSwitchTile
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
 * DRAFT for the user's yes (requests.md point 35), nothing of app/src/main changes: the feed opens where it was left and
 * the new posts wait above, counted.
 * keep_place_now: today's feed, four posts (two unread) and the bare arrow of TimelineScreen.kt:454 at BottomEnd.
 * keep_place_draft: the same arrow with the kit's text, "12 new" (keep_place_draft_one: "1 new"), drawn as the
 * extended button of Material 3
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingActionButton.kt#ExtendedFloatingActionButton
 * (ScrollUpButton's FloatingRoundButton, synced from Modules, does the drawing).
 * keep_place_settings_draft: Settings > Reading (where "Start on", "Refresh at launch" and "Reading links" already
 * sit) with one more switch tile, "Keep my place".
 * Settings drawn as SettingsTopDraftScreenshotTest does (SettingsScreen's groups and tiles are private there).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class KeepPlaceDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val now = System.currentTimeMillis()

    private fun post(id: String, sub: String, handle: String, text: String, hours: Int, withPicture: Boolean = false) = Post(
        id = id,
        authorHandle = sub.lowercase(),
        authorName = "r/$sub",
        relatedHandle = handle,
        text = text,
        publishedAtMillis = now - hours * 60 * 60 * 1000L,
        permalink = "https://www.reddit.com/r/$sub/comments/${id.removePrefix("t3_")}/post/",
        media = if (withPicture) listOf(MediaItem("https://preview.redd.it/$id.jpg", "https://i.redd.it/$id.jpg", MediaType.PHOTO)) else emptyList(),
        stats = PostStats(replies = 128, likes = 9_300)
    )

    private val posts = listOf(
        post("t3_1abcde", "Android", "pixelfan", "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock.", 1, true),
        post("t3_1fghij", "GrapheneOS", "strcat", "Release notes for the latest build", 2),
        post("t3_1klmno", "linux", "tux", "Kernel 7.3 released\n\nThe merge window closed with a new scheduler.", 5),
        post("t3_1pqrst", "selfhosted", "admin", "What do you run on a Raspberry Pi in 2026?", 9)
    )

    @Test
    fun now() = capture("keep_place_now") { Feed(text = null) }

    @Test
    fun draft() = capture("keep_place_draft") { Feed(text = "12 new") }

    @Test
    fun draftOne() = capture("keep_place_draft_one") { Feed(text = "1 new") }

    @Test
    fun draftEdge() = captureEdge("keep_place_draft") { Feed(text = "12 new") }

    @Composable
    private fun Feed(text: String?) {
        // As FloatingFrame: the list is the glass source, the button reads the backdrop (FloatingPane.kt:319).
        val look = LocalGlass.current
        val backdrop = rememberGlassBackdrop()
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize().systemBarsPadding()
                    .then(if (look != null) Modifier.glassSource(backdrop, look) else Modifier)
            ) {
                items(posts.size) { i ->
                    // The two newest are the unread ones, the dot at the end of the name line.
                    PostCard(post = posts[i], onClick = {}, onOpenLink = {}, onDownload = {}, unread = i < 2)
                }
            }
            // TimelineScreen.kt:454, the dock padding being 0 in a draft.
            CompositionLocalProvider(LocalGlassBackdrop provides backdrop.takeIf { look != null }) {
            ScrollUpButton(
                visible = true,
                icon = FrontrIcons.ArrowUp,
                onClick = {},
                text = text,
                label = if (text == null) "Back to the top" else "$text posts above, back to the top",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp + LocalReadableInset.current, bottom = 16.dp)
                    .systemBarsPadding()
            )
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

    // Reading's tiles as SettingsScreen builds them, then the new switch.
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
        SettingsSwitchTile(
            id = "keepPlace", name = "Keep my place", title = "Keep my place", icon = FrontrIcons.Bookmark,
            summary = "Home opens where you left it.", checked = true, onChange = {}
        )
    )

    @Test
    fun settings() = capture("keep_place_settings_draft") { Settings() }

    @Test
    fun settingsEdge() = captureEdge("keep_place_settings_draft") { Settings() }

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
