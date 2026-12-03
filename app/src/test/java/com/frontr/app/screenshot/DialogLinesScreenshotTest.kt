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
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.component.ErrorPanel
import com.frontr.app.ui.component.FolderDialog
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
 * AccountsScreen calls it) and Clear saved posts (a tap on Saved posts of the real SettingsScreen, as
 * SettingsScreenshotTest draws it with the app's Koin module). No Settings or guide tile opens a pane any more (point
 * 69: a tile's tap or long press does what the tile does). The dialogs are real windows, so their pictures are the
 * window's, as AlertDraftScreenshotTest takes them (captureEdgeWindow).
 * Pictures: error_panel_offline and error_panel_refused (phone and tablet, light and dark, refused at 200 % and 360 dp),
 * folders_delete_dialog (the same four, and _edge_font200), folders_delete_dialog_one and _empty, folder_dialog_new
 * (phone light and _edge_font200), settings_clear_saved_posts, each on a phone by day.
 * The sections, tiles and buttons are acted on as Compose's testing guide acts on a node found by its text or
 * description, through their own OnClick action: no position on screen is needed and no ripple is left for a picture
 * to catch mid-way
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

    // "Glass effects" off: stock Material 3 (Suite U19); deleteFolder with ScreenshotBase's plain.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/DialogLinesScreenshotTest.kt#deleteFolder
    @Test
    fun deleteFolderPlain() = capture("folders_delete_dialog", window = true, plain = true) { DeleteFolderDialog("Tech", 2, {}, {}) }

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

    // Clear saved posts: a tap on the Saved posts tile.
    @Test
    fun settingsClearSavedPosts() = onPhone {
        drawn { SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {}) }
        openSection("Storage")
        compose.onAllNodesWithContentDescription("Saved posts").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        shot("settings_clear_saved_posts_phone_light")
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
