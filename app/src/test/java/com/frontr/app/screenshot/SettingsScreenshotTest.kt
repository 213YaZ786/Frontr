package com.frontr.app.screenshot

import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.data.accounts.SubscriptionCodec
import com.frontr.app.data.settings.Settings
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.di.appModule
import com.frontr.app.feature.settings.SettingsScreen
import com.frontr.app.feature.settings.SettingsViewModel
import java.io.File
import org.koin.androidx.compose.koinViewModel
import org.robolectric.Shadows.shadowOf
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Settings as drawn on a phone and a tablet, by day and by night, with the settings a first run has. Ported from
 * Language's SettingsScreenshotTest, as LinkedOut's (its commit 6f8bbce) is
 * https://github.com/213YaZ786/Language/blob/main/app/src/test/java/com/yaz/language/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
 * which is written as SMS's PersonPageScreenshotTest (the capture itself is ScreenshotBase's): as it opens (the
 * sections folded on a phone, the first one's page beside the list on a tablet), then each of two other sections
 * opened by a tap on its row, as Compose's testing guide taps a node found by its text
 * https://developer.android.com/develop/ui/compose/testing/interactions
 *
 * Language splits its screen into a content function that takes its settings. Frontr's screen reads its settings
 * through a view model, so Koin is started here with the app's own module instead, as the app starts it: the stores
 * are read from an empty files folder, which gives the defaults.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SettingsScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // A row is found by its text: on a tablet the open section's name is on its row and on its page, so the first.
    private fun ComposeTestRule.tap(text: String) {
        onAllNodesWithText(text).onFirst().performClick()
        waitForIdle()
    }

    private fun screen(name: String, open: String? = null, plain: Boolean = false) = capture(name, interact = {
        if (open != null) compose.tap(open)
    }, plain = plain) {
        SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {})
    }

    @Test
    fun folded() = screen("settings")

    @Test
    fun appearance() = screen("settings_appearance", open = "Appearance")

    // "Glass effects" off: stock Material 3 (Suite U19); appearance with ScreenshotBase's plain.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#appearance
    @Test
    fun appearancePlain() = screen("settings_appearance", open = "Appearance", plain = true)

    @Test
    fun about() = screen("settings_about", open = "About")

    // Point 102: Back up and Restore, then a file with other settings than the phone's, which asks before it uses them,
    // drawn over the real page. The file is picked by its address, as the app's own import test does:
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/feature/settings/ImportMessageTest.kt#importText
    @Test
    fun backup() = screen("settings_backup", open = "Backup")

    @Test
    fun backupEdge() = captureEdge("settings_backup", interact = { compose.tap("Backup") }, small200 = true) {
        SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {})
    }

    private lateinit var model: SettingsViewModel

    @Composable
    private fun Restoring() {
        model = koinViewModel()
        SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {}, viewModel = model)
    }

    private fun restore() {
        val file = File(compose.activity.cacheDir, "backup.json")
        file.writeText(SubscriptionCodec.export(emptyList(), emptyList(), settings = Settings(pureBlack = true, glass = false)))
        model.importAccounts(Uri.fromFile(file))
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            model.settingsToImport.value != null
        }
        compose.waitForIdle()
        compose.onNodeWithText("Use this file's settings?").assertExists()
    }

    @Test
    fun restoreDialog() = capture("settings_restore_dialog", window = true, interact = ::restore) { Restoring() }

    @Test
    fun restoreDialogEdge() = captureEdge("settings_restore_dialog", window = true, interact = ::restore, small200 = true) { Restoring() }

    // About at 200 % and on a 360 dp phone: its tiles, then the version and Thanks as the page's text, the page scrolled
    // to Thanks through its scroll action as Compose's testing guide scrolls to a node. ScreenshotBase's captureEdge with
    // this file's tap, as the drafts take their edge pictures
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/ScreenshotBase.kt#captureEdge
    // https://developer.android.com/develop/ui/compose/testing/interactions
    @Test
    fun aboutEdge() = captureEdge("settings_about", interact = {
        compose.tap("About")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Thanks"))
        compose.waitForIdle()
    }) {
        SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {})
    }

    // Background updates with Check for new posts off, a first run's: Wi-Fi only, Notify and Frequency are not there.
    // This file's screen, as about() takes it
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
    @Test
    fun background() = screen("settings_background", open = "Background updates")

    // The same with Check for new posts on: its four tiles. Written to the app's own SettingsStore (from Koin, as the
    // screen's view model gets it) as the switch writes it, without the tap, so no worker is scheduled and no battery
    // page asked for; put back after.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/settings/SettingsStore.kt#update
    @Test
    fun backgroundOn() = withBackgroundSync {
        screen("settings_background_on", open = "Background updates")
    }

    @Test
    fun backgroundOnEdge() = withBackgroundSync {
        captureEdge("settings_background_on", interact = { compose.tap("Background updates") }) {
            SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {})
        }
    }

    // Reading with "Sensitive communities" off, a first run's, then on (point 88), each in the variants above: phone and
    // tablet by day and by night, then 200 % and a 360 dp phone. Written to the store as withBackgroundSync writes,
    // and put back after.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
    @Test
    fun reading() = screen("settings_reading", open = "Reading")

    @Test
    fun readingEdge() = captureEdge("settings_reading", interact = { compose.tap("Reading") }) {
        SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {})
    }

    @Test
    fun readingSensitive() = withSensitive {
        screen("settings_reading_sensitive", open = "Reading")
    }

    @Test
    fun readingSensitiveEdge() = withSensitive {
        captureEdge("settings_reading_sensitive", interact = { compose.tap("Reading") }) {
            SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {})
        }
    }

    private fun withSensitive(block: () -> Unit) {
        val store = GlobalContext.get().get<SettingsStore>()
        store.update { it.copy(showSensitive = true) }
        try {
            block()
        } finally {
            store.update { it.copy(showSensitive = false) }
        }
    }

    private fun withBackgroundSync(block: () -> Unit) {
        val store = GlobalContext.get().get<SettingsStore>()
        store.update { it.copy(backgroundSync = true) }
        try {
            block()
        } finally {
            store.update { it.copy(backgroundSync = false) }
        }
    }
}
