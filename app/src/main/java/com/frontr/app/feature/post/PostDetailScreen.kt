package com.frontr.app.feature.post

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.offset
import com.frontr.app.ui.component.ZoneSurface
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.input.ImeAction
import com.frontr.app.ui.component.GlassSearchField
import com.frontr.app.ui.component.NewDot
import java.text.Normalizer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.stateDescription
import com.frontr.app.core.model.Conversation
import com.frontr.app.ui.component.FloatingPane
import com.frontr.app.ui.component.HoldAction
import com.frontr.app.ui.component.HoldMenu
import com.frontr.app.ui.component.TopActionSize
import com.frontr.app.ui.component.rememberHaptics
import com.frontr.app.ui.glass.ElevationTokens
import com.frontr.app.ui.glass.LocalGlass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.PageGutter
import com.frontr.app.ui.component.navigationBarBottom
import com.frontr.app.ui.component.relativeTime
import androidx.compose.ui.graphics.Color
import com.frontr.app.ui.component.RejectOnFailure
import com.frontr.app.ui.component.LoadingMark
import com.frontr.app.ui.component.plus
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.BoldIconButton
import com.frontr.app.ui.component.StatsRow
import com.frontr.app.ui.component.QuietButton
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.FloatingTopBar
import com.frontr.app.ui.component.BarTitle
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.frontr.app.ui.component.PostCard
import com.frontr.app.core.common.present
import com.frontr.app.core.common.AppError
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.frontr.app.ui.component.pageCanScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.size
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ShapeDefaults
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.pluralStringResource
import com.frontr.app.R
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.frontr.app.core.link.ProcessTextIntentActionsHandler
import com.frontr.app.core.link.RedditLink
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frontr.app.core.media.MediaDownloader
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.core.link.LinkRouter
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.feature.media.MediaViewer
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.ContentHider
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.ModerationUI
import com.frontr.app.ui.component.MutedPost
import com.frontr.app.data.mute.MutedWordStore
import com.frontr.app.core.model.TextRange
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.frontr.app.ui.component.ContextLine
import com.frontr.app.ui.component.LinkCardBlock
import com.frontr.app.ui.component.MediaBlock
import com.frontr.app.ui.component.QuoteBlock
import com.frontr.app.ui.component.compactCount
import com.frontr.app.ui.component.contextLine
import com.frontr.app.ui.icon.FrontrIcons
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * One post, read in full. Everything comes from the local cache, so opening a
 * post is instant and costs no request. Text is selectable, mentions open the
 * sub in the app, links open the real URL, and sharing uses the reddit.com
 * address so the recipient needs nothing special to open it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    id: String,
    from: String?,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenPost: (Post) -> Unit,
    viewModel: PostDetailViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    RejectOnFailure((state.thread as? ThreadState.Failed)?.error)
    val context = LocalContext.current

    LaunchedEffect(id) { viewModel.load(id, from) }

    val post = state.post

    // No top capsule (point 54): the system back returns, Share and Copy link are among the post's own buttons. The
    // page's ground is painted under the whole app, see MainActivity; the list scrolls full screen with no fade at its
    // top (point 78): every row shows up to the window's top, under the status bar. PostPage turns FloatingFrame's
    // softEdge off, the kit's own switch, as View.setVerticalFadingEdgeEnabled(false)
    // (https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/view/View.java#setVerticalFadingEdgeEnabled).
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
    // (its Scaffold and FloatingTopBar left out; onBack stays in the route's signature).
    val listState = rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            when {
                // Marked sensitive by Reddit: one centred line, as the page's other failed states, and nothing else
                // (no Try again, no Open on Reddit). FeedRepository.loadConversation kept nothing of the post.
                state.sensitive -> SensitivePost(Modifier.fillMaxSize())
                post != null -> PostPage(
                    listState = listState,
                    post = post,
                    thread = state.thread,
                    loadingMore = state.loadingMore,
                    failedMore = state.failedMore,
                    onLoadMore = viewModel::loadMore,
                    onOpenProfile = onOpenProfile,
                    onOpenPost = onOpenPost,
                    onRetry = viewModel::retryThread,
                    shareLink = viewModel.shareLink(post),
                    lastVisit = state.lastVisit
                )
                state.missing -> {
                    val error = (state.thread as? ThreadState.Failed)?.error
                        Text(
                            // The server's own reason when it gave one, a deletion or
                            // a suspension, rather than a guess.
                            // The headline, then its one line under it.
                            (error as? AppError.PostUnavailable)
                                ?.present()?.let { "${it.headline}\n${it.explanation}" }
                                ?: "This post can't be shown\nNot saved on this phone",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center).padding(32.dp)
                        )
                }
                else -> LoadingMark(Modifier.align(Alignment.Center), size = 96.dp)
            }
        }
    }
}

// Ported from https://github.com/bluesky-social/social-app/blob/main/src/components/moderation/ContentHider.tsx#ContentHider
// (a blur with noOverride: its label alone, no Show). Drawn on the kit's EmptyZone, as FeedScreen's empty states.
// not ported: ContentHiderActive's pane and override, labelName, ModerationDetailsDialog and its "Learn more"
// (nothing to explain or open), ignoreMute and isJustAMute (muted words fold a post in FoldedPost)
/** What a post Reddit marks sensitive shows when opened by a link: one centred line, nothing else. */
@Composable
internal fun SensitivePost(modifier: Modifier = Modifier) {
    EmptyZone(title = "This post is marked sensitive", message = "", modifier = modifier)
}

/**
 * The page itself, the screen's pieces over data handed in (the screenshot test draws it with fixed data): the frame
 * with no fade at its top, rows running under the status bar, then the conversation. The frame is the one SearchScreen uses; the body
 * is PostDetailScreen's Scaffold content, ported from
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
 */
@Composable
internal fun PostPage(
    listState: LazyListState,
    post: Post,
    thread: ThreadState,
    loadingMore: Set<String>,
    failedMore: Set<String>,
    onLoadMore: (CommentLine.More) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenPost: (Post) -> Unit,
    onRetry: () -> Unit,
    shareLink: String,
    /** When the reader last opened this post before now (PostVisits), null at a first visit: newer comments get the dot. */
    lastVisit: Long? = null
) {
    // The way to the next top comment (Jerboa's parentListStateIndexes and scrollToNextParentComment), drawn while
    // the list shows comments and only with two top comments or more; the list keeps room for it at its end. Placed as
    // TimelineScreen places its way back to the top: derivedStateOf on the list, centred at the bottom.
    // https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/Utils.kt#scrollToNextParentComment
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
    // not ported: scrollToNextParentComment (ported whole below, NextCommentAction calls it)
    // not ported: TimelineScreen (only its ScrollUpButton's placement is taken)
    // not ported: alert, showFeed (TimelineScreen's feed banner and folder choice, Home's own)
    val conversation = (thread as? ThreadState.Ready)?.conversation
    val nodes = conversation?.comments.orEmpty()
    val firstComment = firstCommentIndex(conversation)
    val parentListStateIndexes = remember(nodes, firstComment) { parentListStateIndexes(firstComment, nodes) }
    val hasNextComment = parentListStateIndexes.size >= 2
    val showsComments by remember(listState, firstComment) {
        derivedStateOf { listState.layoutInfo.visibleItemsInfo.any { it.index >= firstComment } }
    }
    // Find in comments (point 83): Infinity's searchComment over the page's lines (FindState below), its field floating at
    // the bottom of the frame in place of the next comment action, the frame's bottom room its height. The system back
    // closes the field first.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostPage
    val find = rememberFindState(post.id, nodes)
    BackHandler(enabled = find.searching) { find.close() }
    val navigationBar = navigationBarBottom()
    FloatingFrame(
        bottom = navigationBar + when {
            find.searching -> find.height + 32.dp
            hasNextComment -> TopActionSize + 32.dp
            else -> 0.dp
        },
        scroll = listState,
        softEdge = false,
        top = {},
        overlay = {
            if (hasNextComment) {
                NextCommentAction(
                    visible = showsComments && !find.searching,
                    listState = listState,
                    parentListStateIndexes = parentListStateIndexes,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navigationBar + 16.dp)
                )
            }
            FindOverlay(find, Modifier.align(Alignment.BottomCenter))
        }
    ) { padding ->
        ConversationView(
            listState = listState,
            contentPadding = padding,
            post = post,
            thread = thread,
            loadingMore = loadingMore,
            failedMore = failedMore,
            onLoadMore = onLoadMore,
            onOpenProfile = onOpenProfile,
            onOpenPost = onOpenPost,
            onRetry = onRetry,
            shareLink = shareLink,
            find = find,
            lastVisit = lastVisit
        )
    }
}

/**
 * The post in the middle of its conversation: what it answers above, then
 * the post itself in full, the author's own thread, and the comments as a
 * tree on the page, each answer set in under the comment it answers.
 */
@Composable
private fun ConversationView(
    listState: LazyListState,
    contentPadding: PaddingValues,
    post: Post,
    thread: ThreadState,
    loadingMore: Set<String>,
    failedMore: Set<String>,
    onLoadMore: (CommentLine.More) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenPost: (Post) -> Unit,
    onRetry: () -> Unit,
    shareLink: String,
    find: FindState,
    lastVisit: Long?
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val downloader: MediaDownloader = koinInject()
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    val mutedWords by koinInject<MutedWordStore>().items.collectAsState()
    var revealed by remember(post.id) { mutableStateOf(setOf<String>()) }
    var viewing by remember { mutableStateOf<Pair<Post, Int>?>(null) }
    val conversation = (thread as? ThreadState.Ready)?.conversation
    // The folded comments, by id, for the page's life and through a recreation (Jerboa keeps them in its
    // PostViewModel's unExpandedComments, which commentNodeItem's isExpanded and toggleExpanded read and write;
    // SearchScreen remembers it in the screen, as here, saved with the page). Taken from Jerboa, AGPL-3.0: this part
    // stays under AGPL-3.0.
    // https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
    var unExpandedComments by rememberSaveable(post.id, stateSaver = unExpandedCommentsSaver) { mutableStateOf(emptySet<String>()) }
    // AutoModerator's comments start folded (point 83, as Apollo folds them): for those, a toggle in the set opens them,
    // so the set stays the reader's own taps and a recreation keeps both.
    val startsFolded = remember(conversation) {
        conversation?.comments.orEmpty().mapNotNull { line ->
            (line as? CommentLine.Reply)?.post?.takeIf { it.authorName.removePrefix("u/").equals("AutoModerator", ignoreCase = true) }?.id
        }.toSet()
    }
    val isExpanded: (String) -> Boolean = { commentId -> (commentId in unExpandedComments) == (commentId in startsFolded) }
    val toggleExpanded: (String) -> Unit = { commentId ->
        unExpandedComments = if (commentId in unExpandedComments) unExpandedComments - commentId else unExpandedComments + commentId
    }
    // Infinity's searchComment scrolls the list to the comment found (scrollToPosition); here a folded comment holding
    // it, or folding it away, opens first, and the comment comes under the status bar's height. Taken from Infinity,
    // AGPL-3.0: this part stays under AGPL-3.0.
    // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/ViewPostDetailFragment.java#searchComment
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    LaunchedEffect(find.searchCommentId) {
        val comments = conversation?.comments ?: return@LaunchedEffect
        val i = comments.indexOfFirst { (it as? CommentLine.Reply)?.post?.id == find.searchCommentId }
        if (i < 0) return@LaunchedEffect
        foldedAround(comments, i, isExpanded).forEach(toggleExpanded)
        // A muted word's fold opens on the comment found too, as Show does.
        find.searchCommentId?.let { revealed = revealed + it }
        listState.animateScrollToItem(firstCommentIndex(conversation) + i, -statusBar)
    }

    viewing?.let { (shown, index) ->
        MediaViewer(
            postId = shown.id,
            media = shown.media,
            startIndex = index,
            onDownload = { downloader.download(it, shown.authorHandle, shown.permalink) },
            onDismiss = { viewing = null }
        )
    }

    @Composable
    fun ReplyCard(item: Post, onClick: () -> Unit = { onOpenPost(item) }, modifier: Modifier = Modifier) {
        PostCard(
            post = item,
            onClick = onClick,
            onOpenUser = { name -> RedditLink.userUrl(name)?.let(uriHandler::openUri) },
            onOpenLink = { uriHandler.openUri(it) },
            onDownload = { downloader.download(it, item.authorHandle, item.permalink) },
            showStats = settings.showCounts,
            onOpenMedia = { index -> viewing = item to index },
            // The post's own page always shows the whole text (point 82).
            limitLines = false,
            modifier = modifier
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // Horizontal padding rather than a narrower list, so a drag in the
        // margins of a wide window scrolls too.
        contentPadding = PaddingValues(
            start = LocalReadableInset.current,
            end = LocalReadableInset.current,
            top = PageGutter
        ).plus(contentPadding)
    ) {
        // The cards of earlier posts carry their own margin; the post, the heading and the comments sit on the page's
        // gutter, so one line runs down the screen.
        val gutter = Modifier.padding(horizontal = PageGutter)
        val ancestors = conversation?.ancestors.orEmpty()
        if (ancestors.isNotEmpty()) {
            item(key = "earlier") { SectionLabel("Earlier in the conversation") }
            items(ancestors, key = { "a" + it.id }) { ReplyCard(it) }
        }

        item(key = "main") {
            PostBody(
                modifier = gutter,
                post = post,
                showCounts = settings.showCounts,
                onOpenProfile = onOpenProfile,
                onOpenMedia = { index -> viewing = post to index },
                shareLink = shareLink,
                // Offered once there is a comment to find.
                onFind = find::open.takeIf { conversation?.comments.orEmpty().any { it is CommentLine.Reply } }
            )
        }

        val continuation = conversation?.continuation.orEmpty()
        if (continuation.isNotEmpty()) {
            item(key = "threadlabel") { SectionLabel("Thread") }
            items(continuation, key = { "t" + it.id }) { ReplyCard(it) }
        }

        // No heading (point 59): the count is in the post's row. What the comments area says, it says centred in the
        // space left, as FeedScreen's empty item (fillParentMaxHeight).
        when (thread) {
            ThreadState.Loading -> item(key = "loading") {
                Row(
                    modifier = Modifier.fillParentMaxHeight(0.5f).fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LoadingMark(size = 22.dp)
                    Text("Loading comments", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            is ThreadState.Failed -> item(key = "failed") {
                val presentation = thread.error.present()
                Column(
                    modifier = gutter.fillParentMaxHeight(0.5f).fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    // A saved post that is gone from Reddit: say so plainly.
                    // There are no replies to fetch and retrying changes nothing.
                    val gone = thread.error as? AppError.PostUnavailable
                    Text(
                        if (gone != null) "No longer available on Reddit" else "Comments couldn't be loaded",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        if (gone != null) presentation.explanation else presentation.headline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (gone == null) {
                        BoldButton(onClick = onRetry) { Text("Try again") }
                    }
                }
            }

            is ThreadState.Ready -> {
                if (thread.conversation.comments.isEmpty()) item(key = "nocomments") {
                    Box(Modifier.fillParentMaxHeight(0.5f).fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No comments yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                // Jerboa's commentNodeItem, flattened: a line hides (isCollapsedByParent) under a folded comment above it
                // of smaller depth; a folded comment keeps its own line, "u/name, +N" (collapsedCommentsCount).
                val nodes = thread.conversation.comments
                val isCollapsedByParent = isCollapsedByParent(nodes, isExpanded)
                nodes.forEachIndexed { index, line ->
                    // Answers sit in under what they answer, a few levels deep
                    // at most, so a long exchange still has room to read.
                    val depth = line.depth.coerceIn(0, MAX_INDENT)
                    when (line) {
                        is CommentLine.Reply -> item(key = "c" + line.post.id) {
                            // A comment has no page of its own in Frontr: a tap folds it and its replies, a long press
                            // opens Copy text and Share; its name, links and pictures keep their own taps.
                            CommentNodeItem(visible = !isCollapsedByParent[index]) {
                                // A muted word folds the comment alone, its answers stay under it (point 93). The fold
                                // starts where the comment's words do, its own margin is the page's gutter.
                                MutedPost(
                                    post = line.post,
                                    mutedWords = mutedWords,
                                    revealed = revealed,
                                    onReveal = { revealed = revealed + it },
                                    modifier = Modifier.padding(start = (INDENT_STEP * depth).dp, bottom = 16.dp)
                                ) {
                                    Comment(
                                        post = line.post,
                                        depth = depth,
                                        isExpanded = isExpanded(line.post.id),
                                        collapsedCommentsCount = collapsedCommentsCount(nodes, index),
                                        isSubmitter = isSubmitter(line.post, post),
                                        toggleExpanded = { toggleExpanded(line.post.id) },
                                        modifier = gutter,
                                        onOpenProfile = { name -> RedditLink.userUrl(name)?.let(uriHandler::openUri) },
                                        onOpenMedia = { media -> viewing = line.post to media },
                                        downloader = downloader,
                                        highlight = find.highlight,
                                        isSearchResult = line.post.id == find.searchCommentId,
                                        // ReadMarks.markReadIfOld's test the other way round: written after the previous
                                        // visit is new; at a first visit nothing is.
                                        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/read/ReadMarks.kt#markReadIfOld
                                        isNew = lastVisit != null && line.post.publishedAtMillis > lastVisit
                                    )
                                }
                            }
                        }
                        is CommentLine.More -> item(key = "m" + line.cursor) {
                            CommentNodeItem(visible = !isCollapsedByParent[index]) {
                                MoreComments(
                                    more = line,
                                    loading = line.cursor in loadingMore,
                                    failed = line.cursor in failedMore,
                                    onLoad = { onLoadMore(line) },
                                    onOpenOnReddit = { LinkRouter.openOutside(context, post.permalink) },
                                    modifier = gutter.padding(start = (INDENT_STEP * depth).dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Where Reddit left comments out of the page. The rest of the comments load
 * by themselves as the reader reaches the end, the rest of a thread when
 * the reader asks for it.
 */
@Composable
private fun MoreComments(
    more: CommentLine.More,
    loading: Boolean,
    failed: Boolean,
    onLoad: () -> Unit,
    onOpenOnReddit: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (more.topLevel && !failed) LaunchedEffect(more.cursor) { onLoad() }
    Row(
        // On the page's gutter like the comments around it (the caller's modifier carries it).
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, if (more.topLevel) Alignment.CenterHorizontally else Alignment.Start),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            failed -> {
                QuietButton(onClick = onLoad) { Text("Try again") }
                if (more.topLevel) BoldButton(onClick = onOpenOnReddit) { Text("See the rest on Reddit") }
            }
            loading || more.topLevel -> {
                LoadingMark(size = 22.dp)
                Text(
                    if (more.topLevel) "Loading more comments" else "Loading replies",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> QuietButton(onClick = onLoad) { Text("More replies") }
        }
    }
}

// A reply is set in 16 dp per depth (point 54).
private const val INDENT_STEP = 16
private const val MAX_INDENT = 5

// Ported from Jerboa's commentNodeItem, which passes `isCollapsedByParent || !isExpanded(commentId)` down to the
// children of each node; Frontr's tree is flat (a comment's replies are the lines after it of greater depth), so the
// same rule is walked down the lines: under a folded comment every line of greater depth is collapsed by its parent,
// the first line of the same depth or less ends it. Taken from Jerboa, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
// not ported: commentNodeItem's offsets, swipe actions, votes, action bar, view source and ShowMoreChildrenNode
// (Frontr has no account; Reddit's own More line stands for showMoreChildren)
/** For each line, whether a folded comment above it hides it. */
internal fun isCollapsedByParent(nodes: List<CommentLine>, isExpanded: (commentId: String) -> Boolean): BooleanArray {
    val isCollapsedByParent = BooleanArray(nodes.size)
    // The depth of the folded comment whose replies are being walked, null when none is.
    var foldedDepth: Int? = null
    nodes.forEachIndexed { index, node ->
        if (foldedDepth != null && node.depth > foldedDepth!!) {
            isCollapsedByParent[index] = true
            return@forEachIndexed
        }
        foldedDepth = null
        if (node is CommentLine.Reply && !isExpanded(node.post.id)) foldedDepth = node.depth
    }
    return isCollapsedByParent
}

// Jerboa's CommentNodeHeader shows collapsedCommentsCount (commentView.counts.child_count) on a folded comment's line;
// Reddit's page gives no count, so it is the replies on the page under the comment: the Reply lines after it of
// greater depth, up to the first of the same depth or less. Taken from Jerboa, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
/** How many replies a fold of the comment at [index] hides. */
internal fun collapsedCommentsCount(nodes: List<CommentLine>, index: Int): Int {
    val depth = nodes[index].depth
    var collapsedCommentsCount = 0
    for (node in nodes.subList(index + 1, nodes.size)) {
        if (node.depth <= depth) break
        if (node is CommentLine.Reply) collapsedCommentsCount++
    }
    return collapsedCommentsCount
}

// The folded comments' ids, kept in the page's saved state as a list of strings.
// https://github.com/androidx/androidx/blob/androidx-main/compose/runtime/runtime-saveable/src/commonMain/kotlin/androidx/compose/runtime/saveable/ListSaver.kt#listSaver
internal val unExpandedCommentsSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })

// Jerboa's commentNodeItem draws each line in AnimatedVisibility(visible = !isCollapsedByParent, expandVertically,
// shrinkVertically); the springs here are the theme's motion scheme (Material 3 Expressive's), none when the system
// removes animations. Taken from Jerboa, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
@Composable
private fun CommentNodeItem(visible: Boolean, content: @Composable () -> Unit) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
        exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec())
    ) { content() }
}

// Ported from Jerboa's calculateBorderColor: depth 0 has no line (the page's own colour), each deeper level takes the
// next colour of the list, cycling. Jerboa's colorList is fixed colours; here it is the scheme's own roles, which read
// on the page by day and by night: primary, tertiary, secondary, then their containers' "on" tones.
// Taken from Jerboa, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#calculateBorderColor
@Composable
private fun calculateBorderColor(defaultBackground: Color, depth: Int): Color {
    val scheme = MaterialTheme.colorScheme
    val colorList = listOf(
        scheme.primary,
        scheme.tertiary,
        scheme.secondary,
        scheme.onPrimaryContainer,
        scheme.onTertiaryContainer,
        scheme.onSecondaryContainer
    )
    return if (depth == 0) {
        defaultBackground
    } else {
        colorList[depth.minus(1).mod(colorList.size)]
    }
}

// Ported from Infinity's CommentsRecyclerViewAdapterNew (comment.isSubmitter() colours the author and marks it): Reddit's
// saved page has no is_submitter attribute, so the comment's author is matched to the post's (relatedHandle). A deleted
// author never matches. Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/adapters/CommentsRecyclerViewAdapterNew.java#L413-L420
// not ported: isModerator, mModeratorColor and the shield (no saved page shows the attribute yet), the mic drawable
// (the mark is the word OP), mCurrentUserColor (no account)
/** Whether [comment] is written by the author of [post]. */
internal fun isSubmitter(comment: Post, post: Post): Boolean {
    val authorPrefixed = post.relatedHandle?.takeIf { it.isNotBlank() }?.let { "u/$it" } ?: return false
    return comment.authorName.equals(authorPrefixed, ignoreCase = true)
}

// Ported from Jerboa's scrollToNextParentComment and scrollToPreviousParentComment, the nearest index of a top
// comment after (or before) the first visible item, split out so it can be tested. Taken from Jerboa, AGPL-3.0: this
// part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/Utils.kt#scrollToNextParentComment
internal fun nearestNextIndex(parentListStateIndexes: List<Int>, firstVisibleItemIndex: Int): Int? =
    parentListStateIndexes.firstOrNull { parentIndex -> parentIndex > firstVisibleItemIndex }

internal fun nearestPreviousIndex(parentListStateIndexes: List<Int>, firstVisibleItemIndex: Int): Int? =
    parentListStateIndexes.lastOrNull { parentIndex -> parentIndex < firstVisibleItemIndex }

// Jerboa's commentNodeItem calls addToParentIndexes for each node of depth 0 and increaseLazyListIndexTracker for each
// item; Frontr's items before the comments are known (ConversationView: the earlier posts and their label, the post,
// the thread and its label), so the lazy index of each top comment is counted from the conversation.
// Taken from Jerboa, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
/** The lazy list's index of the first comment line, as ConversationView lays its items. */
internal fun firstCommentIndex(conversation: Conversation?): Int {
    var lazyListIndexTracker = 0
    val ancestors = conversation?.ancestors.orEmpty()
    if (ancestors.isNotEmpty()) lazyListIndexTracker += 1 + ancestors.size
    lazyListIndexTracker += 1
    val continuation = conversation?.continuation.orEmpty()
    if (continuation.isNotEmpty()) lazyListIndexTracker += 1 + continuation.size
    return lazyListIndexTracker
}

/** The lazy list's index of every top comment (depth 0). */
internal fun parentListStateIndexes(firstCommentIndex: Int, nodes: List<CommentLine>): List<Int> =
    nodes.indices.filter { nodes[it] is CommentLine.Reply && nodes[it].depth == 0 }.map { firstCommentIndex + it }

// Ported from Jerboa's Utils.kt: a coroutine of the screen's scope scrolls the list to the nearest top comment.
// Taken from Jerboa, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/Utils.kt#scrollToNextParentComment
// not ported: the rest of Utils.kt (Lemmy's links, votes, locales and the rest of the app's helpers)
internal fun scrollToNextParentComment(scope: CoroutineScope, parentListStateIndexes: List<Int>, listState: LazyListState) {
    scope.launch {
        nearestNextIndex(parentListStateIndexes, listState.firstVisibleItemIndex)?.let { nearestNextIndex ->
            listState.animateScrollToItem(nearestNextIndex)
        }
    }
}

internal fun scrollToPreviousParentComment(scope: CoroutineScope, parentListStateIndexes: List<Int>, listState: LazyListState) {
    scope.launch {
        nearestPreviousIndex(parentListStateIndexes, listState.firstVisibleItemIndex)?.let { nearestPreviousIndex ->
            listState.animateScrollToItem(nearestPreviousIndex)
        }
    }
}

// Ported from Frontr's FloatingAction (the kit's round pane of glass, a FAB's resting elevation, the icon in the
// accent) with ScrollUpButton's fade and scale in and out, given a long press as well: a tap goes to the next top
// comment, a long press to the previous one (Jerboa's two scrolls).
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/FloatingPane.kt#FloatingAction
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/ScrollUpButton.kt#ScrollUpButton
// not ported: FloatingAction's tint parameter (always the accent), ScrollUpButton's text (no count)
@Composable
private fun NextCommentAction(
    visible: Boolean,
    listState: LazyListState,
    parentListStateIndexes: List<Int>,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.8f),
        exit = fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.8f),
        modifier = modifier
    ) {
        FloatingPane(shape = CircleShape, shadowElevation = ElevationTokens.Level3) {
            Box(
                Modifier
                    .size(TopActionSize)
                    .clip(CircleShape)
                    .combinedClickable(
                        role = Role.Button,
                        onLongClickLabel = "Previous comment",
                        onLongClick = {
                            haptics.tick()
                            scrollToPreviousParentComment(scope, parentListStateIndexes, listState)
                        },
                        onClick = {
                            haptics.tick()
                            scrollToNextParentComment(scope, parentListStateIndexes, listState)
                        }
                    )
                    .semantics { contentDescription = "Next comment" },
                contentAlignment = Alignment.Center
            ) {
                Icon(FrontrIcons.ArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/**
 * A comment on the page, no card. A tap folds it, as Jerboa's commentNodeItem toggles isExpanded on a click: the
 * header stays, "u/name, +N" in place of the time (collapsedCommentsCount), the body goes in AnimatedVisibility
 * (expandVertically, shrinkVertically). A long press opens the readers' long press menu (HoldMenu, as PostActions opens
 * it on a post: menuOpen, bounds, the original hidden while open) with Copy text, Share and Translate. The text is no longer in a
 * SelectionContainer: its long press would select instead of opening the menu, whose Copy text gives the whole text.
 * Taken from Jerboa, AGPL-3.0: the fold stays under AGPL-3.0.
 * https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
 * not ported: commentNodeItem's swipe actions, votes, action bar and view source (no account in Frontr)
 */
@Composable
private fun Comment(
    post: Post,
    depth: Int,
    isExpanded: Boolean,
    collapsedCommentsCount: Int,
    isSubmitter: Boolean,
    toggleExpanded: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenMedia: (Int) -> Unit,
    downloader: MediaDownloader,
    modifier: Modifier = Modifier,
    highlight: String? = null,
    isSearchResult: Boolean = false,
    isNew: Boolean = false
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    // PostActions' menuOpen and bounds: the comment's place in its window, which HoldMenu lifts the copy from.
    var menuOpen by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    // Looked up as the menu opens, as PostActions does for a post: Language may have been installed since the last time.
    // https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/widget/Editor.java#ProcessTextIntentActionsHandler
    // not ported: initializeAccessibilityActions, onInitializeMenu, performMenuItemAction, performAccessibilityAction,
    // onInitializeAccessibilityNodeInfo, getLabel, isSupportedActivity, loadSupportedActivities, fireIntent, performAction,
    // createProcessTextIntent, createProcessTextIntentForResolveInfo (in app/src/main/java/com/frontr/app/core/link/ProcessTextIntentActionsHandler.kt#ProcessTextIntentActionsHandler)
    var processText by remember { mutableStateOf<ProcessTextIntentActionsHandler?>(null) }
    val folded = pluralStringResource(R.plurals.post_replies, collapsedCommentsCount, collapsedCommentsCount.toString())
    if (menuOpen) {
        HoldMenu(
            bounds = bounds,
            actions = listOfNotNull(
                HoldAction(FrontrIcons.ContentCopy, "Copy text", run = { copyText(context, post.text) }),
                HoldAction(FrontrIcons.Share, "Share", run = { share(context, post.permalink) }),
                processText?.takeIf { it.canProcessText }?.let { handler ->
                    HoldAction(FrontrIcons.Translate, "Translate", run = { handler.performAction(post.text) })
                }
            ),
            onDismiss = { menuOpen = false }
        ) {
            // On the page a comment stands on the ground itself. Lifted over the dimmed page it takes the post card's own
            // zone, 8 dp past its edges, so its small words are read and its text keeps its place.
            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#PostCard
            // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui/src/commonMain/kotlin/androidx/compose/ui/layout/LayoutModifier.kt#layout
            ZoneSurface(
                modifier = Modifier.layout { measurable, constraints ->
                    val extra = 8.dp.roundToPx()
                    val placeable = measurable.measure(constraints.offset(horizontal = extra * 2, vertical = extra))
                    layout(placeable.width - extra * 2, placeable.height - extra) { placeable.place(-extra, -extra) }
                },
                shape = ShapeDefaults.Large
            ) {
                CommentContent(
                    post, depth, isExpanded, collapsedCommentsCount, isSubmitter, onOpenProfile, onOpenMedia, downloader,
                    Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp), highlight, isSearchResult, isNew
                )
            }
        }
    }
    CommentContent(
        post, depth, isExpanded, collapsedCommentsCount, isSubmitter, onOpenProfile, onOpenMedia, downloader,
        highlight = highlight,
        isSearchResult = isSearchResult,
        isNew = isNew,
        modifier = modifier
            .onGloballyPositioned { bounds = it.boundsInWindow() }
            .graphicsLayer { alpha = if (menuOpen) 0f else 1f }
            .combinedClickable(
                onClickLabel = if (isExpanded) "Fold" else "Open",
                onLongClickLabel = "Copy or share",
                onLongClick = {
                    haptics.firm()
                    processText = if (post.text.isBlank()) null else ProcessTextIntentActionsHandler(context)
                    menuOpen = true
                },
                onClick = toggleExpanded
            )
            .semantics { if (!isExpanded) stateDescription = "Folded, $folded" }
    )
}

/**
 * The comment as drawn on the page and lifted by HoldMenu (Jerboa's swipeableContent in commentNodeItem: the header
 * always, the body only while isExpanded). The author's icon (32 dp), "u/name," in titleSmall and the time in
 * bodyMedium on one line, the text, the score under it. A reply is set in 16 dp per depth with a 2 dp thread line
 * on its start side, its colour by depth (calculateBorderColor), drawn as AndroidX's MatchParentDividerForText does: a
 * Row of intrinsic minimum height whose divider fills it. The name's tap target, the linkified text, the media and the
 * link card are PostBody's. "OP" after the name marks the post's author (Infinity's isSubmitter).
 * Taken from Jerboa and Infinity, AGPL-3.0: the fold, the colours and the mark stay under AGPL-3.0.
 * https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostBody
 * https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation-layout/samples/src/main/java/androidx/compose/foundation/layout/samples/IntrinsicSample.kt#MatchParentDividerForText
 * Its layout is the draft's, from Infinity's item_comment.xml (author_icon, author, content, score).
 * not ported: MatchParentDividerForText's two sample texts (the Row, the weight and the divider are taken)
 * not ported: PostBody's title, context line, quote block, full date, stats line and the action buttons (a comment has none)
 */
@Composable
private fun CommentContent(
    post: Post,
    depth: Int,
    isExpanded: Boolean,
    collapsedCommentsCount: Int,
    isSubmitter: Boolean,
    onOpenProfile: (String) -> Unit,
    onOpenMedia: (Int) -> Unit,
    downloader: MediaDownloader,
    modifier: Modifier,
    highlight: String? = null,
    isSearchResult: Boolean = false,
    isNew: Boolean = false
) {
    val uriHandler = LocalUriHandler.current
    val author = post.authorName.removePrefix("u/")
    val motionScheme = MaterialTheme.motionScheme
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = (INDENT_STEP * (depth - 1).coerceAtLeast(0)).dp, bottom = 16.dp)
            .height(IntrinsicSize.Min)
    ) {
        if (depth > 0) {
            val borderColor = calculateBorderColor(MaterialTheme.colorScheme.background, depth)
            Box(
                Modifier.width(2.dp).fillMaxHeight().clip(CircleShape)
                    .background(borderColor)
            )
            Spacer(Modifier.width((INDENT_STEP - 2).dp))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Avatar(url = post.avatarUrl, name = author, size = 32.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Its own tap target, not widened to 48 dp over the time beside it
                // (ViewConfiguration.minimumTouchTargetSize, as in PostBody's header).
                val viewConfiguration = LocalViewConfiguration.current
                val exactTouch = remember(viewConfiguration) {
                    object : ViewConfiguration by viewConfiguration {
                        override val minimumTouchTargetSize: DpSize = DpSize.Zero
                    }
                }
                CompositionLocalProvider(LocalViewConfiguration provides exactTouch) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // A comment's author from the network takes its own direction (point 85, as PostCard's NameRow):
                        // "u/name" stays whole in a right-to-left layout.
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
                        Text(
                            post.authorName,
                            style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(ShapeDefaults.Small)
                                .semantics { contentDescription = "Open u/$author" }
                                .clickable(role = Role.Button) {
                                    RedditLink.userUrl(author)?.let(uriHandler::openUri)
                                }
                        )
                        // Infinity's isSubmitter colours the author in mSubmitterColor; here the word OP after the name,
                        // in the accent, read as what it means.
                        if (isSubmitter) {
                            Text(
                                " OP",
                                style = MaterialTheme.typography.labelLarge,
                                color = LocalGlass.current?.headingTint ?: MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.semantics { contentDescription = "author of the post" }
                            )
                        }
                        Text(
                            // The comma is drawn outside the name's clipped tap target, which cut its tail. Folded, the
                            // count of the replies it hides in place of the time (Jerboa's collapsedCommentsCount).
                            if (isExpanded || collapsedCommentsCount == 0) ", ${relativeTime(post.publishedAtMillis)}"
                            else ", +$collapsedCommentsCount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        // Written since the last visit (point 83): the readers' new dot at the end of the name line,
                        // 8 dp after the time, as PostCard's NameRow places it; TalkBack reads "New".
                        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/NewDot.kt#NewDot
                        NewDot(visible = isNew, modifier = Modifier.padding(start = 8.dp).semantics { contentDescription = "New" })
                    }
                }
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val linkColor = MaterialTheme.colorScheme.primary
                // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostBody
                // (its body: linkify's annotated text in a SelectionContainer, remembered by the post's id and text),
                // kept as it is once shown. Inline spoilers (Post.spoilerRuns) are covered until a tap on the text, for as
                // long as the page lives (rememberSaveable by the post's id). Covered, the text is neither selectable nor
                // linked, and TalkBack hears "spoiler" in place of each run.
                // not ported: PostBody's header, title, media, card, quote and actions (the Comment around draws its own)
                var shown by rememberSaveable(post.id) { mutableStateOf(false) }
                if (post.spoilerRuns.isNotEmpty() && !shown) {
                    val cover = MaterialTheme.colorScheme.onSurfaceVariant
                    val annotated = remember(post.id, post.text, post.spoilerRuns, cover) { coverSpoilers(post.text, post.spoilerRuns, cover) }
                    val spoken = remember(post.id, post.text, post.spoilerRuns) {
                        buildString {
                            var at = 0
                            post.spoilerRuns.sortedBy { it.min }.forEach { run ->
                                val start = run.min.coerceIn(at, post.text.length)
                                append(post.text, at, start).append("spoiler")
                                at = run.max.coerceIn(start, post.text.length)
                            }
                            append(post.text, at, post.text.length)
                        }
                    }
                    // A comment's text takes its own direction on the comment's width (point 85, TextDirection.kt#Content),
                    // covered or not, so a short Arabic comment sits on the right.
                    Text(
                        annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("covered_${post.id}")
                            .clickable(onClickLabel = "Show spoiler", role = Role.Button) { shown = true }
                            .clearAndSetSemantics {
                                contentDescription = spoken
                                onClick(label = "Show spoiler") { shown = true; true }
                            }
                    )
                } else {
                    val annotated = remember(post.id, post.text, post.links, linkColor) {
                        linkify(post.text, post.links, linkColor, onOpenProfile)
                    }
                    // While Find in comments is open, its words marked in the linked text (markedComment).
                    Text(
                        rememberMarkedComment(annotated, highlight, isSearchResult),
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (post.media.isNotEmpty()) {
                    MediaBlock(
                        post = post,
                        onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
                        onOpen = onOpenMedia
                    )
                }
                post.card?.let { card ->
                    LinkCardBlock(card = card, onClick = { card.url?.let(uriHandler::openUri) })
                }
                post.stats?.likes?.let { score ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            FrontrIcons.Heart,
                            contentDescription = "Score",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            compactCount(score),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                }
                }
            }
        }
    }
}

// Ported from https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/samples/src/main/java/androidx/compose/ui/text/samples/AnnotatedStringBuilderSamples.kt#AnnotatedStringBuilderSample
// (append the text, then addStyle a SpanStyle over a range of it): each run gets the [color] as its text's colour and
// as its background, so its words are one block of the theme's onSurfaceVariant.
// not ported: the sample's pushStyle and pop (the runs are known ranges, addStyle covers them after the append)
/** A comment's text with its inline spoilers covered. */
internal fun coverSpoilers(text: String, runs: List<TextRange>, color: Color): AnnotatedString =
    buildAnnotatedString {
        append(text)
        runs.forEach { run ->
            addStyle(SpanStyle(color = color, background = color), run.min.coerceIn(0, length), run.max.coerceIn(0, length))
        }
        toAnnotatedString()
    }

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalGlass.current?.headingTint ?: MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostBody(
    modifier: Modifier = Modifier,
    post: Post,
    showCounts: Boolean,
    onOpenProfile: (String) -> Unit,
    onOpenMedia: (Int) -> Unit,
    shareLink: String,
    onFind: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val downloader: MediaDownloader = koinInject()

    // The post straight on the page (point 54): it is no tap target as a whole, so no zone around it.
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        post.contextLine()?.let { ContextLine(it, icon = if (post.isPinned) FrontrIcons.Pin else null) }

        Surface(
            onClick = { onOpenProfile(post.authorHandle) },
            shape = ShapeDefaults.Large,
            // See through: this is a tap target on the zone, not a second
            // card inside the first one.
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // A marked post wears its community's letter, as on its card (point 88).
                Avatar(url = post.avatarUrl.takeUnless { post.sensitive }, name = post.authorName, size = 48.dp, sharedKey = post.id)
                Column {
                    // A name from the network takes its own direction (point 85, as PostCard's NameRow, TextDirection.kt#Content).
                    Text(
                        post.authorName.ifBlank { "r/${post.authorHandle}" },
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    post.relatedHandle?.let { author ->
                        // Its own tap target, not widened to 48 dp over the sub's name above it
                        // (ViewConfiguration.minimumTouchTargetSize, as in PostCard's NameRow).
                        val viewConfiguration = LocalViewConfiguration.current
                        val exactTouch = remember(viewConfiguration) {
                            object : ViewConfiguration by viewConfiguration {
                                override val minimumTouchTargetSize: DpSize = DpSize.Zero
                            }
                        }
                        CompositionLocalProvider(LocalViewConfiguration provides exactTouch) {
                            Row {
                                // "u/name" whole in a right-to-left layout (point 85, TextDirection.kt#Content).
                                Text(
                                    "u/$author",
                                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(ShapeDefaults.Small)
                                        .semantics { contentDescription = "Open u/$author" }
                                        .clickable(role = Role.Button) {
                                            RedditLink.userUrl(author)?.let(uriHandler::openUri)
                                        }
                                )
                                Text(
                                    // The comma is outside the clipped tap target, which cut its tail.
                                    ", ${relativeTime(post.publishedAtMillis)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // The title on its own line, full width, above the content, as in the feed card: Infinity's item_post_text.xml
        // (https://raw.githubusercontent.com/Docile-Alligator/Infinity-For-Reddit/master/app/src/main/res/layout/item_post_text.xml,
        // title_text_view_item_post_text_type, then content_text_view_item_post_text_type) and MTGA's PostBody
        // (https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/post/PostDetailScreen.kt#PostBody),
        // whose header and body are kept. The title is the first paragraph of a post's text (RedditParser.post).
        val isPost = post.id.startsWith("t3_")
        val title = if (isPost) post.text.substringBefore("\n\n").trim() else ""
        val body = if (isPost) post.text.substringAfter("\n\n", "").trim() else post.text
        // The title's and the body's first strong letter sets their direction, on the page's width (point 85, MTGA's 80):
        // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
        // not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified, valueOf, isSpecified, takeOrElse (the app needs
        // Content only; Compose resolves the rest itself). The replies are PostCards, which do the same.
        if (title.isNotBlank()) {
            SelectionContainer {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // A spoiler keeps its title; its body, media and link card wait under PostCard's ContentHider until Show, kept
        // for as long as the page lives (rememberSaveable by the post's id). Hidden, nothing of them is requested.
        // https://github.com/bluesky-social/social-app/blob/main/src/components/moderation/ContentHider.tsx#ContentHider
        // A post Reddit marks sensitive (Settings' Sensitive communities on, point 88) waits under the same pane.
        var override by rememberSaveable(post.id) { mutableStateOf(false) }
        ContentHider(
            modui = if ((post.sensitive || post.spoiler) && (body.isNotBlank() || post.media.isNotEmpty() || post.card != null)) {
                ModerationUI(listOfNotNull("Sensitive".takeIf { post.sensitive }, "Spoiler".takeIf { post.spoiler }))
            } else null,
            override = override,
            setOverride = { override = it },
            testID = "spoiler_${post.id}",
            childContainerStyle = Arrangement.spacedBy(12.dp)
        ) {
            if (body.isNotBlank()) {
                val linkColor = MaterialTheme.colorScheme.primary
                val annotated = remember(post.id, body, post.links, linkColor) {
                    linkify(body, post.links, linkColor, onOpenProfile)
                }
                SelectionContainer {
                    Text(
                        annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 27.sp,
                            textDirection = TextDirection.Content
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (post.media.isNotEmpty()) {
                MediaBlock(
                    post = post,
                    onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
                    onOpen = onOpenMedia
                )
            }

            post.card?.let { card ->
                LinkCardBlock(card = card, onClick = { card.url?.let(uriHandler::openUri) })
            }
        }

        post.quoted?.let { quote ->
            QuoteBlock(
                handle = quote.handle,
                name = quote.name,
                text = quote.text,
                onClick = { uriHandler.openUri(quote.permalink) }
            )
        }

        // One row (point 59): the feed card's StatsRow, called as it is
        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#StatsRow
        // not ported: PostBody (only its closing rows change, here in place)
        // The counts on the start side, three round actions on the end side; when the line is full the actions drop under
        // the counts, still at the end (the weighted item takes the rest of its line). The comments follow 16 dp under it.
        val url = post.permalink
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            post.stats?.takeIf { showCounts }?.let { StatsRow(it) }
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Find in comments (point 83): opens the field at the bottom of the page.
                if (onFind != null) {
                    BoldIconButton(onClick = onFind) {
                        Icon(FrontrIcons.Search, contentDescription = "Find in comments")
                    }
                }
                // Share and copy hand out the post's reddit.com address.
                BoldIconButton(onClick = { share(context, shareLink) }) {
                    Icon(FrontrIcons.Share, contentDescription = "Share")
                }
                // Straight to the Reddit app or a browser. Through the app's own link handler
                // this would land back on this screen.
                BoldIconButton(onClick = { LinkRouter.openOutside(context, url) }) {
                    Icon(FrontrIcons.Globe, contentDescription = "Open on Reddit")
                }
                BoldIconButton(onClick = { copy(context, shareLink) }) {
                    Icon(FrontrIcons.Link, contentDescription = "Copy link")
                }
            }
        }
    }
}

/**
 * Every count the source gave, spelled out, in a wrapping row. Kept as it was, restored whole from
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#StatsLine
 * The page no longer calls it (point 59); CountsDraftScreenshotTest still draws it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatsLine(stats: PostStats, showReplies: Boolean = true) {
    val formatPostStatCount = ::compactCount
    val pluralizedReplies = stats.replies?.takeIf { showReplies }?.let { pluralStringResource(R.plurals.post_replies, it, formatPostStatCount(it)) }
    val pluralizedReposts = stats.reposts?.let { pluralStringResource(R.plurals.post_reposts, it, formatPostStatCount(it)) }
    val pluralizedQuotes = stats.quotes?.let { pluralStringResource(R.plurals.post_quotes, it, formatPostStatCount(it)) }
    val pluralizedLikes = stats.likes?.let { pluralStringResource(R.plurals.post_likes, it, formatPostStatCount(it)) }
    val parts = listOfNotNull(pluralizedReplies, pluralizedReposts, pluralizedQuotes, pluralizedLikes)
    if (parts.isEmpty()) return
    FlowRow(
        Modifier.fillMaxWidth(1f),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        parts.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, softWrap = false, maxLines = 1) }
    }
}

private fun share(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
    }
    runCatching { context.startActivity(Intent.createChooser(send, null)) }
}

/** Android 13 and later confirm the copy themselves, so no toast is added. */
private fun copy(context: Context, url: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("Post link", url))
}

// Ported from Infinity's ViewPostDetailFragment.searchComment: from the comment found last (currentSearchIndex, -1 for
// none), the next one (searchNextComment) or the previous one whose text holds the query, lower cased on both sides. The
// page's lines stand for Infinity's visibleComments, folded ones included (a match opens its fold, ConversationView).
// Changed for our use: accents are folded as well (foldForSearch), and the walk wraps round at either end, so next and
// previous never stop. Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/ViewPostDetailFragment.java#searchComment
// not ported: notifyItemChanged and highlightSearchResult (Compose draws the marks from the state), mCommentsRecyclerView's
// second list (one list here)
/** The index in [visibleComments] of the comment found, -1 when none holds [query]. */
internal fun searchComment(visibleComments: List<CommentLine>, query: String, currentSearchIndex: Int, searchNextComment: Boolean): Int {
    val q = foldForSearch(query.trim())
    if (q.isEmpty()) return -1
    val holds = { i: Int -> (visibleComments[i] as? CommentLine.Reply)?.post?.text?.let { foldForSearch(it).contains(q) } == true }
    val size = visibleComments.size
    if (searchNextComment) {
        val from = currentSearchIndex.coerceIn(-1, size - 1)
        for (i in from + 1 until size) if (holds(i)) return i
        for (i in 0..from) if (holds(i)) return i
    } else {
        val from = if (currentSearchIndex < 0 || currentSearchIndex >= size) size else currentSearchIndex
        for (i in from - 1 downTo 0) if (holds(i)) return i
        for (i in size - 1 downTo from) if (holds(i)) return i
    }
    return -1
}

// Infinity's searchComment test, kept for every line: which comments hold the query, for "2 of 7". Taken from Infinity,
// AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/ViewPostDetailFragment.java#searchComment
/** The indices of the comments of [visibleComments] whose text holds [query]. */
internal fun commentMatches(visibleComments: List<CommentLine>, query: String): List<Int> {
    val q = foldForSearch(query.trim())
    if (q.isEmpty()) return emptyList()
    return visibleComments.indices.filter { i ->
        (visibleComments[i] as? CommentLine.Reply)?.post?.text?.let { foldForSearch(it).contains(q) } == true
    }
}

// Ported from MTGA's FileNameGenerator.generateFileName, its first step (StringUtils.stripAccents: the Normalizer's NFD
// form with the combining marks removed), lower cased as Infinity's searchComment compares.
// https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/core/media/FileNameGenerator.kt#generateFileName
// not ported: generateFileName's character filter, length cap and hash (a file name's, not a search's)
/** [string] lower cased and without accents. One character per character of a precomposed text. */
internal fun foldForSearch(string: String): String =
    Normalizer.normalize(string.lowercase(), Normalizer.Form.NFD).replace(COMBINING_MARKS, "")

private val COMBINING_MARKS = Regex("\\p{InCombiningDiacriticalMarks}+")

// Ported from androidx's AnnotatedStringBuilderSample (append the text, then addStyle a SpanStyle over a range of it,
// toAnnotatedString), as coverSpoilers above: every place the words are found, accents and case aside, gets the style,
// over the linked text so its links stay. Where folding changed the text's length (a text already decomposed), the
// places would not line up, so the text is left unmarked.
// https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/samples/src/main/java/androidx/compose/ui/text/samples/AnnotatedStringBuilderSamples.kt#AnnotatedStringBuilderSample
// not ported: AnnotatedStringBuilderSample (the sample's function; its steps are markedComment's), its pushStyle and pop
// (the places are known ranges, addStyle covers them after the append)
/** [text] with every place of [words] in [style]. */
internal fun markedComment(text: AnnotatedString, words: String?, style: SpanStyle): AnnotatedString {
    val q = words?.trim()?.let(::foldForSearch).orEmpty()
    if (q.isEmpty()) return text
    val folded = foldForSearch(text.text)
    if (folded.length != text.length) return text
    return buildAnnotatedString {
        append(text)
        var from = folded.indexOf(q)
        while (from >= 0) {
            addStyle(style, from, from + q.length)
            from = folded.indexOf(q, from + q.length)
        }
        toAnnotatedString()
    }
}

// The app's own marks (MarkedText's rememberMarkedText: primaryContainer behind, onPrimaryContainer text); the comment
// found now in the accent itself (primary behind, onPrimary text), as a browser's find marks the current match apart.
// https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/samples/src/main/java/androidx/compose/ui/text/samples/AnnotatedStringBuilderSamples.kt#AnnotatedStringBuilderSample
// not ported: AnnotatedStringBuilderSample (its steps are markedComment's, called here)
@Composable
private fun rememberMarkedComment(text: AnnotatedString, words: String?, isSearchResult: Boolean): AnnotatedString {
    if (words.isNullOrBlank()) return text
    val scheme = MaterialTheme.colorScheme
    val style = if (isSearchResult) SpanStyle(background = scheme.primary, color = scheme.onPrimary)
    else SpanStyle(background = scheme.primaryContainer, color = scheme.onPrimaryContainer)
    return remember(text, words, style) { markedComment(text, words, style) }
}

// The inverse of isCollapsedByParent above (Jerboa's commentNodeItem): walking up from the line at [index], each comment
// of smaller depth is one it hangs under; those folded, and the line itself when folded, are what hides it. Taken from
// Jerboa, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/comment/CommentNode.kt#commentNodeItem
// not ported: commentNodeItem (ported above as isCollapsedByParent and CommentNodeItem; here only its fold rule, walked up)
/** The ids of the folded comments to open so the line at [index] shows whole. */
internal fun foldedAround(nodes: List<CommentLine>, index: Int, isExpanded: (commentId: String) -> Boolean): List<String> {
    val folded = mutableListOf<String>()
    var depth = nodes[index].depth
    (nodes[index] as? CommentLine.Reply)?.post?.id?.takeIf { !isExpanded(it) }?.let(folded::add)
    for (node in nodes.subList(0, index).asReversed()) {
        if (depth == 0) break
        if (node.depth >= depth) continue
        depth = node.depth
        if (node is CommentLine.Reply && !isExpanded(node.post.id)) folded += node.post.id
    }
    return folded
}

/**
 * Find in comments as the page holds it: open or not, what is typed, the comment found (by id, so more comments loaded in
 * between keep it). Infinity's fragment keeps its search index in the comments' adapter (getSearchCommentIndex,
 * resetCommentSearchIndex); here in saved state, so a recreation keeps the field. Taken from Infinity, AGPL-3.0: this part
 * stays under AGPL-3.0.
 * https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/ViewPostDetailFragment.java#resetSearchCommentIndex
 * not ported: resetSearchCommentIndex (its reset is the -1 that type() starts from)
 */
@Stable
internal class FindState(
    private val visibleComments: () -> List<CommentLine>,
    searchingState: MutableState<Boolean>,
    queryState: MutableState<String>,
    searchCommentIdState: MutableState<String?>
) {
    var searching by searchingState
        private set
    var query by queryState
        private set
    var searchCommentId by searchCommentIdState
        private set
    /** Measured by FindOverlay: the frame keeps that much room at the bottom of the list. */
    var height by mutableStateOf(0.dp)

    /** What the comments mark: the words while the field is open. */
    val highlight: String? get() = query.takeIf { searching && it.isNotBlank() }
    private val currentSearchIndex: Int
        get() = searchCommentId?.let { id -> visibleComments().indexOfFirst { (it as? CommentLine.Reply)?.post?.id == id } } ?: -1
    val found: Int get() = commentMatches(visibleComments(), query).size
    val at: Int get() = commentMatches(visibleComments(), query).indexOf(currentSearchIndex)

    fun open() {
        searching = true
    }

    /** Typing: Infinity's resetSearchCommentIndex, then the first comment from the top. */
    fun type(typed: String) {
        query = typed
        searchCommentId = idAt(searchComment(visibleComments(), typed, -1, true))
    }

    fun searchComment(searchNextComment: Boolean) {
        searchCommentId = idAt(searchComment(visibleComments(), query, currentSearchIndex, searchNextComment))
    }

    /** Closing clears the words and so the marks. */
    fun close() {
        searching = false
        query = ""
        searchCommentId = null
    }

    private fun idAt(i: Int): String? = (visibleComments().getOrNull(i) as? CommentLine.Reply)?.post?.id
}

// The three values in the page's saved state, by post (rememberSaveable, as the folds above are kept).
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/ViewPostDetailFragment.java#resetSearchCommentIndex
// not ported: resetSearchCommentIndex (FindState.type resets in place)
@Composable
internal fun rememberFindState(postId: String, visibleComments: List<CommentLine>): FindState {
    val searching = rememberSaveable(postId) { mutableStateOf(false) }
    val query = rememberSaveable(postId) { mutableStateOf("") }
    val searchCommentId = rememberSaveable(postId) { mutableStateOf<String?>(null) }
    val comments by rememberUpdatedState(visibleComments)
    return remember(postId) { FindState({ comments }, searching, query, searchCommentId) }
}

/**
 * The field of Find in comments, floating at the bottom of the page over the keyboard and the navigation bar: the reader
 * kit's glass search field as Search draws it, with the count in its end ("2 of 7", "No match"), then previous, next and
 * close as round actions. One row while it fits, else the actions wrap under the field, centred.
 * Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
 * (its GlassSearchField: value, onValueChange, placeholder, trailingIcon, keyboardOptions with the Search action,
 * keyboardActions clearing the focus, focusRequester asked once).
 * not ported: SearchScreen (its list, results, hint and Clear action; Close closes the field and clears it)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FindOverlay(find: FindState, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = find.searching,
        enter = fadeIn(motionScheme.defaultEffectsSpec()) + expandVertically(motionScheme.defaultSpatialSpec(), expandFrom = Alignment.Bottom),
        exit = fadeOut(motionScheme.fastEffectsSpec()) + shrinkVertically(motionScheme.defaultSpatialSpec(), shrinkTowards = Alignment.Bottom),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(bottom = 16.dp)
            .onSizeChanged { find.height = with(density) { it.height.toDp() } }
    ) {
        val focus = LocalFocusManager.current
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
        val typed = find.query
        val found = find.found
        FlowRow(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = PageGutter),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            GlassSearchField(
                value = typed,
                onValueChange = find::type,
                placeholder = "Find in comments",
                onCard = false,
                trailingIcon = if (typed.isBlank()) null else {
                    {
                        Text(
                            if (found == 0) "No match" else "${find.at + 1} of $found",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                focusRequester = focusRequester,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FindAction(FrontrIcons.ArrowUp, "Previous match", enabled = found > 0) { find.searchComment(searchNextComment = false) }
                FindAction(FrontrIcons.ArrowDown, "Next match", enabled = found > 0) { find.searchComment(searchNextComment = true) }
                FindAction(FrontrIcons.Close, "Close find", enabled = true, onClick = find::close)
            }
        }
    }
}

// Ported from Frontr's FloatingAction, as NextCommentAction above draws it: the kit's round pane of glass floating over
// the comments, a FAB's resting elevation, the icon in the accent; disabled, the icon at Material's disabled alpha and no
// tap (no match to go to).
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/FloatingPane.kt#FloatingAction
// not ported: FloatingAction's tint parameter (always the accent)
@Composable
private fun FindAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val haptics = rememberHaptics()
    FloatingPane(shape = CircleShape, shadowElevation = ElevationTokens.Level3) {
        Box(
            Modifier
                .size(TopActionSize)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button) {
                    haptics.tick()
                    onClick()
                }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.38f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// Ported from copy above (the published PostDetailScreen's copy): a comment's whole text on the clipboard.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#copy
private fun copyText(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("Comment", text))
}
