package com.frontr.app.feature.accounts

import com.frontr.app.ui.component.ZoneAlertDialog
import com.frontr.app.ui.component.ZoneSurface
import androidx.compose.ui.graphics.Color
import com.frontr.app.ui.component.rememberHaptics
import com.frontr.app.ui.component.BoldButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.frontr.app.ui.component.DropdownMenuGroup
import com.frontr.app.ui.component.DropdownMenuItem
import com.frontr.app.ui.component.GroupSpacing
import com.frontr.app.ui.glass.LocalGlass
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.frontr.app.ui.component.QuietButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.BarTitle
import com.frontr.app.ui.component.MovableAction
import com.frontr.app.ui.component.TopActionSize
import com.frontr.app.ui.component.DialogNameField
import com.frontr.app.ui.component.rememberDialogNameState
import com.frontr.app.data.settings.SettingsStore
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import org.koin.compose.koinInject
import com.frontr.app.ui.icon.FrontrIcons
import org.koin.androidx.compose.koinViewModel

/**
 * Folders, and what is in them.
 *
 * A folder exists as soon as it is created, empty, and Home can show it at
 * once. One folder holds an account, never two, so filing is moving: opening
 * a folder lists every account you follow, a tap moves one in, a second tap
 * sends it back to Main. Main is where an account lands when it has been put
 * nowhere, so it can be neither renamed nor deleted.
 */
// https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/FoldersScreen.kt#FoldersScreen
// not ported: FolderZone's AnimatedContent labels (MTGA's own polish; Frontr's FolderZone stays, only its shape follows)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("UNUSED_PARAMETER")
fun FoldersScreen(
    // Kept for the caller: the system back gesture does the going back now, the arrow is gone.
    onBack: () -> Unit,
    viewModel: AccountsViewModel = koinViewModel(),
    store: SettingsStore = koinInject()
) {
    val rows by viewModel.rows.collectAsState()
    val folders by viewModel.folders.collectAsState()
    var open by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    val haptics = rememberHaptics()

    if (creating) {
        NameDialog(
            title = "New folder",
            initial = "",
            confirm = "Create",
            onConfirm = { name ->
                creating = false
                // Written now, empty, so Home can offer it before anything is
                // filed in it, and opened so filing can start right away.
                open = viewModel.createFolder(name)
            },
            onDismiss = { creating = false }
        )
    }

    renaming?.let { from ->
        NameDialog(
            title = "Rename $from",
            initial = from,
            confirm = "Rename",
            onConfirm = { name ->
                // The store answers with the name the folder really has now,
                // which after a merge is the other folder's spelling. LinkedOut
                // kept the typed name open and showed a folder that no longer
                // existed.
                val renamed = viewModel.renameFolder(from, name)
                if (open == from && renamed != null) open = renamed
                renaming = null
            },
            onDismiss = { renaming = null }
        )
    }

    deleting?.let { name ->
        val count = rows.count { it.folder == name }
        ZoneAlertDialog(
            onDismissRequest = { deleting = null },
            // Drops touches while another app's window covers the dialog, as ZoneDialog's WebViewBlockActivity port.
            refuseObscuredTaps = true,
            title = { Text("Delete $name?") },
            text = {
                Text(
                    if (count == 0) {
                        "Nothing is filed here."
                    } else {
                        "Its ${if (count == 1) "subreddit goes" else "$count subreddits go"} back " +
                            "to ${FollowedAccount.MAIN}. Nothing is unfollowed."
                    }
                )
            },
            confirmButton = {
                BoldButton(filled = true, onClick = {
                    haptics.done()
                    viewModel.deleteFolder(name)
                    if (open == name) open = null
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { QuietButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }

    // The page without bar: https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/FoldersScreen.kt#FoldersScreen
    // The system gesture goes back, no bar and no arrow. The page's ground is painted under the whole app, see MainActivity.
    val settings by store.settings.collectAsState()
    FoldersContent(
        rows = rows,
        folders = folders,
        open = open,
        snapFraction = settings.foldersButtonSnap,
        onSnapFraction = { fraction -> store.update { it.copy(foldersButtonSnap = fraction) } },
        onToggle = { name -> open = if (open == name) null else name },
        onRename = { renaming = it },
        onDelete = { deleting = it },
        onFile = { row, name ->
            // Filing is moving, so it answers like something taken.
            haptics.firm()
            viewModel.setFolder(row.handle, if (row.folder == name) FollowedAccount.MAIN else name)
        },
        onCreate = { creating = true }
    )
}

/**
 * The page of [FoldersScreen] without its view model, dialogs or store: the same list and the same button, drawn from
 * what it is given, so the screenshot test draws the real page. State hoisting, as FoldersScreen's own code above, moved
 * unchanged from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FoldersScreen
 */
@Composable
internal fun FoldersContent(
    rows: List<AccountRow>,
    folders: List<String>,
    open: String?,
    snapFraction: Float?,
    onSnapFraction: (Float) -> Unit,
    onToggle: (String) -> Unit,
    onRename: (String) -> Unit,
    onDelete: (String) -> Unit,
    onFile: (AccountRow, String) -> Unit,
    onCreate: () -> Unit
) {
    val density = LocalDensity.current
    val statusTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navigationBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    // The folder held and its row's bounds (the window's): null when none. The lift (0 at rest, 1 lifted) and the
    // fade of the veil, the blur and the actions, as HoldMenu keeps them.
    var held by remember { mutableStateOf<String?>(null) }
    var heldBounds by remember { mutableStateOf(Rect.Zero) }
    var closing by remember { mutableStateOf(false) }
    var buttonHeight by remember { mutableStateOf(with(density) { TopActionSize.roundToPx() }) }
    val rise = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    // [after] runs once the menu is gone: the action starts on a row that is back in place.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/HoldMenu.kt#HoldMenu
    // not ported: HoldMenu (the composable itself: its Dialog window and reactions bar, the menu is drawn in the page)
    // not ported: xFor (HoldPlacement's x below does it)
    // not ported: BlurBehind (the page's own blur stands in)
    fun close(after: () -> Unit = {}) {
        if (closing || held == null) return
        closing = true
        scope.launch {
            val fading = launch { fade.animateTo(0f, tween(250, easing = CubicBezierEasing(0.3f, 0f, 1f, 1f))) }
            rise.animateTo(0f, spring(dampingRatio = 1f, stiffness = 500f))
            fading.join()
            held = null
            closing = false
            after()
        }
    }
    LaunchedEffect(held) {
        if (held != null) {
            haptics.firm()
            fade.snapTo(1f)
            rise.snapTo(0f)
            rise.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f))
        }
    }
    BackHandler(enabled = held != null) { close() }
    // Where this page starts in the window: the row bounds are the window's, so the overlay is drawn in the page's own.
    var origin by remember { mutableStateOf(Offset.Zero) }
    var page by remember { mutableStateOf(IntSize.Zero) }
    // Kyant0's DialogContent: day or night from the app's own glass, not isSystemInDarkTheme.
    // https://raw.githubusercontent.com/Kyant0/AndroidLiquidGlass/kmp/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/destinations/DialogContent.kt#DialogContent
    // not ported: DialogContent (its glass panel and slider, only its dim)
    val isLightTheme = LocalGlass.current?.dark != true
    val dim = if (isLightTheme) Color(0xFF29293A).copy(0.23f) else Color(0xFF121212).copy(0.56f)
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            .onSizeChanged { page = it }
    ) {
    // The whole page, the held row's place included, blurred 24 dp while a row is held (HoldMenu's BlurBehind radius).
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui/src/commonMain/kotlin/androidx/compose/ui/draw/Blur.kt#blur
    // not ported: blur (the library's own Modifier.blur is called, its Blur.kt internals stay in androidx)
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (held != null) {
                    Modifier.blur(24.dp * minOf(rise.value.coerceIn(0f, 1f), fade.value), BlurredEdgeTreatment.Unbounded)
                } else Modifier
            )
    ) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Room under the last folder for the button: its 48 dp and the 16 dp around it.
            contentPadding = PaddingValues(
                start = 16.dp + LocalReadableInset.current,
                end = 16.dp + LocalReadableInset.current,
                top = 0.dp,
                // The button's measured height (200 % text makes it taller), its 16 dp margin and a 16 dp gap.
                bottom = navigationBottom + 16.dp + with(density) { buttonHeight.toDp() } + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // The title on the page, no zone, first in the list: it scrolls away with it.
            item(key = "title") {
                Box(
                    Modifier.fillMaxWidth().padding(top = statusTop + 16.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) { BarTitle("Folders") }
                }
            }
            items(folders, key = { it }) { name ->
                FolderZone(
                    name = name,
                    rows = rows,
                    open = open == name,
                    hidden = held == name,
                    onToggle = { onToggle(name) },
                    onRename = { onRename(name) },
                    onDelete = { onDelete(name) },
                    onFile = { row -> onFile(row, name) },
                    onHold = { at -> if (held == null) { heldBounds = at; held = name } }
                )
            }
        }
        MovableAction(
            extended = true,
            onHeight = { buttonHeight = it },
            icon = FrontrIcons.Add,
            label = "New folder",
            snapFraction = snapFraction,
            onSnapFraction = onSnapFraction,
            onClick = onCreate,
            // Point 57: never moved, it starts at the bottom centre (the bottom edge's middle), within both thumbs' reach.
            // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FoldersScreen
            startFraction = 2.5f
        )
    }
    val name = held
    if (name != null) {
        // The dim over the blur; a tap on it closes.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = minOf(rise.value.coerceIn(0f, 1f), fade.value) }
                .background(dim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
        )
        HoldActions(
            name = name,
            rows = rows,
            open = open == name,
            bounds = heldBounds.translate(-origin),
            window = page,
            rise = rise,
            fade = fade,
            onRename = { close { onRename(name) } },
            onDelete = { close { onDelete(name) } }
        )
    }
    }
}

// HoldMenu's item above the veil (scale 1.05 around the centre, 4 dp up, with the rise) and its pane under it, 10 dp past
// the lift's bottom, above it when the room under it (window less safeDrawing's bottom less 12 dp) is shorter. The actions
// are GlassMenu's groups, Rename then Delete in the error colour. The close is FoldersContent's close(after), above.
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/HoldMenu.kt#HoldMenu
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/GlassMenu.kt#GlassMenu
// not ported: HoldMenu (the composable: its Dialog window, reactions bar and stacked layout, the menu is drawn in the page)
// not ported: xFor (holdX below does it)
// not ported: close (FoldersContent's close(after) runs it, it needs the page's state)
// not ported: GlassMenu (its Popup, position provider and other items: the groups are drawn in the page)
@Composable
private fun HoldActions(
    name: String,
    rows: List<AccountRow>,
    open: Boolean,
    bounds: Rect,
    window: IntSize,
    rise: Animatable<Float, AnimationVector1D>,
    fade: Animatable<Float, AnimationVector1D>,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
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
            .clearAndSetSemantics { }
            .graphicsLayer {
                val lift = rise.value
                scaleX = 1f + 0.05f * lift
                scaleY = 1f + 0.05f * lift
                translationY = -4.dp.toPx() * lift
            }
    ) {
        FolderBody(name, rows, open, true, {}, {}, {}, {}, {})
    }
    Layout(
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(GroupSpacing)) {
                DropdownMenuGroup(index = 0, count = 2) {
                    DropdownMenuItem(
                        text = "Rename",
                        onClick = onRename,
                        leadingIcon = { Icon(FrontrIcons.Edit, contentDescription = null, modifier = Modifier.size(24.dp)) }
                    )
                }
                DropdownMenuGroup(index = 1, count = 2) {
                    DropdownMenuItem(
                        text = "Delete",
                        onClick = onDelete,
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
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = minOf(rise.value.coerceIn(0f, 1f), fade.value) }
    ) { measurables, constraints ->
        // GlassMenu's MenuWidth (280 dp), never wider than the window less 2 x 16 dp.
        val width = minOf(280.dp.roundToPx(), (constraints.maxWidth - 2 * 16.dp.roundToPx()).coerceAtLeast(0))
        val pane = measurables.first().measure(Constraints(minWidth = width, maxWidth = width, maxHeight = constraints.maxHeight))
        val msgTop = bounds.top.roundToInt()
        val below = bounds.bottom.roundToInt() + liftBottom + gap
        val fitsBelow = pane.height <= bottomLimit - below
        val y = if (fitsBelow) below else (msgTop - liftTop - gap - pane.height).coerceAtLeast(top)
        val x = holdX(bounds.left.roundToInt(), bounds.right.roundToInt(), pane.width, window.width, 0, edge)
        layout(constraints.maxWidth, constraints.maxHeight) { pane.place(IntOffset(x, y)) }
    }
}

// HoldPlacement.x, private in HoldMenu.kt: the pane centred on the item, kept in the column.
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/HoldMenu.kt#HoldPlacement
private fun holdX(bubbleLeft: Int, bubbleRight: Int, width: Int, windowWidth: Int, columnInset: Int, edge: Int): Int {
    val centred = bubbleLeft + ((bubbleRight - bubbleLeft - width).toFloat() / 2f).roundToInt()
    val low = columnInset + edge
    val high = windowWidth - columnInset - edge - width
    return if (high < low) low else centred.coerceIn(low, high)
}

// The folder as one row, Infinity's item_multi_reddit idea (AGPL, idea only), as the draft FoldersRowDraftScreenshotTest
// drew it: https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FoldersScreen
// The long press menu is HoldMenu as PostActionsOverlay opens it: a flag, the row's bounds, the row drawn again as `held`.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderZone(
    name: String,
    rows: List<AccountRow>,
    open: Boolean,
    hidden: Boolean,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onFile: (AccountRow) -> Unit,
    onHold: (Rect) -> Unit
) {
    val editable = name != FollowedAccount.MAIN
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Box(
        Modifier
            .onGloballyPositioned { bounds = it.boundsInWindow() }
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
    ) {
        FolderBody(name, rows, open, editable, onToggle, { if (editable) onHold(bounds) }, onRename, onDelete, onFile)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderBody(
    name: String,
    rows: List<AccountRow>,
    open: Boolean,
    editable: Boolean,
    onToggle: () -> Unit,
    onHold: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onFile: (AccountRow) -> Unit
) {
    val count = rows.count { it.folder == name }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    ZoneSurface(
        shape = ShapeDefaults.ExtraLarge,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            // A transparent tap target inside the zone: a tap opens or closes it, a long press holds it.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "$name, ${if (open) "open" else "closed"}" }
                    .combinedClickable(role = Role.Button, onClick = onToggle, onLongClick = onHold)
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
                Icon(
                    FrontrIcons.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 12.dp).size(24.dp).graphicsLayer { rotationZ = turn }
                )
            }

            AnimatedVisibility(visible = open) {
                Column(Modifier.padding(bottom = 8.dp)) {
                    if (rows.isEmpty()) {
                        Text(
                            "Follow a subreddit first, then file it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        )
                    }
                    rows.forEach { row ->
                        val here = row.folder == name
                        // A row inside the folder's zone: androidx Surface(onClick), transparent, in
                        // TextButton's shape and height, never a second glass zone.
                        Surface(
                            onClick = { onFile(row) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            // Large (16 dp), not TextButton's pill: a row of several lines is taller than wide at its
                            // ends, and a pill's half height radius clipped the avatar at its top left corner.
                            shape = ShapeDefaults.Large,
                            color = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = ButtonDefaults.MinHeight)
                                    .padding(ButtonDefaults.TextButtonContentPadding),
                                horizontalArrangement = Arrangement.Center,
                                // Top: the avatar stays at the first line when the text wraps; its box keeps 28 dp
                                // whatever the text column asks (a Row shrinks an unweighted child it cannot fit).
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(Modifier.size(28.dp).align(Alignment.Top)) {
                                    Avatar(url = row.avatarUrl, name = row.name ?: row.handle, size = 28.dp)
                                }
                                // The sub's name, and under it the folder it is filed in when that is another one.
                                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text(row.name ?: "r/${row.handle}", style = MaterialTheme.typography.bodyMedium)
                                    if (!here) {
                                        Text(
                                            row.folder,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (here) {
                                    Icon(FrontrIcons.Check, contentDescription = "Filed here", modifier = Modifier.padding(start = 8.dp).size(18.dp))
                                }
                            }
                        }
                    }
                    if (editable) {
                        // Centred at the zone's bottom; the two buttons wrap under each other when they do not fit.
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            BoldButton(onClick = onRename) { Text("Rename") }
                            BoldButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }
}

// https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/FoldersScreen.kt#NameDialog
@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDialogNameState(initial, selectAll = initial.isNotEmpty())
    val name = state.text.toString()
    ZoneAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            DialogNameField(state, "Folder name", onDone = { if (name.isNotBlank()) onConfirm(name) })
        },
        confirmButton = {
            BoldButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank(), filled = true) { Text(confirm) }
        },
        dismissButton = { QuietButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
