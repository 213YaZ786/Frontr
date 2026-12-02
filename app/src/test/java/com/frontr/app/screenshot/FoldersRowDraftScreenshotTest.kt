package com.frontr.app.screenshot

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.feature.accounts.AccountRow
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.BarTitle
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.HoldAction
import com.frontr.app.ui.component.HoldMenu
import com.frontr.app.ui.component.MovableAction
import com.frontr.app.ui.component.TopActionSize
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.icon.FrontrIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT (requests.md point 61), nothing of app/src/main changes: the folder list drawn as Infinity's item_multi_reddit
 * row (idea only, AGPL: the name with its count under it, a chevron at the end, the whole row one tap target). The name
 * (titleMedium) wraps and is never cut, its count under it, a chevron (ExpandMore, turned when open) at the end; a tap
 * on the row opens or closes it; open, the folder's subs to file as today, then centred at the zone's bottom Rename and
 * Delete (Delete in the error colour), Main without them; a long press on the row opens HoldMenu with Rename and Delete.
 * Pictures folders_row_draft_closed (three folders, the third with a long name), _open (Tech open), _empty, _menu
 * (HoldMenu over the first row, phone and tablet), each with its _edge_ pictures except the menu.
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FoldersScreen
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FolderZone
 * Infinity's item_multi_reddit.xml, idea only:
 * https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/res/layout/item_multi_reddit.xml
 * not ported: the view model, the store, the dialogs, the real rename and delete; HoldMenu has no pencil icon in
 * FrontrIcons, Tune stands for Rename in the menu
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FoldersRowDraftScreenshotTest : ScreenshotBase() {

    // MovableAction places itself after the first frame, HoldMenu lifts its copy: frames are given before the picture.
    private fun settle() {
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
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

    @Test
    fun closed() = capture("folders_row_draft_closed", interact = ::settle) { Page(folders, rows, null) }

    @Test
    fun open() = capture("folders_row_draft_open", interact = ::settle) { Page(folders, rows, "Tech") }

    @Test
    fun empty() = capture("folders_row_draft_empty", interact = ::settle) { Page(listOf("Main"), emptyList(), null) }

    @Test
    fun menu() = capture("folders_row_draft_menu", interact = ::settle, window = true) { Page(folders, rows, null, menuFor = "Tech") }

    @Test
    fun closedEdge() = captureEdge("folders_row_draft_closed", interact = ::settle) { Page(folders, rows, null) }

    @Test
    fun openEdge() = captureEdge("folders_row_draft_open", interact = ::settle) { Page(folders, rows, "Tech") }

    @Test
    fun emptyEdge() = captureEdge("folders_row_draft_empty", interact = ::settle) { Page(listOf("Main"), emptyList(), null) }

    // FoldersContent's page (title first in the list, the add button at the bottom centre), the rows being Row below.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FoldersScreen
    @Composable
    private fun Page(names: List<String>, shown: List<AccountRow>, initiallyOpen: String?, menuFor: String? = null) {
        val density = LocalDensity.current
        val statusTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
        val navigationBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
        var open by remember { mutableStateOf(initiallyOpen) }
        Box(Modifier.fillMaxSize()) {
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
                    FolderRow(name, shown, open == name, menuFor == name) { open = if (open == name) null else name }
                }
            }
            MovableAction(
                icon = FrontrIcons.Add,
                label = "New folder",
                snapFraction = null,
                onSnapFraction = {},
                onClick = {},
                startFraction = 2.5f
            )
        }
    }

    // The row of FolderZone as one tap target: name and count, chevron at the end; open, the subs, then the two buttons.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FolderZone
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun FolderRow(name: String, rows: List<AccountRow>, open: Boolean, menuShown: Boolean, onToggle: () -> Unit) {
        var bounds by remember { mutableStateOf(Rect.Zero) }
        var menuOpen by remember { mutableStateOf(false) }
        // The menu is opened here as a long press would, once the row's place is known.
        LaunchedEffect(menuShown, bounds) { if (menuShown && bounds != Rect.Zero) menuOpen = true }
        val widthDp = with(LocalDensity.current) { bounds.width.toDp() }
        val actions = if (name == FollowedAccount.MAIN) emptyList() else listOf(
            HoldAction(FrontrIcons.Tune, "Rename") { },
            HoldAction(FrontrIcons.Delete, "Delete", danger = true) { }
        )
        if (menuOpen && actions.isNotEmpty()) {
            HoldMenu(bounds = bounds, actions = actions, onDismiss = { menuOpen = false }) {
                Box(Modifier.width(widthDp)) { Zone(name, rows, open, actions.isNotEmpty(), {}, {}) }
            }
        }
        Box(
            Modifier
                .onGloballyPositioned { bounds = it.boundsInWindow() }
                .graphicsLayer { alpha = if (menuOpen) 0f else 1f }
        ) {
            Zone(name, rows, open, actions.isNotEmpty(), onToggle, { menuOpen = actions.isNotEmpty() })
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun Zone(name: String, rows: List<AccountRow>, open: Boolean, editable: Boolean, onToggle: () -> Unit, onHold: () -> Unit) {
        val count = rows.count { it.folder == name }
        val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
        ZoneSurface(shape = ShapeDefaults.ExtraLarge, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                // A transparent tap target inside the zone: tap opens or closes, a long press holds.
                Row(
                    Modifier
                        .fillMaxWidth()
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
                        contentDescription = if (open) "Close" else "Open",
                        modifier = Modifier.padding(start = 12.dp).size(24.dp).graphicsLayer { rotationZ = turn }
                    )
                }
                AnimatedVisibility(visible = open) {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        rows.forEach { row ->
                            val here = row.folder == name
                            Surface(
                                onClick = { },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                shape = ButtonDefaults.textShape,
                                color = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = ButtonDefaults.MinHeight)
                                        .padding(ButtonDefaults.TextButtonContentPadding),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Avatar(url = row.avatarUrl, name = row.name ?: row.handle, size = 28.dp)
                                    Text(
                                        row.name ?: "r/${row.handle}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(start = 10.dp)
                                    )
                                    if (here) {
                                        Icon(FrontrIcons.Check, contentDescription = "Filed here", modifier = Modifier.size(18.dp))
                                    } else {
                                        Text(
                                            row.folder,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (editable) {
                            // Centred at the bottom of the zone; two buttons wrap under each other when they do not fit.
                            androidx.compose.foundation.layout.FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BoldButton(onClick = {}) { Text("Rename") }
                                BoldButton(onClick = {}) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }
}
