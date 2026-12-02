package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import com.frontr.app.feature.settings.RefreshDialog
import com.frontr.app.feature.settings.SettingsIcons
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.component.SettingsActionTile
import com.frontr.app.ui.component.SettingsSectionTitle
import com.frontr.app.ui.component.SettingsTileGrid
import com.frontr.app.ui.component.SyncFrequency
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
 * The setting "Refresh at launch" as a tile of Settings' Reading section (requests.md point 21), the same TileFace and
 * size as Start on and Reddit links, its value the tile's state ("1 h", "Every launch", "Never"). A tap opens the app's
 * own dialog, SettingsScreen.kt's RefreshDialog (ZoneAlertDialog, ChoiceDialog's frame: title, the value as text, Done)
 * holding the app's GlassSlider with nine stops. The dialog is a real window, so its pictures are the window's, as
 * AlertDraftScreenshotTest takes them (captureEdgeWindow).
 * Pictures: launch_refresh_draft_tile (the section at the default 1 h), launch_refresh_draft_dialog_1h and
 * launch_refresh_draft_dialog_never (the dialog over the section), and the tile and the 1 h dialog at 200 % text and on a
 * 360 dp phone. The stops are the kit's SyncFrequency (ui/component/LaunchRefresh.kt), Feeder's with Every launch first:
 * https://github.com/spacecowboy/Feeder/blob/master/app/src/main/java/com/nononsenseapps/feeder/archmodel/SettingsStore.kt#SyncFrequency
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/LaunchRefreshDraftScreenshotTest.kt#LaunchRefreshDraftScreenshotTest
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#captureEdgeWindow
 * not ported: RefreshDialog (the test's copy of the dialog: SettingsScreen.kt's RefreshDialog is drawn), edgeDialog's
 * picture of the section behind the dialog (launch_refresh_draft_dialog_1h_behind: the window's picture holds both),
 * the Share as Nitter switch tile and the X links tile (X only; Frontr's Reading section holds Start on and Reddit
 * links), SyncFrequency's stringId (plain text here), setSyncFrequency's storage and schedulePeriodicRssSync (a draft
 * keeps nothing, nothing runs in the background)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class LaunchRefreshDraftScreenshotTest : ScreenshotBase() {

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

    // The Reading section's tiles, as SettingsScreen builds them (fixed values), the new one among them. Each opens
    // something in the app, so each carries an onClick: without one the kit draws a tile as the page's text.
    private fun tiles(stop: SyncFrequency) = listOf(
        SettingsActionTile(
            id = "startTab", name = "Start on", title = "Start on", icon = FrontrIcons.Home,
            value = "Home", summary = "Home", onClick = {}
        ),
        SettingsActionTile(
            id = "refreshLaunch", name = "Refresh at launch", title = "Refresh at launch", icon = SettingsIcons.Timer,
            value = stop.tile, summary = stop.line, onClick = {}
        ),
        SettingsActionTile(
            id = "redditLinks", name = "Reddit links", title = "Open Reddit links in Frontr", icon = SettingsIcons.Link,
            value = "Off", summary = "Turn on Open supported links", onClick = {}
        )
    )

    @Test
    fun tile() = capture("launch_refresh_draft_tile") { Reading(defaultSyncFrequency, open = false) }

    @Test
    fun dialogOneHour() = capture("launch_refresh_draft_dialog_1h", window = true) { Reading(defaultSyncFrequency, open = true) }

    @Test
    fun dialogNever() = capture("launch_refresh_draft_dialog_never", window = true) { Reading(SyncFrequency.NEVER, open = true) }

    @Test
    fun edge() = captureEdge("launch_refresh_draft_tile") { Reading(defaultSyncFrequency, open = false) }

    @Test
    fun edgeDialog() = captureEdgeWindow("launch_refresh_draft_dialog_1h") { Reading(defaultSyncFrequency, open = true) }

    // The Reading section, and over it the app's dialog a tap on the tile opens; the slider moves the stop it shows.
    @Composable
    private fun Reading(start: SyncFrequency, open: Boolean) {
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            SettingsSectionTitle("Reading")
            SettingsTileGrid(tiles(start))
        }
        if (open) {
            var stop by remember { mutableStateOf(start) }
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
