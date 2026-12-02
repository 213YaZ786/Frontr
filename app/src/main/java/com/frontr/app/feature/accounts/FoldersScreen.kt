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
import com.frontr.app.ui.component.BoldIconButton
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
    val density = LocalDensity.current
    val statusTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navigationBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    Box(Modifier.fillMaxSize()) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Room under the last folder for the button: its 48 dp and the 16 dp around it.
            contentPadding = PaddingValues(
                start = 16.dp + LocalReadableInset.current,
                end = 16.dp + LocalReadableInset.current,
                top = 0.dp,
                bottom = navigationBottom + 16.dp + TopActionSize + 16.dp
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
                    onToggle = { open = if (open == name) null else name },
                    onRename = { renaming = name },
                    onDelete = { deleting = name },
                    onFile = { row ->
                        // Filing is moving, so it answers like something taken.
                        haptics.firm()
                        viewModel.setFolder(row.handle, if (row.folder == name) FollowedAccount.MAIN else name)
                    }
                )
            }
        }
        MovableAction(
            icon = FrontrIcons.Add,
            label = "New folder",
            snapFraction = settings.foldersButtonSnap,
            onSnapFraction = { fraction -> store.update { it.copy(foldersButtonSnap = fraction) } },
            onClick = { creating = true },
            // Point 57: never moved, it starts at the bottom centre (the bottom edge's middle), within both thumbs' reach.
            // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/accounts/FoldersScreen.kt#FoldersScreen
            startFraction = 2.5f
        )
    }
}

@Composable
private fun FolderZone(
    name: String,
    rows: List<AccountRow>,
    open: Boolean,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onFile: (AccountRow) -> Unit
) {
    val count = rows.count { it.folder == name }
    ZoneSurface(
        shape = ShapeDefaults.ExtraLarge,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                if (name != FollowedAccount.MAIN) {
                    BoldButton(onClick = onRename) { Text("Rename") }
                    BoldIconButton(onClick = onDelete) {
                        Icon(FrontrIcons.Delete, contentDescription = "Delete $name", modifier = Modifier.size(20.dp))
                    }
                }
                BoldButton(onClick = onToggle) { Text(if (open) "Close" else "Open") }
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
