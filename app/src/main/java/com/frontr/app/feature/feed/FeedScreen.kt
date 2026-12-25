package com.frontr.app.feature.feed

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.frontr.app.MainActivity
import com.frontr.app.R
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.frontr.app.ui.component.ZoneAlertDialog
import com.frontr.app.ui.component.QuietButton
import androidx.compose.ui.graphics.Color
import com.frontr.app.ui.component.RejectOnFailure
import com.frontr.app.ui.component.rememberHaptics
import com.frontr.app.ui.component.LoadingMark
import com.frontr.app.ui.component.EmptyZone
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.frontr.app.ui.component.BoldButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.frontr.app.ui.component.ButtonGap
import com.frontr.app.ui.component.PageGutter
import com.frontr.app.ui.component.mediaGridColumns
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.frontr.app.core.link.RedditLink
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.core.media.MediaDownloader
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.feature.media.MediaViewer
import com.frontr.app.ui.component.ErrorPanel
import com.frontr.app.ui.component.LocalDockPadding
import com.frontr.app.ui.component.LocalInlinePlaying
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.MutedPost
import com.frontr.app.data.mute.MutedWordStore
import com.frontr.app.data.read.ReadMarks
import com.frontr.app.ui.component.PullRevealBox
import com.frontr.app.ui.component.rememberInlineTarget
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * One sub: a profile header (ProfileHeader.kt), then its posts.
 *
 * The header is always there, even before anything loaded, so you can follow
 * a sub whose feed is momentarily unreachable. No bar: the pull down
 * refreshes, back is the system's.
 *
 * Port: https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/feed/FeedScreen.kt#FeedScreen
 * not ported: loadHead, keepPaging, fillGapsShown (MTGA's Nitter source handling; Frontr reads one source per sub)
 * not ported: onOpenDiagnostics, ChallengePill and solvableChallenge, viewModel.verify (X's browser check, not Reddit's)
 * not ported: FeedRepository.total, instances, archives (X sources: no count, the ring runs on its own)
 * not ported: VerifiedType on the header (X only), originalAvatar and bannerFull (X's picture sizes)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    handle: String,
    onBack: () -> Unit,
    onOpenPost: (Post) -> Unit,
    onOpenFeed: (String) -> Unit,
    /** Search in this community alone, given its name in Reddit's spelling. */
    onOpenSearch: (String) -> Unit = {},
    viewModel: FeedViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val haptics = rememberHaptics()
    val motion = MaterialTheme.motionScheme
    var confirmUnfollow by remember { mutableStateOf(false) }
    if (confirmUnfollow) {
        ConfirmUnfollow(
            title = "Unfollow?",
            onDismissRequest = { confirmUnfollow = false },
            onUnfollow = {
                confirmUnfollow = false
                viewModel.toggleFollow()
            }
        )
    }
    RejectOnFailure(state.error)
    val followed by viewModel.followed.collectAsState()
    val isFollowing = followed.any { it.handle.equals(handle, ignoreCase = true) }
    val uriHandler = LocalUriHandler.current
    val downloader: MediaDownloader = koinInject()
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    val mutedWords by koinInject<MutedWordStore>().items.collectAsState()
    var revealed by remember { mutableStateOf(setOf<String>()) }
    // The posts Home has seen go by, dimmed here too (point 82); unknown until the file is read.
    val readMarks: ReadMarks = koinInject()
    val readIds by readMarks.read.collectAsState()
    val marksReady by readMarks.readyState.collectAsState()
    val listState = rememberLazyListState()
    // Post id, attachments, start index. The id is what lets the viewer find
    // a saved copy, and it is empty for the avatar, which belongs to no post.
    var viewing by remember { mutableStateOf<Triple<String, List<MediaItem>, Int>?>(null) }
    // Posts or Media, for as long as the page is open.
    var showMedia by rememberSaveable { mutableStateOf(false) }

    // A user's page (RedditLink.userKey) is this screen on the user's key: u/ handle, no Follow, comments among the posts.
    val user = RedditLink.userOfKey(handle)
    val feed = state.feed
    val name = feed?.displayName?.takeIf { it.isNotBlank() && it != handle }
    // Add to home screen (point 83), offered only where the launcher can pin (Infinity's ShortcutManager through
    // androidx's ShortcutManagerCompat), with Reddit's spelling of the community's name when the page gave it.
    // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/subreddit/shortcut/ShortcutManager.java#requestPinShortcut
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canPin = remember(context) { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }
    val subreddit = feed?.displayName?.removePrefix("r/")?.takeIf { it.equals(handle, ignoreCase = true) } ?: handle

    viewing?.let { (postId, media, index) ->
        MediaViewer(
            postId = postId,
            media = media,
            startIndex = index,
            // The viewer holds the post's id only (empty for the avatar, which
            // belongs to no post): its address is looked up in the feed.
            onDownload = {
                downloader.download(it, handle, feed?.posts?.firstOrNull { post -> post.id == postId }?.permalink)
            },
            onDismiss = { viewing = null },
            // From the grid the post itself is not on screen, so the viewer leads to it, as Saved media does.
            onOpenPost = feed?.posts?.firstOrNull { it.id == postId }?.takeIf { showMedia }?.let { post ->
                {
                    viewing = null
                    onOpenPost(post)
                }
            }
        )
    }

    LaunchedEffect(handle) { viewModel.load(handle) }

    val shown = feed?.posts.orEmpty()
    val canMore = state.canLoadMore
    val pagingFailed = state.pagingFailed
    val loadingMore = state.loadingMore
    val medias = remember(shown, mutedWords, revealed, settings.showSensitive) {
        mediaItemsFromChains(shown, mutedWords, revealed, settings.showSensitive)
    }
    val columns = mediaGridColumns(
        with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } - LocalReadableInset.current * 2
    )

    // In the grid the end is counted in its rows. A page that brings no media does not ask for the next one by itself:
    // a community of words alone would be read to its end for an empty grid. The footer's button goes on.
    val rows = if (showMedia) (medias.size + columns - 1) / columns else shown.size
    val shouldLoadMore by remember(rows) {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            rows > 0 && last >= rows - 5
        }
    }
    LaunchedEffect(shouldLoadMore, canMore, pagingFailed, showMedia, medias.size.takeIf { showMedia }) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    // A community its page data marks sensitive: its page says so and nothing else, no header, no post, no Follow.
    // Already followed, its one action is Unfollow, else the reader could never drop it. With Settings' Sensitive
    // communities on (point 88) its page is drawn as any other, each marked post under its pane.
    if (feed?.sensitive == true && !settings.showSensitive) {
        SensitiveCommunity(isFollowing = isFollowing, onAction = { confirmUnfollow = true }, modifier = Modifier.fillMaxSize())
        return
    }

    // No bar on a sub: back is the system's, refresh is the pull down. [onBack] stays for the navigation host.
    Scaffold(
        // The page's ground is painted under the whole app, see MainActivity.
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
        val direction = LocalLayoutDirection.current
        val readable = LocalReadableInset.current
        val inline = rememberInlineTarget(
            listState = listState,
            posts = shown,
            keyOf = { it.id },
            paused = viewing != null || showMedia
        )
        // Every load (the first one, a retry, the pull) shows the app's mark falling over the list, nothing counted.
        // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/feed/FeedScreen.kt#FeedScreen
        // not ported: MTGA's ChallengePill (X only)
        PullRevealBox(
            isRefreshing = state.loading,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize()
        ) {
        CompositionLocalProvider(LocalInlinePlaying provides inline) {
        LazyColumn(
            state = listState,
            // The header starts at the window's top, its banner under the status bar, so the top inset is not padded.
            // The readable inset is on the rows, not the list, so a drag in the margins of a wide window scrolls too
            // and the banner stays edge to edge.
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(direction),
                end = padding.calculateEndPadding(direction),
                bottom = LocalDockPadding.current + padding.calculateBottomPadding()
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "header") {
                ProfileHeader(
                    handle = user ?: handle,
                    isUser = user != null,
                    name = name,
                    feed = feed,
                    isFollowing = isFollowing,
                    onToggleFollow = {
                        // Following answers at once; unfollowing asks first, a stray
                        // tap on "Following" must not drop a sub.
                        if (isFollowing) {
                            confirmUnfollow = true
                        } else {
                            haptics.done()
                            viewModel.toggleFollow()
                        }
                    },
                    onOpenAvatar = { small ->
                        viewing = Triple(
                            "",
                            listOf(
                                MediaItem(
                                    previewUrl = small,
                                    downloadUrl = small,
                                    type = MediaType.PHOTO
                                )
                            ),
                            0
                        )
                    },
                    // The viewer gets the banner as Reddit serves it.
                    onOpenBanner = { small ->
                        viewing = Triple(
                            "",
                            listOf(
                                MediaItem(
                                    previewUrl = small,
                                    downloadUrl = small,
                                    type = MediaType.PHOTO
                                )
                            ),
                            0
                        )
                    },
                    onAddToHome = if (user == null && canPin) {
                        { scope.launch { requestPinShortcut(context, subreddit, communityIcon(context, feed?.avatarUrl)) } }
                    } else null,
                    onOpenSearch = { onOpenSearch(subreddit) }
                )
            }

            // The failure as the empty state is drawn: with no post under it, in the middle of the room under the header
            // (EmptyZone's fillParentMaxHeight below); above posts, a block under the header.
            state.error?.let {
                item(key = "error") {
                    ErrorPanel(
                        modifier = (if (shown.isEmpty()) Modifier.fillParentMaxHeight(0.5f) else Modifier)
                            .padding(horizontal = readable).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()),
                        error = it,
                        onRetry = viewModel::refresh
                    )
                }
            }

            // The list's own 96 dp mark is gone: the pull's ring above the header shows the load.
            // A sub without posts says so, one title and one instruction (requests.md point 42), under its header.
            if (shown.isEmpty()) {
                if (!state.loading && state.error == null) item(key = "empty") {
                    EmptyZone(
                        title = if (user != null) "No posts or comments yet" else "No posts yet",
                        message = if (user != null) "" else "Pull down to refresh",
                        modifier = Modifier.fillParentMaxHeight(0.5f).padding(horizontal = readable).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                    )
                }
                return@LazyColumn
            }

            // A community's page alone, Popular's too: a user's own holds comments among the posts.
            if (user == null) item(key = "views") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = readable + PageGutter).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGap, Alignment.CenterHorizontally)
                ) {
                    listOf("Posts" to false, "Media" to true).forEach { (label, media) ->
                        BoldButton(onClick = { showMedia = media }, filled = showMedia == media) {
                            Text(label, Modifier.semantics { selected = showMedia == media })
                        }
                    }
                }
            }

            if (showMedia) mediaGrid(medias, columns, emptyMessage = "No media yet", padding = PaddingValues(horizontal = readable)) { item ->
                AccountMediaTile(
                    item,
                    onOpenPost = { onOpenPost(item.post) },
                    onTap = { viewing = Triple(item.post.id, item.post.media, item.mediaIndex) }
                )
            }

            if (!showMedia) items(shown, key = { it.id }) { post ->
                val row = Modifier.padding(horizontal = readable).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                MutedPost(post, mutedWords, revealed, onReveal = { revealed = revealed + it }, modifier = row) {
                    if (post.kind == PostKind.REPLY) {
                        CommentCard(post, onClick = { onOpenPost(post) }, modifier = row)
                    } else {
                        PostCard(
                            post = post,
                            read = marksReady && post.id in readIds,
                            onClick = { onOpenPost(post) },
                            onOpenProfile = onOpenFeed.takeIf { !post.authorHandle.equals(handle, ignoreCase = true) },
                            // The user's own page does not open itself again.
                            onOpenUser = { name -> if (!name.equals(user, ignoreCase = true)) RedditLink.userUrl(name)?.let(uriHandler::openUri) },
                            onOpenLink = { uriHandler.openUri(it) },
                            onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
                            showStats = settings.showCounts,
                            onOpenMedia = { index -> viewing = Triple(post.id, post.media, index) },
                            modifier = row
                        )
                    }
                }
            }

            item(key = "footer") {
                // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#FeedScreen
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
                // The footer's states (mark, button, text) cross through nothing, as the draft shows (no Crossfade: it makes the
                // height jump): animateContentSize is the one animator of the height, so AnimatedContent's own size change snaps.
                // not ported: FeedScreen (the screen is this file's own, only the footer is taken)
                // not ported: simpleAnimatedContentSample (the sample's function; its AnimatedContent is used here, inline)
                // not ported: foo, bar, baz (the sample's own demo functions)
                // The fades read the theme's expressive effects springs (Suite U19, 2026-12-03).
                // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                val motionScheme = MaterialTheme.motionScheme
                val footer = when {
                    loadingMore -> FeedFooter.Loading
                    canMore -> if (pagingFailed) FeedFooter.Retry else FeedFooter.More
                    else -> FeedFooter.End
                }
                Box(
                    modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                        .fillMaxWidth().padding(horizontal = readable).animateContentSize(motion.defaultSpatialSpec()).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = footer,
                        transitionSpec = {
                            (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                                .using(SizeTransform(clip = false) { _, _ -> snap() })
                        },
                        label = "feedFooter"
                    ) { shown ->
                        when (shown) {
                            FeedFooter.Loading -> LoadingMark(size = 28.dp)
                            FeedFooter.Retry, FeedFooter.More -> BoldButton(onClick = { viewModel.loadMore(manual = true) }) {
                                Text(if (shown == FeedFooter.Retry) "Try again" else "Load older posts")
                            }
                            // The end of a list says nothing (requests.md point 42).
                            FeedFooter.End -> Spacer(Modifier.height(0.dp))
                        }
                    }
                }
            }
        }
        }
        }
        }
    }
}

// Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/EmptyZone.kt#EmptyZone
// (its title, message, actionLabel and onAction, as this screen's empty states draw it), for a blur with noOverride as
// https://github.com/bluesky-social/social-app/blob/main/src/components/moderation/ContentHider.tsx#ContentHider has
// it: the label alone, no Show. Its one action, for a community already followed, is Unfollow (the screen's dialog).
// not ported: EmptyZone's icon and iconShape (a title alone)
// not ported: ContentHider (its pane, override, labelName, ModerationDetailsDialog and "Learn more": nothing to show,
// explain or open), ignoreMute and isJustAMute (muted words fold a post in FoldedPost)
/** What the page of a community Reddit marks sensitive shows: one centred line, and Unfollow when it is followed. */
@Composable
internal fun SensitiveCommunity(isFollowing: Boolean, onAction: () -> Unit, modifier: Modifier = Modifier) {
    EmptyZone(
        title = "This community is marked sensitive",
        message = "",
        actionLabel = if (isFollowing) "Unfollow" else null,
        onAction = if (isFollowing) onAction else null,
        modifier = modifier
    )
}

/**
 * The question asked before a community is dropped, on its page and from a row's long press in Subreddits: FeedScreen's
 * own dialog, moved out unchanged with its [title].
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
 * not ported: FeedScreen (in app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen)
 */
@Composable
internal fun ConfirmUnfollow(title: String, onDismissRequest: () -> Unit, onUnfollow: () -> Unit) {
    val haptics = rememberHaptics()
    ZoneAlertDialog(
        onDismissRequest = onDismissRequest,
        // Drops touches while another app's window covers the dialog (filterTouchesWhenObscured, the kit's ZoneDialog).
        refuseObscuredTaps = true,
        title = { Text(title) },
        confirmButton = {
            QuietButton(onClick = {
                haptics.done()
                onUnfollow()
            }) { Text("Unfollow") }
        },
        dismissButton = { QuietButton(onClick = onDismissRequest) { Text("Cancel") } }
    )
}

// Ported from Infinity's subreddit/shortcut/ShortcutManager.getInfo: the shortcut's intent to the app's own activity, its
// package set, a new task, the id "<package>.shortcut.<subreddit>", the label "r/<subreddit>", always badged with the
// app's icon. Changed for Frontr: the intent is an explicit VIEW of the community's reddit.com address (RedditLink.subUrl),
// so it goes through the app's link handling (LinkRouter.offer) and only opens that community's page; the icon is handed
// in (communityIcon). Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/subreddit/shortcut/ShortcutManager.java#requestPinShortcut
// not ported: ViewSubredditDetailActivity's EXTRA_SUBREDDIT_NAME_KEY and ACTION_MAIN (the address carries the community)
/** The pinned shortcut of [subreddit]: its name, [icon], and a VIEW of its page in Frontr. */
internal fun getInfo(context: Context, subreddit: String, icon: IconCompat): ShortcutInfoCompat {
    val shortcut = Intent(Intent.ACTION_VIEW, Uri.parse(RedditLink.subUrl(subreddit)), context, MainActivity::class.java)
    shortcut.setPackage(context.packageName)
    shortcut.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val shortcutId = context.packageName + ".shortcut." + subreddit
    val subredditName = "r/$subreddit"
    return ShortcutInfoCompat.Builder(context, shortcutId)
        .setIntent(shortcut)
        .setShortLabel(subredditName)
        .setAlwaysBadged()
        .setIcon(icon)
        .build()
}

// Ported from Infinity's ShortcutManager.requestPinShortcut, which hands the shortcut to androidx's
// ShortcutManagerCompat.requestPinShortcut with no callback; asked only where isRequestPinShortcutSupported is true, so
// the launcher shows its own confirmation. Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/subreddit/shortcut/ShortcutManager.java#requestPinShortcut
// https://github.com/androidx/androidx/blob/androidx-main/core/core/src/main/java/androidx/core/content/pm/ShortcutManagerCompat.java#requestPinShortcut
// androidx's own class is called as it is, not copied; of it:
// not ported: requestPinShortcut (called, androidx's own)
// not ported: isRequestPinShortcutSupported (called, androidx's own)
// not ported: getIconMaxWidth (called by communityIcon, androidx's own)
// not ported: ShortcutManagerCompat (its private constructor)
// not ported: addDynamicShortcuts (no dynamic shortcut, only a pinned one the reader asks for)
// not ported: pushDynamicShortcut (no dynamic shortcut)
// not ported: setDynamicShortcuts (no dynamic shortcut)
// not ported: getDynamicShortcuts (no dynamic shortcut)
// not ported: removeDynamicShortcuts (no dynamic shortcut)
// not ported: removeAllDynamicShortcuts (no dynamic shortcut)
// not ported: removeLongLivedShortcuts (no long lived shortcut)
// not ported: removeShortcutsExcludedFromSurface (no shortcut is excluded)
// not ported: getShortcuts (the app never lists its shortcuts)
// not ported: updateShortcuts (a pinned community is never updated by the app)
// not ported: reportShortcutUsed (no usage is reported)
// not ported: disableShortcuts (a pinned community stays until the reader removes it)
// not ported: enableShortcuts (nothing is disabled)
// not ported: createShortcutResultIntent (no ACTION_CREATE_SHORTCUT activity)
// not ported: getMaxShortcutCountPerActivity (no dynamic shortcut)
// not ported: isRateLimitingActive (pinning is not rate limited)
// not ported: getIconMaxHeight (the icon is square, its width is enough)
// not ported: getIconDimensionInternal (API 24 and earlier, under the app's minSdk)
// not ported: convertUriIconToBitmapIcon (no icon by address: the bitmap is decoded in the isolated process first)
// not ported: convertUriIconsToBitmapIcons (no icon by address)
// not ported: getShortcutInfoSaverInstance (no saver of shortcuts)
// not ported: setShortcutInfoCompatSaver (no saver of shortcuts)
// not ported: getShortcutInfoListeners (no listener)
// not ported: getShortcutInfoChangeListeners (no listener)
// not ported: setShortcutInfoChangeListeners (no listener)
// not ported: getShortcutInfoWithLowestRank (no ranks)
// not ported: getShortcutInfoCompatWithLowestRank (no ranks)
// not ported: onReceive (the legacy broadcast of API 25 and earlier, under the app's minSdk)
/** Asks the launcher to pin [subreddit]; false when it cannot. */
internal fun requestPinShortcut(context: Context, subreddit: String, icon: IconCompat): Boolean {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
    return ShortcutManagerCompat.requestPinShortcut(context, getInfo(context, subreddit, icon), null)
}

// The shortcut's icon: Infinity loads the community's icon as a bitmap (Glide) and hands it to getInfo; here it is the
// app's image loader, whose every picture goes through the isolated decoder (SafeCoilDecoder), at the launcher's icon size
// (ShortcutManagerCompat.getIconMaxWidth), made an adaptive bitmap as getIconMaxWidth's note says: the visible size times
// 1 + 2 * AdaptiveIconDrawable.getExtraInsetFraction(), the picture in its middle. No icon, or none decoded: the app's own
// mark. Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/subreddit/shortcut/ShortcutManager.java#requestPinShortcut
// not ported: Glide's request (Coil's, through the isolated decoder)
/** The community's icon at [url] as an adaptive icon, else the app's own. */
internal suspend fun communityIcon(context: Context, url: String?): IconCompat {
    val visible = ShortcutManagerCompat.getIconMaxWidth(context)
    val icon = url?.let {
        runCatching {
            val request = ImageRequest.Builder(context).data(it).size(visible).allowHardware(false).build()
            (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    } ?: return IconCompat.createWithResource(context, R.mipmap.ic_launcher)
    val size = (visible * (1 + 2 * AdaptiveIconDrawable.getExtraInsetFraction())).roundToInt()
    val inset = (size - visible) / 2
    val adaptive = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    Canvas(adaptive).drawBitmap(icon, null, Rect(inset, inset, inset + visible, inset + visible), Paint(Paint.FILTER_BITMAP_FLAG))
    return IconCompat.createWithAdaptiveBitmap(adaptive)
}

// The footer's states, as LinkedOut's FeedScreen footer (its FeedFooter enum, local to that file).
// https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#FeedScreen
private enum class FeedFooter { Loading, Retry, More, End }
