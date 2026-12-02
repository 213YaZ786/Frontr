package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.common.AppError
import com.frontr.app.di.appModule
import com.frontr.app.feature.accounts.DeleteFolderDialog
import com.frontr.app.feature.feed.ProfileHeader
import com.frontr.app.feature.settings.SettingsScreen
import com.frontr.app.feature.welcome.WelcomeContent
import com.frontr.app.feature.welcome.rememberSetupTiles
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.component.ErrorPanel
import com.frontr.app.ui.component.FolderDialog
import com.frontr.app.ui.component.SetupTileDialog
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.glassGround
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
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
 * Every dialog and panel whose words requests.md point 67 cut down to a title, one short line and the buttons, drawn by
 * the app's own composables: the error panel of a sub's page (ErrorPanel, as FeedScreen calls it), Delete folder
 * (FoldersScreen.kt's DeleteFolderDialog), New folder of the filing dialog (FolderDialog after a tap on New folder, as
 * AccountsScreen calls it), the Settings tiles' dialogs (a long press on a tile of the real SettingsScreen, as
 * SettingsScreenshotTest draws it with the app's Koin module), Clear saved posts (a tap on Saved posts) and the guide's
 * tile dialogs (SetupTileDialog over WelcomeContent with the real tiles of rememberSetupTiles). The dialogs are real
 * windows, so their pictures are the window's, as AlertDraftScreenshotTest takes them (captureEdgeWindow).
 * Pictures: error_panel_offline and error_panel_refused (phone and tablet, light and dark, refused at 200 % and 360 dp),
 * folders_delete_dialog (the same four, and _edge_font200), folders_delete_dialog_one and _empty, folder_dialog_new
 * (phone light and _edge_font200), settings_tile_<id> for each tile whose line changed and that opens a dialog (an
 * action tile, or a switch tile dimmed by another setting), settings_clear_saved_posts,
 * guide_tile_<id> for each guide tile, each on a phone by day, the longest at 200 % too. Not drawn: the sizes of Saved
 * posts, Saved media and Cached images (measured off the main thread, so a picture would catch them mid-way) and
 * Frontr's version tile (its title moves with every release).
 * The sections, tiles and buttons are acted on as Compose's testing guide acts on a node found by its text or
 * description, through their own OnClick and OnLongClick actions (combinedClickable's "Explain"): no position on screen
 * is needed and no ripple is left for a picture to catch mid-way
 * https://developer.android.com/develop/ui/compose/testing/interactions
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#captureEdgeWindow
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class DialogLinesScreenshotTest : ScreenshotBase() {

    // Settings and the guide read their settings through Koin, as SettingsScreenshotTest starts it.
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The error panel, as FeedScreen.kt draws it on a sub's page that has no post: the real ProfileHeader, then the panel
    // in the middle of the room under it (fillParentMaxHeight(0.5f), the empty state's).
    @Test
    fun errorOffline() = capture("error_panel_offline") { Panel(AppError.Offline) }

    @Test
    fun errorRefused() = capture("error_panel_refused") { Panel(AppError.ClientRefused(host = "www.reddit.com", status = 403)) }

    @Test
    fun errorRefusedEdge() = captureEdge("error_panel_refused") { Panel(AppError.ClientRefused(host = "www.reddit.com", status = 403)) }

    @Composable
    private fun Panel(error: AppError) {
        val readable = LocalReadableInset.current
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "header") {
                ProfileHeader(
                    handle = "Android", name = null, feed = null, isFollowing = false,
                    onToggleFollow = {}, onOpenAvatar = {}, onOpenBanner = {}
                )
            }
            item(key = "error") {
                ErrorPanel(error = error, onRetry = {}, modifier = Modifier.fillParentMaxHeight(0.5f).padding(horizontal = readable))
            }
        }
    }

    // Delete folder: two subreddits going back to Main, one, and an empty folder without a line.
    @Test
    fun deleteFolder() = capture("folders_delete_dialog", window = true) { DeleteFolderDialog("Tech", 2, {}, {}) }

    @Test
    fun deleteFolderOneAndEmpty() = onPhone {
        drawn { DeleteFolderDialog("Tech", 1, {}, {}) }
        shot("folders_delete_dialog_one_phone_light")
        drawn { DeleteFolderDialog("News", 0, {}, {}) }
        shot("folders_delete_dialog_empty_phone_light")
    }

    @Test
    fun deleteFolderEdge() = onPhone(fontScale = 2f) {
        drawn { DeleteFolderDialog("Tech", 2, {}, {}) }
        shot("folders_delete_dialog_edge_font200")
    }

    // New folder from the filing dialog: the title, the field, Back and Create.
    @Test
    fun newFolder() = listOf(1f to "phone_light", 2f to "edge_font200").forEach { (scale, variant) ->
        onPhone(fontScale = scale) {
            drawn {
                FolderDialog(
                    title = "File r/Android", folders = listOf("Main", "Tech"), selected = "Main", everything = null,
                    onSelect = {}, onDismiss = {}
                )
            }
            compose.onNode(hasText("New folder") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
            shot("folder_dialog_new_$variant")
        }
    }

    // Settings: each section opened, then each tile's dialog by a long press, closed by Done. Only the action tiles and
    // the dimmed switch tiles open one: a switch tile that can toggle toggles on its tap and its long press (SettingsTiles'
    // SwitchTileView), so Pure black, Glass effects, Show counts, Compact posts, Square avatars, the three Media
    // switches, Keep my place and Check for new posts have no dialog to draw. Wi-Fi only, Notify about new posts and
    // Update by itself are dimmed here (Check for new posts is off by default, Store is not installed).
    @Test
    fun settingsAppearance() = settingsTiles("Appearance", "textSize" to "Text size")

    @Test
    fun settingsReading() = settingsTiles("Reading", "redditLinks" to "Open Reddit links in Frontr")

    @Test
    fun settingsBackground() = settingsTiles(
        "Background updates",
        "syncWifi" to "Wi-Fi only", "notify" to "Notify about new posts", "frequency" to "Frequency"
    )

    @Test
    fun settingsStorage() = settingsTiles("Storage", "keep" to "Keep posts")

    @Test
    fun settingsSubreddits() = settingsTiles("Subreddits", "export" to "Export subreddits", "import" to "Import subreddits")

    @Test
    fun settingsSupport() = settingsTiles("Support", "log" to "Activity log")

    @Test
    fun settingsAbout() = settingsTiles("About", "thanks" to "Thanks", "self" to "Update by itself")

    @Test
    fun settingsThanksEdge() = settingsTiles("About", "thanks" to "Thanks", fontScale = 2f, variant = "edge_font200")

    // Clear saved posts: a tap on the Saved posts tile.
    @Test
    fun settingsClearSavedPosts() = onPhone {
        drawn { SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {}) }
        openSection("Storage")
        compose.onAllNodesWithContentDescription("Saved posts").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        shot("settings_clear_saved_posts_phone_light")
    }

    // The guide's tiles, as WelcomeScreen builds them, each with the dialog its long press opens.
    @Test
    fun guideTiles() = onPhone {
        listOf("media", "refresh", "updates", "notify", "links").forEach { id ->
            drawn { GuideWith(id) }
            shot("guide_tile_${id}_phone_light")
        }
    }

    @Test
    fun guideTilesEdge() = onPhone(fontScale = 2f) {
        drawn { GuideWith("updates") }
        shot("guide_tile_updates_edge_font200")
    }

    @Composable
    private fun GuideWith(id: String) {
        val tiles = rememberSetupTiles()
        WelcomeContent(tiles, reopened = true, onStart = {})
        tiles.firstOrNull { it.id == id }?.let { SetupTileDialog(it, onDismiss = {}) }
    }

    private fun settingsTiles(
        section: String,
        vararg tiles: Pair<String, String>,
        fontScale: Float = 1f,
        variant: String = "phone_light"
    ) = onPhone(fontScale) {
        drawn { SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {}) }
        openSection(section)
        tiles.forEach { (id, title) ->
            // A tile's description is its title (SettingsTiles' TileFace semantics).
            compose.onAllNodesWithContentDescription(title).onFirst().performSemanticsAction(SemanticsActions.OnLongClick)
            compose.waitForIdle()
            shot("settings_tile_${id}_$variant")
            compose.onNode(hasText("Done") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
        }
    }

    // SettingsScreenshotTest's tap, through the row's own OnClick action: a touch would leave the row's ripple, which the
    // framework animates off Compose's clock, so each run would catch it at another point.
    private fun openSection(name: String) {
        compose.onAllNodes(hasText(name) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    // captureEdgeWindow's frame, one picture at a time: a phone by day at [fontScale], the qualifiers and the font scale
    // put back after.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#captureEdgeWindow
    private fun onPhone(fontScale: Float = 1f, block: () -> Unit) {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
            RuntimeEnvironment.setFontScale(fontScale)
            block()
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }

    private fun drawn(body: @Composable () -> Unit) {
        val picture = edgePictures++
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                FrontrTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                        key(picture) {
                            Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                                ReadableScroll { body() }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun shot(name: String) = captureScreenRoboImage("src/test/screenshots/$name.png", roborazziOptions = edgeOptions)

    // ScreenshotBase's pictures counter, for these pictures: a key per picture gives each its own saved state.
    private var edgePictures = 1000

    // ScreenshotBase's options: pixel-perfect, recorded at half size.
    private val edgeOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
    )
}
