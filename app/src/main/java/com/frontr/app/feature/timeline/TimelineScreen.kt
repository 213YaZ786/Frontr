package com.frontr.app.feature.timeline

import com.frontr.app.data.marks.PostMarks
import com.frontr.app.core.common.present
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.ui.component.AppBarWithSearch
import com.frontr.app.ui.component.BannerAction
import com.frontr.app.ui.component.CapsuleMenuOffset
import com.frontr.app.ui.component.CheckableDropdownMenuItem
import com.frontr.app.ui.component.DropdownMenuGroup
import com.frontr.app.ui.component.FailureDialog
import com.frontr.app.ui.component.FolderSwitch
import com.frontr.app.ui.component.GlassMenu
import com.frontr.app.ui.component.PullRevealBox
import com.frontr.app.ui.component.PageGutter
import com.frontr.app.ui.component.ScrollUpButton
import com.frontr.app.ui.component.SearchCapsuleHint
import com.frontr.app.ui.component.SelectableDropdownMenuItem
import androidx.compose.ui.graphics.Color
import com.frontr.app.ui.glass.rememberGlassBackdrop
import com.frontr.app.ui.glass.glassSource
import com.frontr.app.ui.glass.LocalGlassBackdrop
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.component.rememberRefreshHaptics
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.frontr.app.ui.component.LoadingMark
import androidx.compose.material3.FloatingActionButtonDefaults
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.BoldIconButton
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.LocalDockPadding
import com.frontr.app.ui.component.LocalInlinePlaying
import com.frontr.app.ui.component.rememberInlineTarget
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.pluralStringResource
import com.frontr.app.R
import com.frontr.app.data.read.FeedPlaces
import com.frontr.app.ui.component.MarkSeenPassed
import com.frontr.app.ui.component.rememberKeptPlace
import com.frontr.app.ui.component.feedItemKey
import com.frontr.app.ui.component.unreadAbove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.frontr.app.core.link.RedditLink
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.frontr.app.data.read.ReadMarks
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.core.media.MediaDownloader
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.core.model.Post
import com.frontr.app.feature.media.MediaViewer
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.FoldedPost
import com.frontr.app.data.mute.MutedWordStore
import com.frontr.app.data.mute.mutedWordIn
import com.frontr.app.ui.icon.FrontrIcons
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * Home: everything you follow in one stream, newest first.
 *
 * Pull down to refresh. A post that arrived since the last visit wears a
 * dot until you have scrolled past it. When an
 * account fails to load, a warning in the title says why.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onOpenAccounts: () -> Unit,
    onOpenPost: (Post) -> Unit,
    onOpenFeed: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFolders: () -> Unit,
    /** Raised by a tap on Home's tab while Home is shown: the list goes back to its top (FrontrApp's go). */
    scrollToTop: Int = 0,
    viewModel: TimelineViewModel = koinViewModel()
) {
    val loaded by viewModel.state.collectAsState()
    // Liked and Archived are views picked from Home's folder menu, not
    // folders: their posts come from PostMarks, and archived posts leave the
    // other views.
    val postMarks: PostMarks = koinInject()
    val marked by postMarks.marks.collectAsState()
    var special by rememberSaveable { mutableStateOf<String?>(null) }
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    // A copy liked or archived while Settings' Sensitive communities was on (point 88) is hidden once it is off, not
    // deleted: it shows again if the setting comes back on, until a read leaves its post out (forgetLeftOut).
    val showSensitive = settings.showSensitive
    // Liked and Archived are local views: they never take Home's errors, loading or paging (requests.md point 42).
    val unfiltered = remember(loaded, marked, special, showSensitive) {
        when (special) {
            LIKED -> loaded.copy(
                posts = marked.liked.filter { isPostAllowed(it, showSensitive) }.sortedByDescending { it.publishedAtMillis },
                folder = LIKED, canLoadMore = false,
                errors = emptyMap(), loading = false, loadingMore = false, pagingFailed = false
            )
            ARCHIVED -> loaded.copy(
                posts = marked.archived.filter { isPostAllowed(it, showSensitive) }.sortedByDescending { it.publishedAtMillis },
                folder = ARCHIVED, canLoadMore = false,
                errors = emptyMap(), loading = false, loadingMore = false, pagingFailed = false
            )
            else -> if (marked.archived.isEmpty()) loaded else loaded.copy(posts = loaded.posts.filterNot { marked.isArchived(it.id) })
        }
    }
    val mutedWords by koinInject<MutedWordStore>().items.collectAsState()
    var revealed by remember { mutableStateOf(setOf<String>()) }
    // A post is read once it has gone past the top of the screen (MarkSeenPassed below).
    val marks: ReadMarks = koinInject()
    val readIds by marks.read.collectAsState()
    val marksReady by marks.readyState.collectAsState()
    // Hide read, per feed (NetNewsWire's readFiltered), never on Liked and Archived. The list leaves out the posts read in a
    // snapshot taken when the filter is turned on, the feed changes, a newer post arrives or the marks are ready: a post
    // marked while it is read stays, and an older page never renews it.
    val feed = loaded.folder ?: ""
    val hiding = special == null && readFiltered(settings.hideRead, feed)
    val newestId = unfiltered.posts.firstOrNull()?.id
    val readSnapshot = remember(hiding, feed, newestId, marksReady) { readIds }
    val state = remember(unfiltered, hiding, readSnapshot) {
        if (hiding) unfiltered.copy(posts = withoutRead(unfiltered.posts, readSnapshot)) else unfiltered
    }
    // The threshold is felt in the indicator itself; this answers the end of
    // a refresh the reader pulled: done, or a refusal when nothing came.
    val askedRefresh = rememberRefreshHaptics(
        refreshing = state.loading,
        failed = state.errors.isNotEmpty() && (unfiltered.posts.isEmpty() || state.errors.size >= state.followedCount)
    )
    val uriHandler = LocalUriHandler.current
    val downloader: MediaDownloader = koinInject()
    // The list opens where it was left: the kit's rememberKeptPlace (LazyListState.requestScrollToItem inside), one
    // place per feed (the shown folder, "" for All), the posts' ids and times built once per list of posts. Liked and
    // Archived keep none.
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyListState.kt#requestScrollToItem
    val postIds = remember(state.posts) { state.posts.map { it.id } }
    val postTimes = remember(state.posts) { state.posts.map { it.publishedAtMillis } }
    val listState = rememberKeptPlace(
        feed = state.folder.takeIf { special == null } ?: "",
        ids = postIds,
        times = postTimes,
        header = 1,
        places = koinInject<FeedPlaces>(),
        enabled = settings.keepPlace && special == null
    )
    // Jerboa's lazyListState.animateScrollToItem(0) on its Home tab tapped again (FrontrApp's go cites it).
    LaunchedEffect(scrollToTop) { if (scrollToTop > 0) listState.animateScrollToItem(0) }

    val scope = rememberCoroutineScope()
    var viewing by remember { mutableStateOf<Pair<Post, Int>?>(null) }

    viewing?.let { (post, index) ->
        MediaViewer(
            postId = post.id,
            media = post.media,
            startIndex = index,
            onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
            onDismiss = { viewing = null }
        )
    }


    var showFailures by remember { mutableStateOf(false) }
    // The failure message names the network and where the fault likely lies. Frontr has no silent downloads state to add
    // to it, so silentDownloads stays false.
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineScreen.kt#TimelineScreen
    // not ported: TimelineScreen's ChallengePill, solvableChallenge, verify and onOpenDiagnostics (X's challenge only)
    if (showFailures) {
        FailureDialog(
            failed = state.errors.values.toList(),
            followed = state.followedCount,
            silentDownloads = false,
            site = "Reddit",
            onRetry = {
                showFailures = false
                viewModel.refresh()
            },
            onDismiss = { showFailures = false },
            item = "subreddit",
            items = "subreddits"
        )
    }

    // The feed choice, in the capsule's start: the folder switch (folder icon, the feed's name and a chevron) opens a menu
    // under it: All and the folders, then Liked and Archived, the shown one checked (Material 3 Expressive's grouped menu
    // in glass, GlassMenu). Picking does what the folder dialog did.
    // The capsule is an item of the list that records listBackdrop: it is drawn with no backdrop (AppBarWithSearch), and
    // the menu lives in a window of its own.
    var feedsOpen by remember { mutableStateOf(false) }
    val showFeed: (String?) -> Unit = { name ->
        feedsOpen = false
        // Liked and Archived are views of the marks, not folders. Any other name is a folder that exists already.
        if (name == LIKED || name == ARCHIVED) {
            special = name
        } else {
            special = null
            viewModel.showFolder(name)
        }
    }
    // Each folder row with its count of subreddits (Gmail's labels), from the followed list.
    // not ported: TimelineScreen's feedPill and LocalBannerProbe (the capsule's folder switch takes its place everywhere,
    // nobody followed included, as the draft shows), NavigationDrawerItem (SelectableDropdownMenuItem carries its count)
    val followed by koinInject<AccountStore>().accounts.collectAsState()
    val feedMenu: @Composable () -> Unit = {
        // contentOffset: the menu opens 8 dp under the capsule, not on its edge (requests point 18; MTGA has none).
        GlassMenu(expanded = feedsOpen, onDismissRequest = { feedsOpen = false }, contentOffset = CapsuleMenuOffset) {
            // No Clear row: a feed is chosen, not cleared.
            val groups = if (special == null) 3 else 2
            DropdownMenuGroup(index = 0, count = groups) {
                SelectableDropdownMenuItem(selected = state.folder == null, onClick = { showFeed(null) }, text = "All", count = followed.size)
                state.folders.forEach { name ->
                    SelectableDropdownMenuItem(
                        selected = state.folder == name,
                        onClick = { showFeed(name) },
                        text = name,
                        count = followed.count { it.folder == name }
                    )
                }
            }
            DropdownMenuGroup(index = 1, count = groups) {
                listOf(LIKED, ARCHIVED).forEach { name ->
                    SelectableDropdownMenuItem(selected = state.folder == name, onClick = { showFeed(name) }, text = name)
                }
            }
            // Only while a feed is shown: Liked and Archived are never filtered.
            if (special == null) HideReadGroup(checked = hiding, onCheckedChange = { viewModel.setHideRead(feed, it) })
        }
    }
    // The capsule's navigation icon: the folder switch with the same menu, one composition.
    val feedSwitch: @Composable () -> Unit = {
        Box(Modifier.semantics { heading(); contentDescription = "Home" }) {
            Box {
                FolderSwitch(
                    icon = FrontrIcons.Folder,
                    trailingIcon = FrontrIcons.ExpandMore,
                    label = state.folder ?: "All",
                    expanded = feedsOpen,
                    onClick = { feedsOpen = true }
                )
                feedMenu()
            }
        }
    }

    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
    // The alert pops in and out (scale and fade) as the failures come and go.
    // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver's Box, its fixed size, background and the toggle
    // button around the visible flag
    val alert: (@Composable () -> Unit) = {
        AnimatedVisibility(
            visible = state.errors.isNotEmpty(),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            BannerAction(
                icon = FrontrIcons.Warning,
                label = "What went wrong",
                onClick = { showFailures = true },
                container = MaterialTheme.colorScheme.errorContainer,
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
    val banner: @Composable () -> Unit = {
        // One glass capsule, nothing under it: the folder switch, "Search", the alert on a failure only. Nobody followed:
        // the same capsule, the folder switch "All" and its menu (requests point 3).
        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/SearchBar.kt#AppBarWithSearch
        // not ported: AppBarWithSearch itself (the kit's AppBarWithSearch, ui/component/FeedBanner.kt, is called as it is)
        Box(Modifier.padding(horizontal = PageGutter, vertical = 8.dp)) {
            AppBarWithSearch(
                inputField = { SearchCapsuleHint(FrontrIcons.Search, listOf("Search"), onOpenSearch) },
                navigationIcon = feedSwitch,
                actions = { alert() }
            )
        }
    }

    // A post is read once it has gone past the top of the screen. Everything
    // before the first visible row has, by definition, and one pass of the
    // list costs one write rather than one per card.

    // No top bar at all. A bar that folds away and comes back still owns a
    // band of the screen the whole time it is on it, which on a phone is
    // several lines of a post. The title and its two actions are the first
    // zone of the list instead: they scroll away with everything else, one
    // flick or the back to top button brings them back, and the reading area
    // is the whole window.
    val pull = rememberPullToRefreshState()
    // In glass, the list is recorded as it scrolls, for the controls that
    // float over it (the refresh disc, the folder and back to top buttons)
    // to bend it.
    val look = LocalGlass.current
    val listBackdrop = rememberGlassBackdrop()
    // The page's ground is painted under the whole app, see MainActivity.
    Scaffold(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) { padding ->
        CompositionLocalProvider(LocalGlassBackdrop provides listBackdrop.takeIf { look != null }) {
        // The check pill lives outside the when, so it is on screen whether
        // Home is empty, failed or full, and whatever the scroll position.
        Box(Modifier.fillMaxSize()) {
        when {
            special == null && state.followedCount == 0 -> Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = LocalReadableInset.current)
            ) {
                banner()
                // The weight gives it the rest of the screen, so it sits in the middle of what is left under the
                // banner rather than against it.
                EmptyState(
                    title = "Nothing followed yet",
                    message = "Follow a few to see their posts here",
                    actionLabel = "Open Subreddits",
                    onAction = onOpenAccounts,
                    modifier = Modifier.weight(1f)
                )
            }

            // Pull works here too, so a failed refresh at launch does not
            // leave Home stuck until a restart.
            // The list pulled down uncovers the mark, under the status bar, where the list starts.
            unfiltered.isEmpty && state.errors.isNotEmpty() -> PullRevealBox(
                isRefreshing = state.loading,
                onRefresh = {
                    askedRefresh()
                    viewModel.refresh()
                },
                modifier = Modifier.fillMaxSize(),
                state = pull
            ) {
                // A list, because the pull gesture needs something scrollable.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = LocalReadableInset.current,
                        end = LocalReadableInset.current,
                        top = padding.calculateTopPadding(),
                        bottom = LocalDockPadding.current
                    )
                ) {
                    // The banner stays, so a folder whose subreddits all failed
                    // is not a dead end: the reader can still switch away.
                    item(key = "home-header") { banner() }
                    item(key = "nothing") {
                        EmptyState(
                            title = "Nothing could be loaded",
                            // The fact behind it, as the failure dialog names it: the headline most errors share.
                            message = state.errors.values.groupingBy { it.present().headline }.eachCount()
                                .maxByOrNull { it.value }?.key.orEmpty(),
                            actionLabel = "Try again",
                            onAction = { viewModel.refresh() },
                            modifier = Modifier.fillParentMaxHeight(0.8f)
                        )
                    }
                }
            }

            else -> PullRevealBox(
                isRefreshing = state.loading,
                onRefresh = {
                    askedRefresh()
                    viewModel.refresh()
                },
                modifier = Modifier.fillMaxSize(),
                state = pull
            ) {
                // Prefetch a page before the reader actually hits the bottom,
                // so scrolling stays continuous instead of stalling.
                val shouldLoadMore by remember {
                    derivedStateOf {
                        val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        last >= listState.layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
                    }
                }
                LaunchedEffect(shouldLoadMore, state.canLoadMore, state.pagingFailed) {
                    if (shouldLoadMore) viewModel.loadMore()
                }

                val inline = rememberInlineTarget(
                    listState = listState,
                    posts = state.posts,
                    keyOf = { feedItemKey(state.folder.orEmpty(), it.id) },
                    paused = viewing != null,
                    keySpace = state.folder
                )
                CompositionLocalProvider(LocalInlinePlaying provides inline) {
                // The Home zone is the one row drawn above the posts, so an
                // index in the list turns back into an index in the posts by
                // subtracting it.
                val headerCount = 1

                // Only the posts that were seen and are passed are marked read: a kept place or the way back to the
                // top jumps over posts that stay unread.
                // https://raw.githubusercontent.com/bluesky-social/social-app/main/src/view/com/util/List.tsx#onItemSeen
                MarkSeenPassed(state = listState, ids = postIds, header = headerCount, mark = { ids -> scope.launch { marks.markRead(ids) } })
                LazyColumn(
                    state = listState,
                    // Horizontal padding rather than a narrower list, so a
                    // drag in the margins of a wide window scrolls too.
                    // The list starts under the status bar and scrolls beneath it.
                    contentPadding = PaddingValues(
                        start = LocalReadableInset.current,
                        end = LocalReadableInset.current,
                        top = padding.calculateTopPadding(),
                        bottom = LocalDockPadding.current
                    ),
                    modifier = Modifier.fillMaxSize().then(if (look != null) Modifier.glassSource(listBackdrop, look) else Modifier)
                ) {
                    item(key = "home-header") { banner() }

                    // Each view says its own state, one title and at most one instruction (requests.md point 42): the button
                    // only where it leads somewhere (Open Folders, for a folder with no subreddit).
                    if (unfiltered.posts.isEmpty() && !state.loading) {
                        item(key = "view-empty") {
                            val name = state.folder
                            val none = when {
                                name == LIKED -> Triple("No liked posts", "Hold a post, then tap Like", false)
                                name == ARCHIVED -> Triple("No archived posts", "Hold a post, then tap Archive", false)
                                name == null -> Triple("No posts yet", "Pull down to refresh", false)
                                followed.none { it.folder == name } -> Triple("Nothing in $name", "File subreddits here", true)
                                else -> Triple("No posts in $name", "Pull down to refresh", false)
                            }
                            EmptyState(
                                title = none.first,
                                message = none.second,
                                actionLabel = if (none.third) "Open Folders" else null,
                                onAction = if (none.third) onOpenFolders else null,
                                // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineScreen.kt#TimelineScreen
                                modifier = Modifier.fillParentMaxHeight(0.7f).animateItem()
                            )
                        }
                    }

                    // Every post read and hidden: the way back, a row so the pull keeps working.
                    if (hiding && state.posts.isEmpty() && unfiltered.posts.isNotEmpty()) {
                        item(key = "all-read") {
                            AllReadState(
                                onShowRead = { viewModel.setHideRead(feed, false) },
                                modifier = Modifier.fillParentMaxHeight(0.7f).animateItem()
                            )
                        }
                    }

                    items(state.posts, key = { feedItemKey(state.folder.orEmpty(), it.id) }) { post ->
                        // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
                        // not ported: alert, showFeed, TimelineScreen (the screen is this file; only the post row is changed)
                        val mutedWord = remember(post, mutedWords) {
                            mutedWordIn(
                                mutedWords,
                                listOfNotNull(
                                    post.text, post.quoted?.text, post.card?.title, post.card?.description,
                                    post.authorName, post.authorHandle, post.relatedHandle
                                ) + post.links
                            )
                        }
                        if (mutedWord != null && post.id !in revealed) {
                            Box(Modifier.animateItem()) {
                                FoldedPost(mutedWord, onShow = { revealed = revealed + post.id })
                            }
                            return@items
                        }
                        PostCard(
                            post = post,
                            // Unknown until the file is read, and unknown
                            // means read: a border flashed on every card for
                            // one frame at launch would be worse than none.
                            unread = marksReady && post.id !in readIds,
                            // Dimmed once read (point 82), on Home, a folder, Liked and Archived alike.
                            read = marksReady && post.id in readIds,
                            onClick = { onOpenPost(post) },
                            onOpenProfile = onOpenFeed,
                            onOpenUser = { name -> RedditLink.userUrl(name)?.let(uriHandler::openUri) },
                            onOpenLink = { uriHandler.openUri(it) },
                            onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
                            showStats = settings.showCounts,
                            onOpenMedia = { index -> viewing = post to index },
                            // Posts arrive and merge while the list is on
                            // screen. Animating placement means a card slides
                            // into its row instead of teleporting.
                            modifier = Modifier.animateItem()
                        )
                    }

                    item(key = "footer") {
                        TimelineFooter(
                            state = state,
                            onLoadMore = { viewModel.loadMore(manual = true) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                }

                // The way back to the top shows only once it is a real chore.
                // The feed is chosen from the banner now, so nothing stacks with it.
                // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineScreen.kt#TimelineScreen
                val showBackToTop by remember {
                    derivedStateOf { listState.firstVisibleItemIndex >= BACK_TO_TOP_AFTER }
                }
                val newAbove = unreadAbove(listState, postIds, 1) { marksReady && it !in readIds }
                ScrollUpButton(
                    visible = showBackToTop || newAbove > 0,
                    icon = FrontrIcons.ArrowUp,
                    text = if (newAbove > 0) pluralStringResource(R.plurals.new_above, newAbove, newAbove) else null,
                    label = if (newAbove > 0) pluralStringResource(R.plurals.new_above_label, newAbove, newAbove) else "Back to the top",
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    // Centred above the dock, in either thumb's reach (requests.md point 47).
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = LocalDockPadding.current + 16.dp)
                )
            }
        }
        }
        }
    }
}

private enum class FooterKind { Loading, Failed, More, End }

// The footer's states (mark, failure, button, text) cross through nothing, as the draft shows (no Crossfade: it makes the
// height jump): animateContentSize is the one animator of the height, so AnimatedContent's own size change snaps. The
// footer is an item of the list: LazyItemScope.animateItem places it.
// https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/timeline/TimelineScreen.kt#TimelineFooter
// https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
// not ported: FooterKind's doc and the TimelineScreen (the screen is this file's own, only the footer's states are taken)
// not ported: simpleAnimatedContentSample (the sample's function; its AnimatedContent is used here, inline)
// not ported: foo, bar, baz (the sample's own demo functions)
// The fades read the theme's expressive effects springs (Suite U19, 2026-12-03).
// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
@Composable
private fun TimelineFooter(state: TimelineUiState, onLoadMore: () -> Unit, modifier: Modifier = Modifier) {
    val motionScheme = MaterialTheme.motionScheme
    val kind = when {
        state.loadingMore -> FooterKind.Loading
        state.pagingFailed -> FooterKind.Failed
        state.canLoadMore -> FooterKind.More
        else -> FooterKind.End
    }
    // The end of a list says nothing and takes no room; the three other states share one height (a mark, a failure with
    // its button, the button), so the list does not jump between them.
    Box(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = kind,
            transitionSpec = {
                (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                    .using(SizeTransform(clip = false) { _, _ -> snap() })
            },
            label = "timelineFooter"
        ) { shown ->
            when (shown) {
                FooterKind.End -> Spacer(Modifier.height(0.dp))
                else -> Box(Modifier.fillMaxWidth().heightIn(min = FOOTER_HEIGHT).padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                    when (shown) {
                        FooterKind.Loading -> LoadingMark(size = 28.dp)
                        FooterKind.Failed -> Column(
                            Modifier.padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Older posts did not load",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            BoldButton(onClick = onLoadMore) { Text("Try again") }
                        }
                        else -> BoldButton(onClick = onLoadMore) { Text("Load older posts") }
                    }
                }
            }
        }
    }
}

private const val LOAD_MORE_THRESHOLD = 5

/** The footer's one height while it shows something: the failure with its button is the tallest. */
private val FOOTER_HEIGHT = 112.dp

/** Posts scrolled past before the way back becomes worth a button. */
private const val BACK_TO_TOP_AFTER = 5

// The feed menu's third group, a check "Hide read": the menu's groups as TimelineScreen builds them and
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/GlassMenu.kt#CheckableDropdownMenuItem
// not ported: CheckableDropdownMenuItem (GlassMenu.kt's own row, called as it is)
@Composable
internal fun HideReadGroup(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    DropdownMenuGroup(index = 2, count = 3) {
        CheckableDropdownMenuItem(checked = checked, onCheckedChange = onCheckedChange, text = "Hide read")
    }
}

// What a feed left empty by the filter shows: the screen's own EmptyState, as the other empty cases call it
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#EmptyState
@Composable
internal fun AllReadState(onShowRead: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        title = "All read",
        message = "Pull down for new posts",
        actionLabel = "Show read",
        onAction = onShowRead,
        modifier = modifier
    )
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    // A zone centred in the space, like every empty screen, so an empty
    // Home still carries the wallpaper's colour.
    EmptyZone(
        title = title,
        message = message,
        actionLabel = actionLabel,
        onAction = onAction,
        modifier = modifier.fillMaxSize()
    )
}

private const val LIKED = "Liked"
private const val ARCHIVED = "Archived"

// Liked and Archived, local views as Infinity's read history is, pass their copies through its filter's NSFW line, with
// allowNSFW the reader's setting (Settings' Sensitive communities, point 88):
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/postfilter/PostFilter.java#L136-L142
// not ported: the vote, comment, type, flair and keyword lines of isPostAllowed (Frontr has no post filter)
/** Whether a copy of [post] may show: not when Reddit marks it sensitive and [allowNSFW] is off. Nothing is deleted. */
internal fun isPostAllowed(post: Post, allowNSFW: Boolean): Boolean = !(post.sensitive && !allowNSFW)
