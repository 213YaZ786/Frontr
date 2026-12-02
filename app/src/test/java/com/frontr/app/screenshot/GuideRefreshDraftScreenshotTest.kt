package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import com.frontr.app.feature.settings.RefreshDialog
import com.frontr.app.feature.settings.SettingsIcons
import com.frontr.app.feature.welcome.WelcomeContent
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.component.SetupTile
import com.frontr.app.ui.component.defaultSyncFrequency
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.glassGround
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.icon.FrontrIcons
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
 * The welcome guide as the app draws it (WelcomeContent: the mark, "Reddit reader", the tiles, the round Start) with
 * the tile "Refresh at launch" (requests.md point 22), the Settings tile's icon (SettingsIcons.Timer), its state the
 * stop's tile label ("1 h"), a preset so done, not required. Frontr's guide has no Sources tile (X only, as the other
 * readers' own sources): the tile comes right after Save media. guide_refresh_draft_dialog shows the dialog the tile
 * opens, the app's own: SettingsScreen.kt's RefreshDialog, as WelcomeScreen.kt's tile menu calls it, over the guide, at
 * 1 h. The dialog is a real window, so its pictures are the window's, as AlertDraftScreenshotTest takes them
 * (captureEdgeWindow). Both with their 200 % text and 360 dp edges.
 * The stops are Feeder's SyncFrequency (the app holds it as ui/component/LaunchRefresh.kt SyncFrequency):
 * https://github.com/spacecowboy/Feeder/blob/master/app/src/main/java/com/nononsenseapps/feeder/archmodel/SettingsStore.kt#SyncFrequency
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/GuideRefreshDraftScreenshotTest.kt#GuideRefreshDraftScreenshotTest
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#captureEdgeWindow
 * not ported: RefreshDialog (the test's copy of the dialog: SettingsScreen.kt's RefreshDialog is drawn), edgeDialog's
 * picture of the guide behind the dialog (guide_refresh_draft_dialog_behind: the window's picture holds both), the
 * test's Stop enum (the kit's SyncFrequency takes its place), GuideContent (Frontr's own WelcomeContent draws its guide,
 * with the Start cookie in place of the pinned BoldButton), MTGA's Sources and X links tiles (X only), SyncFrequency's
 * stringId (plain text here), setSyncFrequency's storage and schedulePeriodicRssSync (a draft keeps nothing, nothing
 * runs in the background)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class GuideRefreshDraftScreenshotTest : ScreenshotBase() {

    // The tiles read the app's marks and settings through Koin, as in PullDotsDraftScreenshotTest.
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private fun tile(
        id: String, name: String, icon: ImageVector, state: String, summary: String,
        done: Boolean, error: Boolean = false, onClick: () -> Unit = {}
    ) = SetupTile(
        id = id, name = name, title = name, icon = icon, state = state, summary = summary, done = done,
        required = false, error = error, onClick = onClick
    )

    // WelcomeScreen.kt's tiles with fixed states, their summaries the app's, the new one after Save media.
    private val tiles = listOf(
        tile("media", "Save media", FrontrIcons.Download, "Posts only", "Saved to Pictures and Movies", done = true),
        tile("refresh", "Refresh at launch", SettingsIcons.Timer, defaultSyncFrequency.tile,
            "Feeds older than this are read again", done = true),
        tile("updates", "Updates", SettingsIcons.Update, "Install", "Tell you, or install when you leave the app", done = true),
        tile("notify", "New posts", FrontrIcons.Bell, "Off", "Checks in the background, uses battery", done = true),
        tile("links", "Reddit links", SettingsIcons.Link, "Off", "Open reddit.com links in Frontr", done = false)
    )

    @Test
    fun draft() = capture("guide_refresh_draft") { Guide(open = false) }

    @Test
    fun dialog() = capture("guide_refresh_draft_dialog", window = true) { Guide(open = true) }

    @Test
    fun edge() = captureEdge("guide_refresh_draft") { Guide(open = false) }

    @Test
    fun edgeDialog() = captureEdgeWindow("guide_refresh_draft_dialog") { Guide(open = true) }

    // The guide, and over it the app's dialog the Refresh at launch tile opens, as WelcomeScreen.kt's tile menu does.
    @Composable
    private fun Guide(open: Boolean) {
        WelcomeContent(tiles, reopened = false, onStart = {})
        if (open) {
            var stop by remember { mutableStateOf(defaultSyncFrequency) }
            RefreshDialog(selected = stop, onPick = { stop = it }, onDismiss = {})
        }
    }

    // ScreenshotBase's captureEdge with the window's capture, since the dialog is a window of its own (onRoot finds two
    // roots): the screen at 200 % text and on a 360 dp phone, by day, the font scale and the qualifiers put back after.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#captureEdgeWindow
    private fun captureEdgeWindow(name: String, body: @Composable () -> Unit) {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            listOf(
                Triple("font200", "w411dp-h914dp-420dpi", 2f),
                Triple("narrow", "w360dp-h760dp-xhdpi", 1f)
            ).forEach { (edge, qualifiers, fontScale) ->
                RuntimeEnvironment.setQualifiers(qualifiers)
                RuntimeEnvironment.setFontScale(fontScale)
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
                captureScreenRoboImage("src/test/screenshots/${name}_edge_${edge}.png", roborazziOptions = edgeOptions)
            }
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }

    // ScreenshotBase's pictures counter, for the edge pictures: a key per picture gives each its own saved state.
    private var edgePictures = 1000

    // ScreenshotBase's options: pixel-perfect, recorded at half size.
    private val edgeOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
    )
}
