package com.frontr.app.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.feature.accounts.AccountRow
import com.frontr.app.feature.accounts.FoldersContent
import org.junit.Test
import org.junit.runner.RunWith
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

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/FoldersRowDraftScreenshotTest.kt#menu
    @Test
    fun menu() = capture("folders_screen_menu", interact = ::holdTech) { Page(folders, rows) }

    // The last folder held once the list is scrolled to its end: no room under it, the actions go above it.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/FoldersScreenshotTest.kt#scrolledToEnd
    @Test
    fun menuLow() = capture("folders_screen_menu_low", interact = ::holdLast) { Page(manyFolders, rows) }

    // The menu at 200 % text and on a 360 dp phone.
    @Test
    fun menuEdge() = captureEdge("folders_screen_menu", interact = ::holdTech) { Page(folders, rows) }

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
