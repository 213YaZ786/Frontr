package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.feature.accounts.AccountRow
import com.frontr.app.feature.accounts.FoldersContent
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.glassGround
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The real Folders screen (point 57): FoldersContent, the stateless page FoldersScreen calls, over fixed folders: Main,
 * Tech, a folder with a very long name, and none but Main. The add button shows at the bottom centre (MovableAction's
 * startFraction). Pictures folders_screen_three and folders_screen_empty, each on a phone and a tablet by day and by
 * night, then _edge_font200 and _edge_narrow.
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FoldersScreen
 * not ported: the view model, the store, the new folder, rename and delete dialogs
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FoldersScreenshotTest : ScreenshotBase() {

    // MovableAction places itself after the first frame: frames are given before the picture.
    private fun settle() {
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    private val longName = "Everything about Android phones, custom ROMs and the people who build them"
    private val folders = listOf("Main", "Tech", longName)
    private val rows = listOf(
        AccountRow("Android", "r/Android", null, FIXED_NOW),
        AccountRow("linux", "r/linux", null, FIXED_NOW, folder = "Tech"),
        AccountRow("GrapheneOS", "r/GrapheneOS", null, FIXED_NOW, folder = "Tech"),
        AccountRow("fdroid", "r/fdroid", null, FIXED_NOW, folder = longName)
    )

    // A long press on Tech's row, as a finger does: the real HoldMenu opens, frames let it lift. Ported from
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/FoldersRowDraftScreenshotTest.kt#menu
    // with Compose's own longClick, https://developer.android.com/reference/kotlin/androidx/compose/ui/test/package-summary#(androidx.compose.ui.test.TouchInjectionScope).longClick(androidx.compose.ui.geometry.Offset,kotlin.Long)
    private fun holdTech() {
        compose.onNodeWithContentDescription("Tech, closed").performTouchInput { longClick() }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/FoldersRowDraftScreenshotTest.kt#open
    @Test
    fun open() = capture("folders_screen_open", interact = ::settle) { Page(folders, rows, "Tech") }

    // HoldMenu is a Dialog, blurring the activity's window behind it: the picture is the window's (window = true).
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/FoldersRowDraftScreenshotTest.kt#menu
    @Test
    fun menu() = capture("folders_screen_menu", interact = ::holdTech, window = true) { Page(folders, rows) }

    // The last folder held once the list is scrolled to its end: no room under it, the actions go above it.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/FoldersScreenshotTest.kt#scrolledToEnd
    @Test
    fun menuLow() = capture("folders_screen_menu_low", interact = ::holdLast, window = true) { Page(manyFolders, rows) }

    // The menu at 200 % text and on a 360 dp phone: ScreenshotBase's captureEdge, the window captured since the menu is a
    // Dialog, as PostMenuScreenshotTest's menuFont200.
    @Test
    fun menuEdge() {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            listOf(
                Triple("font200", "w411dp-h914dp-420dpi", 2f),
                Triple("narrow", "w360dp-h760dp-xhdpi", 1f)
            ).forEach { (edge, qualifiers, fontScale) ->
                RuntimeEnvironment.setQualifiers(qualifiers)
                RuntimeEnvironment.setFontScale(fontScale)
                compose.activity.setContent {
                    CompositionLocalProvider(LocalInspectionMode provides true) {
                        FrontrTheme(darkTheme = false, dynamicColor = false) {
                            val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                            CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                                key(edge) {
                                    Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                                        ReadableScroll { Page(folders, rows) }
                                    }
                                }
                            }
                        }
                    }
                }
                compose.waitForIdle()
                holdTech()
                captureScreenRoboImage("src/test/screenshots/folders_screen_menu_edge_${edge}.png", roborazziOptions = edgeOptions)
            }
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }

    // ScreenshotBase's options: pixel-perfect, recorded at half size.
    private val edgeOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
    )

    // One frame of Tech's row on its way from its place to the middle (HoldMenu's travel on Material 3 Expressive's
    // default spatial spring), on a phone by day: the clock held as the testing recipe disables autoAdvance, the long
    // press, then frames one by one, the picture, the clock given back.
    // https://developer.android.com/develop/ui/compose/testing/synchronization
    @Test
    fun menuTravel() {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        try {
            RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
            compose.activity.setContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    FrontrTheme(darkTheme = false, dynamicColor = false) {
                        val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                        CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                            key("travel") {
                                Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                                    ReadableScroll { Page(folders, rows) }
                                }
                            }
                        }
                    }
                }
            }
            compose.waitForIdle()
            compose.mainClock.autoAdvance = false
            compose.onNodeWithContentDescription("Tech, closed").performTouchInput { longClick() }
            // With the clock held, waitForIdle lets the menu's window lay out between frames without moving the clock.
            repeat(TRAVEL_FRAMES) {
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
            }
            captureScreenRoboImage("src/test/screenshots/folders_screen_menu_travel.png", roborazziOptions = edgeOptions)
        } finally {
            compose.mainClock.autoAdvance = true
            RuntimeEnvironment.setQualifiers(savedQualifiers)
        }
    }

    // Frames after the long press: the menu's window measured, then a few frames of the spring.
    private val TRAVEL_FRAMES = 7

    private val manyFolders = listOf("Main", "Tech") + (1..12).map { "Folder $it" } + longName

    private fun holdLast() {
        settle()
        compose.onNode(hasScrollAction()).performScrollToIndex(manyFolders.size)
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("$longName, closed").performTouchInput { longClick() }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/FoldersRowDraftScreenshotTest.kt#openEdge
    @Test
    fun openEdge() = captureEdge("folders_screen_open", interact = ::scrolledToEnd) { Page(folders, rows, "Tech") }

    // The list scrolled to its last folder: the bottom padding leaves it clear of the + button (point 61). Compose's own
    // performScrollToIndex on the scrollable node, as in
    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/integration-tests/lazy-tests/src/androidTest/kotlin/androidx/compose/foundation/lazy/LazyListTest.kt
    private fun scrolledToEnd() {
        settle()
        compose.onNode(hasScrollAction()).performScrollToIndex(folders.size)
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
    }

    // As FoldersScreen calls it, the ground of ScreenshotBase behind it (the button reads no backdrop of the list).
    @Composable
    private fun Page(names: List<String>, shown: List<AccountRow>, opened: String? = null) {
        FoldersContent(
            rows = shown,
            folders = names,
            open = opened,
            snapFraction = null,
            onSnapFraction = {},
            onToggle = {},
            onRename = {},
            onDelete = {},
            onFile = { _, _ -> },
            onCreate = {}
        )
    }

    @Test
    fun three() = capture("folders_screen_three", interact = ::settle) { Page(folders, rows) }

    @Test
    fun empty() = capture("folders_screen_empty", interact = ::settle) { Page(listOf("Main"), emptyList()) }

    @Test
    fun threeEdge() = captureEdge("folders_screen_three", interact = ::settle) { Page(folders, rows) }

    @Test
    fun emptyEdge() = captureEdge("folders_screen_empty", interact = ::settle) { Page(listOf("Main"), emptyList()) }
}
