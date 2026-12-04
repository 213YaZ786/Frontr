package com.frontr.app.feature.post

import androidx.compose.foundation.background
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
import com.frontr.app.core.link.RedditLink
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
                    shareLink = viewModel.shareLink(post)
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
    shareLink: String
) {
    FloatingFrame(
        bottom = navigationBarBottom(),
        scroll = listState,
        softEdge = false,
        top = {}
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
            shareLink = shareLink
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
    shareLink: String
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val downloader: MediaDownloader = koinInject()
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    var viewing by remember { mutableStateOf<Pair<Post, Int>?>(null) }
    val conversation = (thread as? ThreadState.Ready)?.conversation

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
                shareLink = shareLink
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
                thread.conversation.comments.forEach { line ->
                    // Answers sit in under what they answer, a few levels deep
                    // at most, so a long exchange still has room to read.
                    val depth = line.depth.coerceIn(0, MAX_INDENT)
                    when (line) {
                        is CommentLine.Reply -> item(key = "c" + line.post.id) {
                            // A comment has no page of its own in Frontr: a tap
                            // opens nothing, its name, links and pictures still do.
                            Comment(
                                post = line.post,
                                depth = depth,
                                modifier = gutter,
                                onOpenProfile = { name -> RedditLink.userUrl(name)?.let(uriHandler::openUri) },
                                onOpenMedia = { index -> viewing = line.post to index },
                                downloader = downloader
                            )
                        }
                        is CommentLine.More -> item(key = "m" + line.cursor) {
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

/**
 * A comment on the page, no card: it opens nothing. The author's icon (32 dp), "u/name," in titleSmall and the time in
 * bodyMedium on one line, the text, the score under it. A reply is set in 16 dp per depth with a 2 dp thread line
 * (outlineVariant) on its start side, drawn as AndroidX's MatchParentDividerForText does: a Row of intrinsic minimum
 * height whose divider fills it. The name's tap target, the linkified text, the media and the link card are PostBody's:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostBody
 * https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation-layout/samples/src/main/java/androidx/compose/foundation/layout/samples/IntrinsicSample.kt#MatchParentDividerForText
 * Its layout is the draft's, from Infinity's item_comment.xml (author_icon, author, content, score).
 * not ported: MatchParentDividerForText's two sample texts (the Row, the weight and the divider are taken)
 * not ported: PostBody's title, context line, quote block, full date, stats line and the action buttons (a comment has none)
 */
@Composable
private fun Comment(
    post: Post,
    depth: Int,
    onOpenProfile: (String) -> Unit,
    onOpenMedia: (Int) -> Unit,
    downloader: MediaDownloader,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val author = post.authorName.removePrefix("u/")
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = (INDENT_STEP * (depth - 1).coerceAtLeast(0)).dp, bottom = 16.dp)
            .height(IntrinsicSize.Min)
    ) {
        if (depth > 0) {
            Box(
                Modifier.width(2.dp).fillMaxHeight().clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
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
                        Text(
                            post.authorName,
                            style = MaterialTheme.typography.titleSmall,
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
                            // The comma is drawn outside the name's clipped tap target, which cut its tail.
                            ", ${relativeTime(post.publishedAtMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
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
                    Text(
                        annotated,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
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
                    SelectionContainer {
                        Text(annotated, style = MaterialTheme.typography.bodyLarge)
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
        color = MaterialTheme.colorScheme.primary,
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
    shareLink: String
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
                Avatar(url = post.avatarUrl, name = post.authorName, size = 48.dp, sharedKey = post.id)
                Column {
                    Text(
                        post.authorName.ifBlank { "r/${post.authorHandle}" },
                        style = MaterialTheme.typography.titleMedium,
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
                                Text(
                                    "u/$author",
                                    style = MaterialTheme.typography.bodyMedium,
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
        if (title.isNotBlank()) {
            SelectionContainer {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        }

        // A spoiler keeps its title; its body, media and link card wait under PostCard's ContentHider until Show, kept
        // for as long as the page lives (rememberSaveable by the post's id). Hidden, nothing of them is requested.
        // https://github.com/bluesky-social/social-app/blob/main/src/components/moderation/ContentHider.tsx#ContentHider
        var override by rememberSaveable(post.id) { mutableStateOf(false) }
        ContentHider(
            modui = if (post.spoiler && (body.isNotBlank() || post.media.isNotEmpty() || post.card != null)) ModerationUI(listOf("Spoiler")) else null,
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
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp)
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
