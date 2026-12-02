package com.frontr.app.screenshot

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.feature.accounts.AccountRow
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.BarTitle
import com.frontr.app.ui.component.DropdownMenuGroup
import com.frontr.app.ui.component.DropdownMenuItem
import com.frontr.app.ui.component.FloatingPane
import com.frontr.app.ui.component.GroupSpacing
import com.frontr.app.ui.component.TopActionSize
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.icon.FrontrIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

/**
 * DRAFT (requests.md point 63), nothing of app/src/main changes: (a) a folder's long press menu drawn inline as HoldMenu
 * draws it, no popup: the page blurred and dimmed, the held row crisp and lifted over it, the actions of GlassMenu
 * (DropdownMenuGroup, DropdownMenuItem) under it or above it; (b) the add action as a medium extended FAB in glass at
 * the bottom centre. Pictures folders_menu_draft_open (Tech's), _low (the last row's, no room under it),
 * folders_add_draft, each with its _edge_ pictures.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersRowDraftScreenshotTest.kt#FoldersRowDraftScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersScreenshotTest.kt#FoldersScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/HoldMenu.kt#HoldMenu
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui/src/commonMain/kotlin/androidx/compose/ui/draw/Blur.kt#blur
 * https://raw.githubusercontent.com/Kyant0/AndroidLiquidGlass/kmp/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/destinations/DialogContent.kt#DialogContent
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/GlassMenu.kt#GlassMenu
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingActionButton.kt#MediumExtendedFloatingActionButton
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/ExtendedFabMediumTokens.kt#ExtendedFabMediumTokens
 * not ported: the view model, the store, the dialogs, the open folder with its subs and buttons, MovableAction's drag
 * and snap (the FAB sits at its startFraction 2.5f place), HoldMenu's Dialog and BlurBehind window blur (the page's own
 * blur stands in, Blur.kt), its close fade, rise spring (the picture is at full rise), reactions bar, stacked layout,
 * clipped copy, HoldPalette and popIn (GlassMenu's groups are the actions), GlassMenu's Popup, position provider and
 * other items, DialogContent's glass panel and slider (only its dim), ExtendedFloatingActionButton's elevation,
 * ripple and expand animation, ShapeDefaults.LargeIncreased (internal in Material 3 1.5.0: ExtraLarge instead)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FoldersMenuDraftScreenshotTest : ScreenshotBase() {

    private val longName = "Everything about Android phones, custom ROMs and the people who build them"
    private val folders = listOf("Main", "Tech", longName)

    // The last row sits at the bottom once scrolled to the end: no room under it, the actions go above.
    private val manyFolders = listOf("Main", "Tech") + (1..12).map { "Folder $it" } + longName
    private val rows = listOf(
        AccountRow("Android", "r/Android", null, FIXED_NOW),
        AccountRow("linux", "r/linux", null, FIXED_NOW, folder = "Tech"),
        AccountRow("GrapheneOS", "r/GrapheneOS", null, FIXED_NOW, folder = "Tech"),
        AccountRow("fdroid", "r/fdroid", null, FIXED_NOW, folder = longName)
    )

    private fun settle() {
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // A long press as a finger does, Compose's own longClick on the row's semantics, then frames.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersScreenshotTest.kt#holdTech
    private fun hold(name: String) {
        compose.onNodeWithContentDescription("$name, closed").performTouchInput { longClick() }
        settle()
    }

    // The list scrolled to its last folder, then held.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersScreenshotTest.kt#scrolledToEnd
    private fun holdLast() {
        settle()
        compose.onNode(hasScrollAction()).performScrollToIndex(manyFolders.size)
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        hold(longName)
    }

    @Test
    fun open() = capture("folders_menu_draft_open", interact = { hold("Tech") }) { Page(folders, false) }

    @Test
    fun openEdge() = captureEdge("folders_menu_draft_open", interact = { hold("Tech") }) { Page(folders, false) }

    @Test
    fun low() = capture("folders_menu_draft_low", interact = ::holdLast) { Page(manyFolders, false) }

    @Test
    fun add() = capture("folders_add_draft", interact = ::settle) { Page(folders, true) }

    @Test
    fun addEdge() = captureEdge("folders_add_draft", interact = ::settle) { Page(folders, true) }

    // FoldersContent's page: title first in the list, the rows, the action at the bottom centre. A held row blurs and
    // dims the page, then HoldMenu's order: the row again lifted, the actions beside it.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersRowDraftScreenshotTest.kt#Page
    @Composable
    private fun Page(names: List<String>, fab: Boolean) {
        val density = LocalDensity.current
        val statusTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
        val navigationBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
        var held by remember { mutableStateOf<String?>(null) }
        val bounds = remember { mutableStateMapOf<String, Rect>() }
        // Where this page starts in the window: the row bounds are the window's, as HoldMenu maps them with the
        // dialog's origin (positionOnScreen), so the overlay below is drawn in the page's own coordinates.
        var origin by remember { mutableStateOf(Offset.Zero) }
        var page by remember { mutableStateOf(IntSize.Zero) }
        // Kyant0's DialogContent: isLightTheme here from the app's own theme, not isSystemInDarkTheme.
        // https://raw.githubusercontent.com/Kyant0/AndroidLiquidGlass/kmp/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/destinations/DialogContent.kt#DialogContent
        val isLightTheme = LocalGlass.current?.dark != true
        val dim = if (isLightTheme) Color(0xFF29293A).copy(0.23f) else Color(0xFF121212).copy(0.56f)
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { origin = it.positionInWindow() }
                .onSizeChanged { page = it }
        ) {
            // The whole page, the held row's place included, under HoldMenu's BlurBehind radius (24 dp).
            // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui/src/commonMain/kotlin/androidx/compose/ui/draw/Blur.kt#blur
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (held != null) Modifier.blur(24.dp, BlurredEdgeTreatment.Unbounded) else Modifier)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp + LocalReadableInset.current,
                        end = 16.dp + LocalReadableInset.current,
                        top = 0.dp,
                        bottom = navigationBottom + 16.dp + TopActionSize + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "title") {
                        Box(
                            Modifier.fillMaxWidth().padding(top = statusTop + 16.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) { BarTitle("Folders") }
                        }
                    }
                    items(names, key = { it }) { name ->
                        Box(Modifier.onGloballyPositioned { bounds[name] = it.boundsInWindow() }) {
                            FolderZone(name, described = true, onHold = { if (name != FollowedAccount.MAIN) held = name })
                        }
                    }
                }
                if (fab) {
                    // MovableAction's place: startFraction 2.5f, the bottom centre, 16 dp over the navigation bar.
                    Box(
                        Modifier.fillMaxSize().padding(bottom = navigationBottom + 16.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) { AddFab() }
                }
            }
            val name = held
            val at = name?.let { bounds[it] }
            if (name != null && at != null) {
                val local = at.translate(-origin)
                // The dim over the blur; a tap on it closes.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(dim)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { held = null }
                )
                HoldActions(name, local, page) { held = null }
            }
        }
    }

    // HoldMenu's item above the veil (scale 1.05 around the centre, 4 dp up, full rise) and its pane under it, 10 dp
    // past the lift's bottom, above it when the room under it (window less safeDrawing's bottom less 12 dp) is shorter.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/HoldMenu.kt#HoldMenu
    @Composable
    private fun HoldActions(name: String, bounds: Rect, window: IntSize, onClose: () -> Unit) {
        val density = LocalDensity.current
        val gap = with(density) { 10.dp.roundToPx() }
        val edge = with(density) { 12.dp.roundToPx() }
        val bars = WindowInsets.safeDrawing
        val top = bars.getTop(density) + edge
        val bottomLimit = window.height - bars.getBottom(density) - edge
        val msgH = bounds.height.roundToInt()
        val rise4 = with(density) { 4.dp.roundToPx() }
        val liftTop = (msgH * 0.025f).roundToInt() + rise4
        val liftBottom = ((msgH * 0.025f).roundToInt() - rise4).coerceAtLeast(0)
        // The held row, drawn again crisp at its own bounds.
        Box(
            Modifier
                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                .graphicsLayer {
                    scaleX = 1.05f
                    scaleY = 1.05f
                    translationY = -4.dp.toPx()
                }
        ) {
            FolderZone(name, described = false, onHold = {})
        }
        // The actions: GlassMenu's groups in a column, a Layout deciding below or above once its height is known.
        Layout(
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(GroupSpacing)) {
                    DropdownMenuGroup(index = 0, count = 2) {
                        DropdownMenuItem(
                            text = "Rename",
                            onClick = onClose,
                            leadingIcon = { Icon(FrontrIcons.Edit, contentDescription = null, modifier = Modifier.size(24.dp)) }
                        )
                    }
                    DropdownMenuGroup(index = 1, count = 2) {
                        DropdownMenuItem(
                            text = "Delete",
                            onClick = onClose,
                            color = MaterialTheme.colorScheme.error,
                            leadingIcon = {
                                Icon(
                                    FrontrIcons.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { measurables, constraints ->
            // GlassMenu's MenuWidth (280 dp), never wider than the screen less 2 x 16 dp.
            val width = minOf(280.dp.roundToPx(), (constraints.maxWidth - 2 * 16.dp.roundToPx()).coerceAtLeast(0))
            val pane = measurables.first().measure(
                androidx.compose.ui.unit.Constraints(minWidth = width, maxWidth = width, maxHeight = constraints.maxHeight)
            )
            val msgTop = bounds.top.roundToInt()
            val below = bounds.bottom.roundToInt() + liftBottom + gap
            val fitsBelow = pane.height <= bottomLimit - below
            val y = if (fitsBelow) below else (msgTop - liftTop - gap - pane.height).coerceAtLeast(top)
            val x = holdX(bounds.left.roundToInt(), bounds.right.roundToInt(), pane.width, window.width, 0, edge)
            layout(constraints.maxWidth, constraints.maxHeight) { pane.place(IntOffset(x, y)) }
        }
    }

    // HoldPlacement.x, private in HoldMenu.kt, ported whole: the pane centred on the item, kept in the column.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/HoldMenu.kt#HoldPlacement
    private fun holdX(bubbleLeft: Int, bubbleRight: Int, width: Int, windowWidth: Int, columnInset: Int, edge: Int): Int {
        val centred = bubbleLeft + ((bubbleRight - bubbleLeft - width).toFloat() / 2f).roundToInt()
        val low = columnInset + edge
        val high = windowWidth - columnInset - edge - width
        return if (high < low) low else centred.coerceIn(low, high)
    }

    // The row of the draft, one tap target; described gives it the semantics the long click finds.
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun FolderZone(name: String, described: Boolean, onHold: () -> Unit) {
        val count = rows.count { it.folder == name }
        ZoneSurface(shape = ShapeDefaults.ExtraLarge, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (described) {
                            Modifier
                                .semantics { contentDescription = "$name, closed" }
                                .combinedClickable(role = Role.Button, onClick = {}, onLongClick = onHold)
                        } else Modifier
                    )
                    .heightIn(min = 64.dp)
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when (count) {
                            0 -> "Empty"
                            1 -> "1 subreddit"
                            else -> "$count subreddits"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(FrontrIcons.ExpandMore, contentDescription = null, modifier = Modifier.padding(start = 12.dp).size(24.dp))
            }
        }
    }

    // Medium extended FAB in glass. Values of ExtendedFabMediumTokens: ContainerHeight 80, IconSize 28, Leading and
    // TrailingSpace 26, IconLabelSpace 12, LabelText TitleLarge, ContainerShape CornerLargeIncreased.
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/ExtendedFabMediumTokens.kt#ExtendedFabMediumTokens
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingActionButton.kt#MediumExtendedFloatingActionButton
    // ShapeDefaults.LargeIncreased is internal in Material 3 1.5.0: ExtraLarge, the suite's role for a pane, instead.
    @Composable
    private fun AddFab() {
        FloatingPane(shape = ShapeDefaults.ExtraLarge, onClick = {}) {
            Row(
                Modifier.heightIn(min = 80.dp).padding(start = 26.dp, end = 26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(FrontrIcons.Add, contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text("New folder", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
