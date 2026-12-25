package com.frontr.app.feature.accounts

import com.frontr.app.ui.component.GlassSearchField
import com.frontr.app.ui.component.ItemLeadingAvatarSize
import com.frontr.app.ui.component.ListCapsule
import com.frontr.app.core.link.LinkCleaner
import com.frontr.app.ui.component.CleanLinkEffect
import com.frontr.app.ui.component.rememberHaptics
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import com.frontr.app.R
import com.frontr.app.core.link.PastedText
import android.widget.Toast
import android.content.ClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.frontr.app.ui.component.AppBarWithSearch
import com.frontr.app.ui.component.BoldIconButton
import com.frontr.app.ui.component.CapsuleMenuOffset
import com.frontr.app.ui.component.DropdownMenuGroup
import com.frontr.app.ui.component.DropdownMenuItem
import com.frontr.app.ui.component.FolderSwitch
import com.frontr.app.ui.component.GlassMenu
import com.frontr.app.ui.component.SearchCapsuleField
import com.frontr.app.ui.component.SelectableDropdownMenuItem
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.PageGutter
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.FolderDialog
import androidx.compose.runtime.remember
import com.frontr.app.core.model.FeedSort
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.AssistChip
import com.frontr.app.ui.component.LocalDockPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.frontr.app.ui.component.WholeText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.frontr.app.feature.feed.ConfirmUnfollow
import com.frontr.app.ui.component.HoldAction
import com.frontr.app.ui.component.HoldMenu
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.relativeTime
import com.frontr.app.ui.icon.FrontrIcons
import org.koin.androidx.compose.koinViewModel

/**
 * Subreddits and search merged. One pill search bar on top: it filters the
 * subreddits you follow, and when the text is a sub name or a link, a card
 * offers to open that sub or follow it. Reddit has no search for logged out
 * readers that Frontr could use, so a sub is typed or pasted.
 * Typing never follows anyone.
 * Unfollowing is on the profile and in a row's long press menu, and asks first.
 */
@Composable
fun AccountsScreen(
    onOpenFeed: (String) -> Unit,
    onOpenFolders: () -> Unit,
    /** Raised by a tap on this tab while it is shown: the list goes back to its top (FrontrApp's go). */
    scrollToTop: Int = 0,
    viewModel: AccountsViewModel = koinViewModel()
) {
    val listState = rememberLazyListState()
    // Jerboa's lazyListState.animateScrollToItem(0) on its tab tapped again (FrontrApp's go cites it).
    LaunchedEffect(scrollToTop) { if (scrollToTop > 0) listState.animateScrollToItem(0) }
    val rows by viewModel.rows.collectAsState()
    val folders by viewModel.folders.collectAsState()
    var filing by remember { mutableStateOf<AccountRow?>(null) }
    var sorting by remember { mutableStateOf<AccountRow?>(null) }
    var placing by remember { mutableStateOf<AccountRow?>(null) }

    sorting?.let { row ->
        SortDialog(
            handle = row.handle,
            selected = row.sort,
            onSelect = { if (it != row.sort) viewModel.setSort(row.handle, it) },
            onDismiss = { sorting = null }
        )
    }
    placing?.let { row ->
        CountryDialog(
            selected = row.country,
            onSelect = { if (it != row.country) viewModel.setCountry(row.handle, it) },
            onDismiss = { placing = null }
        )
    }

    filing?.let { row ->
        FolderDialog(
            title = "File r/${row.handle}",
            folders = folders,
            selected = row.folder,
            everything = null,
            onSelect = { name ->
                viewModel.setFolder(row.handle, name.orEmpty())
                filing = null
            },
            onDismiss = { filing = null }
        )
    }
    var query by rememberSaveable { mutableStateOf("") }
    // The folder chosen in the banner's menu, null for All. A folder deleted since is All again.
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/AccountsScreen.kt#AccountsScreen
    var chosenFolder by rememberSaveable { mutableStateOf<String?>(null) }
    val folder = chosenFolder?.takeIf { it in folders }
    var foldersOpen by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    val haptics = rememberHaptics()

    // The community page's own question, named with the community: a list has several.
    var confirmUnfollow by remember { mutableStateOf<AccountRow?>(null) }
    confirmUnfollow?.let { row ->
        ConfirmUnfollow(
            title = "Unfollow ${row.name ?: "r/${row.handle}"}?",
            onDismissRequest = { confirmUnfollow = null },
            onUnfollow = {
                confirmUnfollow = null
                viewModel.unfollow(row.handle)
            }
        )
    }

    // Coming back from a profile may have brought new posts or an avatar.
    LaunchedEffect(Unit) { viewModel.refresh() }

    val candidate = AccountsViewModel.asHandle(query)
    // A pasted link filters by the handle it names, so a link to an account
    // already followed finds that account instead of matching nothing.
    val trimmed = if ('/' in query) candidate.orEmpty() else query.trim().removePrefix("@")
    val alreadyFollowed = candidate != null &&
        rows.any { it.handle.equals(candidate, ignoreCase = true) }
    // A sub read before whose page data marked it sensitive is not offered (FeedCache keeps the mark), unless Settings'
    // Sensitive communities is on (point 88): asked again when it is switched.
    val showSensitive by viewModel.showSensitive.collectAsState()
    val candidateSensitive by produceState(false, candidate, showSensitive) { value = candidate != null && viewModel.markedSensitive(candidate) }
    val inFolder = if (folder == null) rows else rows.filter { it.folder == folder }
    val visible = if (trimmed.isEmpty()) {
        inFolder
    } else {
        inFolder.filter {
            it.handle.contains(trimmed, ignoreCase = true) ||
                it.name?.contains(trimmed, ignoreCase = true) == true
        }
    }

    fun open(handle: String) {
        focus.clearFocus()
        onOpenFeed(handle)
    }

    // A detour link in the field, from a search engine or another site,
    // becomes the address it stands for; a pasted one then opens like any
    // other paste.
    var openWhenClean by remember { mutableStateOf(false) }
    CleanLinkEffect(
        text = query,
        onClean = { clean ->
            query = clean
            if (openWhenClean) {
                openWhenClean = false
                AccountsViewModel.asHandle(clean)?.let { open(it) }
            }
        },
        onUnreadable = {
            openWhenClean = false
            haptics.reject()
            Toast.makeText(context, "Google hides where this link leads", Toast.LENGTH_SHORT).show()
        }
    )

    /**
     * One tap: read the clipboard, put what it holds in the field, and open
     * the profile it names. A shared sentence goes through PastedText first,
     * so the link inside it is what lands in the field.
     */
    fun paste() {
        val clip = context.getSystemService(ClipboardManager::class.java)
            ?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
            .orEmpty()
        val text = PastedText.query(clip) { "reddit.com/" in it || "redd.it/" in it }
        if (text.isEmpty()) {
            haptics.reject()
            Toast.makeText(context, "Nothing to paste", Toast.LENGTH_SHORT).show()
            return
        }
        query = text
        if (LinkCleaner.needsResolving(text)) {
            // Opened once Google has said where it leads, see CleanLinkEffect.
            openWhenClean = true
            focus.clearFocus()
            return
        }
        AccountsViewModel.asHandle(text)?.let { open(it) } ?: focus.clearFocus()
    }

    // The field's keyboard action and its two buttons, shared by the capsule's field and the lone field.
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/AccountsScreen.kt#AccountsScreen
    // not ported: AccountsScreen (the screen is this file; only the field's pieces are gathered here)
    // not ported: paste, open (above, unchanged: the buttons call them)
    val searchActions = KeyboardActions(onSearch = {
        when {
            candidate != null && !alreadyFollowed -> open(candidate)
            visible.size == 1 -> open(visible.first().handle)
            else -> focus.clearFocus()
        }
    })
    val fieldActions: @Composable () -> Unit = {
        if (query.isNotEmpty()) {
            BoldIconButton(onClick = { query = "" }) {
                Icon(FrontrIcons.Close, contentDescription = "Clear")
            }
        }
        // Always there, and the clipboard is read only on a tap:
        // reading it to decide whether to show the button would be
        // a read too, and Android raises its notice on every one.
        BoldIconButton(onClick = { paste() }) {
            Icon(FrontrIcons.Paste, contentDescription = "Paste a link")
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // The banner and the search field are rows of the list, so the
            // whole screen scrolls, under the status bar too.
            contentPadding = PaddingValues(
                start = PageGutter + LocalReadableInset.current,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                end = PageGutter + LocalReadableInset.current,
                bottom = 16.dp + LocalDockPadding.current
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Nobody followed: no banner row, the field is the first row under the status bar.
            if (rows.isNotEmpty()) item(key = "banner") {
                // The folder choice in the banner's middle as Home's feed pill: one pill, a menu under it with the folders,
                // then Manage folders last (Gmail's Manage labels), the shown folder checked.
                // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/AccountsScreen.kt#AccountsScreen
                // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/SearchBar.kt#AppBarWithSearch
                // not ported: AccountsScreen (the screen is this file; only its banner with the folder pill and menu is rebuilt here)
                // not ported: paste (Frontr's own paste() above reads the clipboard for Reddit links and stays)
                // not ported: AppBarWithSearch (the app's AppBarWithSearch in ui/component/FeedBanner.kt is its port, used as it is)
                // not ported: DropdownMenuGroup (the app's ui/component/GlassMenu.kt is its port, used as it is)
                // Frontr adds contentOffset = CapsuleMenuOffset: the menu opens under the capsule, not over it (point 18).
                Box(Modifier.fullBleed(PageGutter).padding(horizontal = PageGutter, vertical = 8.dp)) {
                    AppBarWithSearch(
                        inputField = {
                            SearchCapsuleField(
                                searchIcon = FrontrIcons.Search,
                                value = query,
                                onValueChange = { query = it },
                                // The folder shown is what is counted; an empty one never says "Search 0 subreddits".
                                hints = if (inFolder.isEmpty()) listOf("Subreddit name or link", "Subreddit name") else listOf(
                                    pluralStringResource(R.plurals.search_subreddits_or_link, inFolder.size, inFolder.size),
                                    pluralStringResource(R.plurals.search_subreddits, inFolder.size, inFolder.size)
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = searchActions
                            )
                        },
                        actions = { fieldActions() },
                        navigationIcon = {
                            // The wrapper is the screen's heading for TalkBack, the switch inside stays its own button.
                            Box(Modifier.semantics { heading(); contentDescription = "Subreddits" }) {
                                Box {
                                    FolderSwitch(
                                        icon = FrontrIcons.Folder,
                                        trailingIcon = FrontrIcons.ExpandMore,
                                        label = folder ?: "All",
                                        expanded = foldersOpen,
                                        onClick = { foldersOpen = true }
                                    )
                                    GlassMenu(
                                        expanded = foldersOpen,
                                        onDismissRequest = { foldersOpen = false },
                                        contentOffset = CapsuleMenuOffset
                                    ) {
                                        DropdownMenuGroup(index = 0, count = 2) {
                                            SelectableDropdownMenuItem(
                                                selected = folder == null,
                                                onClick = { chosenFolder = null; foldersOpen = false },
                                                text = "All",
                                                count = rows.size
                                            )
                                            folders.forEach { name ->
                                                SelectableDropdownMenuItem(
                                                    selected = folder == name,
                                                    onClick = { chosenFolder = name; foldersOpen = false },
                                                    text = name,
                                                    count = rows.count { it.folder == name }
                                                )
                                            }
                                        }
                                        DropdownMenuGroup(index = 1, count = 2) {
                                            DropdownMenuItem(
                                                text = "Manage folders",
                                                onClick = { foldersOpen = false; onOpenFolders() },
                                                leadingIcon = {
                                                    Icon(FrontrIcons.Tune, contentDescription = null, modifier = Modifier.size(24.dp))
                                                },
                                                trailingIcon = {
                                                    Icon(
                                                        FrontrIcons.ChevronRight,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
            // Nobody followed: the field alone, as point 17 decided; otherwise it is in the banner's capsule.
            if (rows.isEmpty()) item(key = "search") {
                GlassSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Subreddit name or link",
                    onCard = false,
                    leadingIcon = { Icon(FrontrIcons.Search, contentDescription = null) },
                    trailingIcon = { Row(verticalAlignment = Alignment.CenterVertically) { fieldActions() } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = searchActions,
                    // Nobody followed: the field is the first row, 8 dp under the status bar as Home's slots are.
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)
                )
            }
            if (candidate != null && !alreadyFollowed && candidateSensitive) {
                // Read before and marked sensitive by its page data: never offered to follow.
                item(key = "sensitive") {
                    Hint("This community is marked sensitive")
                }
            } else if (candidate != null && !alreadyFollowed) {
                item(key = "candidate") {
                    // Chosen before following, so the first fetch is already
                    // in the right order; changed later on the sub's pill.
                    var sort by rememberSaveable(candidate) { mutableStateOf(FeedSort.BEST) }
                    var country by rememberSaveable(candidate) { mutableStateOf<String?>(null) }
                    var choosingSort by remember(candidate) { mutableStateOf(false) }
                    var choosingCountry by remember(candidate) { mutableStateOf(false) }
                    if (choosingSort) {
                        SortDialog(candidate, sort, onSelect = { sort = it }, onDismiss = { choosingSort = false })
                    }
                    if (choosingCountry) {
                        CountryDialog(country, onSelect = { country = it }, onDismiss = { choosingCountry = false })
                    }
                    CandidateCard(
                        handle = candidate,
                        onOpen = { open(candidate) },
                        onFollow = { haptics.done(); viewModel.follow(candidate, sort, country) },
                        choices = {
                            FeedChoiceChips(
                                handle = candidate,
                                sort = sort,
                                country = country,
                                onSort = { choosingSort = true },
                                onCountry = { choosingCountry = true }
                            )
                        }
                    )
                }
            } else if (trimmed.isNotEmpty() && candidate == null && visible.isEmpty()) {
                item(key = "invalid") {
                    Hint("Not a subreddit name")
                }
            }

            items(visible, key = { it.handle }) { row ->
                AccountCard(
                    row = row,
                    onClick = { open(row.handle) },
                    onSort = { sorting = row },
                    onCountry = { placing = row },
                    // Only once the reader has made a folder. With Main alone
                    // the chip would name the one place everything is.
                    onFile = if (folders.size > 1) ({ filing = row }) else null,
                    onUnfollow = { confirmUnfollow = row }
                )
            }

            // Each state says its own words (requests.md point 42): nobody followed, or a folder with no subreddit.
            if (rows.isEmpty() && trimmed.isEmpty()) {
                item(key = "empty") { EmptyState(Modifier.fillParentMaxHeight(0.7f)) }
            } else if (folder != null && inFolder.isEmpty() && trimmed.isEmpty()) {
                item(key = "folder-empty") {
                    EmptyZone(
                        title = "Nothing in $folder",
                        message = "File subreddits here",
                        actionLabel = "Open Folders",
                        onAction = onOpenFolders,
                        modifier = Modifier.fillParentMaxHeight(0.7f)
                    )
                }
            }
        }
    }
}

/**
 * One followed community on the kit's capsule. A tap opens it, a long press the suite's HoldMenu (Open, File once there
 * is a folder to file in, Unfollow), the capsule drawn twice, in the list and lifted, and the menu opened as the post
 * card does.
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/accounts/AccountsScreen.kt#AccountCard
 * Frontr has its chips under the name where LinkedOut has the headline, and no unread count.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountCard(
    row: AccountRow,
    onClick: () -> Unit,
    onSort: () -> Unit,
    onCountry: () -> Unit,
    onFile: (() -> Unit)?,
    onUnfollow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    var menuOpen by remember { mutableStateOf(false) }
    // The zone's place in its window, which HoldMenu lifts the copy from.
    var bounds by remember { mutableStateOf(Rect.Zero) }
    // The lifted copy takes no tap: its clicks are null, its chips do nothing.
    val zone: @Composable (Modifier, (() -> Unit)?, (() -> Unit)?) -> Unit = { outer, onTap, onLongClick ->
        val held = onTap == null
        ListCapsule(
            onClick = onTap,
            onLongClick = onLongClick,
            modifier = outer.fillMaxWidth(),
            face = { Avatar(url = row.avatarUrl, name = row.name ?: row.handle, size = ItemLeadingAvatarSize) }
        ) {
            // The name whole on the lines it needs, as the sister's, the time beside it or, with no room left, under it.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                WholeText(
                    row.name ?: "r/${row.handle}",
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    // Its page data marks it sensitive: none of its posts is shown, the row says why.
                    if (row.sensitive) "Marked sensitive" else row.lastPostMillis?.let(::relativeTime) ?: "Not read yet",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Controls, not labels: tapping the card opens the sub,
            // tapping a chip sets its order, country or folder.
            FeedChoiceChips(
                handle = row.handle,
                sort = row.sort,
                country = row.country,
                onSort = { if (!held) onSort() },
                onCountry = { if (!held) onCountry() },
                folder = row.folder,
                onFile = onFile?.let { file -> { if (!held) file() } }
            )
        }
    }
    Box(modifier) {
        zone(
            Modifier
                .onGloballyPositioned { bounds = it.boundsInWindow() }
                .graphicsLayer { alpha = if (menuOpen) 0f else 1f },
            { haptics.tick(); onClick() },
            { haptics.firm(); menuOpen = true }
        )
        if (menuOpen) {
            HoldMenu(
                bounds = bounds,
                actions = listOfNotNull(
                    HoldAction(FrontrIcons.Person, "Open", run = onClick),
                    onFile?.let { HoldAction(FrontrIcons.Folder, "File", run = it) },
                    HoldAction(FrontrIcons.Delete, "Unfollow", danger = true, run = onUnfollow)
                ),
                onDismiss = { menuOpen = false }
            ) { zone(Modifier, null, null) }
        }
    }
}

// The community typed and not followed yet, on the same capsule in the accent.
@Composable
internal fun CandidateCard(
    handle: String,
    onOpen: () -> Unit,
    onFollow: () -> Unit,
    choices: @Composable () -> Unit
) {
    ListCapsule(
        onClick = onOpen,
        accent = true,
        modifier = Modifier.fillMaxWidth(),
        face = { Avatar(url = null, name = handle, size = ItemLeadingAvatarSize) },
        end = { BoldButton(onClick = onFollow, filled = true) { Text("Follow") } }
    ) {
        // The accent zone gives the text its colour.
        WholeText("r/$handle", style = MaterialTheme.typography.titleMedium)
        choices()
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    )
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    EmptyZone(
        title = "No subreddits yet",
        message = "Type a name or paste a link",
        modifier = modifier
    )
}

/**
 * Undoes the list's side padding for a row that brings its own, the banner,
 * so it keeps the width it has on every other screen.
 */
private fun Modifier.fullBleed(side: Dp) = layout { measurable, constraints ->
    val extra = side.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra)
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}
