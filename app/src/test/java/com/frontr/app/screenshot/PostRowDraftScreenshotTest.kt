package com.frontr.app.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.BoldIconButton
import com.frontr.app.ui.component.LoadingMark
import com.frontr.app.ui.component.PageGutter
import com.frontr.app.ui.component.compactCount
import com.frontr.app.ui.component.relativeTime
import com.frontr.app.ui.component.statusBarTop
import com.frontr.app.ui.icon.FrontrIcons
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT (requests.md point 59), nothing of app/src/main changes: the post's page with its counts and actions in ONE row
 * under the post, as Infinity's item_post_detail_text.xml (bottom_constraint_layout_item_post_detail_text: the counts and
 * the actions on one line under the text; idea only, AGPL) and Reddit's own app. Header, title and text as today; no full
 * date; the row is a FlowRow: the post's counts on the start side exactly as the feed card's StatsRow (comment icon and
 * count, heart and count, drawn on the page, no zone), three round glass icon actions on the end side (Share, Open on
 * Reddit, Copy link), which wrap under the counts, aligned to the end, at 200 % text. No "N comments" heading: the comments
 * start 16 dp under the row; "No comments yet" one centred line in titleMedium where the comments would be; loading: the
 * mark and "Loading comments" centred there.
 * Pictures: post_row_draft_comments, post_row_draft_none (the post carries 0 comments) and post_row_draft_loading, each
 * with its _edge_ pictures.
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#StatsRow
 * The page and its comments are the point 54 draft's (PostPageDraftScreenshotTest); the header, title and text are
 * PostBody's of
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostBody
 * not ported: Stat's replies/reposts/likes beyond the draft's two counts (the post has no reposts), the real share, open and
 * copy actions (the buttons only)
 */
@OptIn(ExperimentalLayoutApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostRowDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val post = DraftPosts[0]

    // The "none" page's post carries 0 comments, so its counts agree with the line where the comments would be.
    private val postWithoutComments = post.copy(stats = PostStats(replies = 0, likes = 9_300))

    // A comment has no title, no sub: its author is the name, only the time sits under it.
    private fun comment(id: String, author: String, text: String, hoursAgo: Int, likes: Int) = Post(
        id = id,
        authorHandle = author,
        authorName = "u/$author",
        text = text,
        publishedAtMillis = FIXED_NOW - hoursAgo * 60 * 60 * 1000L,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/$id/",
        kind = PostKind.REPLY,
        stats = PostStats(likes = likes)
    )

    private val comments = listOf(
        comment("t1_c1", "strcat", "The clock is the first thing I noticed, and the battery drain is gone.", 1, 57) to 0,
        comment("t1_c2", "pixelfan", "Same here. Did the gesture bar change as well?", 1, 12) to 1,
        comment("t1_c3", "maintainer", "Release notes are linked in the sticky post.", 2, 31) to 0
    )

    @Test
    fun withComments() = capture("post_row_draft_comments") { Page(Mode.Comments) }

    @Test
    fun none() = capture("post_row_draft_none") { Page(Mode.None) }

    @Test
    fun loading() = capture("post_row_draft_loading") { Page(Mode.Loading) }

    @Test
    fun withCommentsEdge() = captureEdge("post_row_draft_comments") { Page(Mode.Comments) }

    @Test
    fun noneEdge() = captureEdge("post_row_draft_none") { Page(Mode.None) }

    @Test
    fun loadingEdge() = captureEdge("post_row_draft_loading") { Page(Mode.Loading) }

    private enum class Mode { Comments, None, Loading }

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
    @Composable
    private fun Page(mode: Mode) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PageGutter + LocalReadableInset.current,
                end = PageGutter + LocalReadableInset.current,
                top = statusBarTop() + PageGutter,
                bottom = 24.dp
            )
        ) {
            item(key = "main") { PostOnPage(if (mode == Mode.None) postWithoutComments else post) }
            when (mode) {
                Mode.Comments -> comments.forEach { (item, depth) ->
                    item(key = item.id) { Comment(item, depth) }
                }
                Mode.Loading -> item(key = "loading") {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Still: a test waiting for idle does not wait for the running mark.
                        LoadingMark(size = 32.dp, running = false, progress = 0.4f)
                        Text("Loading comments", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Mode.None -> item(key = "none") {
                    Text(
                        "No comments yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    )
                }
            }
        }
    }

    // A comment opens nothing, so it has no card: its indentation bar on the start side, the author's icon and name, the
    // text, the score, as Infinity's item_comment.xml (idea only): 16 dp per depth, a 2 dp rounded thread line.
    // https://raw.githubusercontent.com/Docile-Alligator/Infinity-For-Reddit/master/app/src/main/res/layout/item_comment.xml
    @Composable
    private fun Comment(item: Post, depth: Int) {
        val author = item.authorName
        Row(
            Modifier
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
                Avatar(url = null, name = author.removePrefix("u/"), size = 32.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$author,",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            " ${relativeTime(item.publishedAtMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(item.text, style = MaterialTheme.typography.bodyLarge)
                    item.stats?.let {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(FrontrIcons.Heart, contentDescription = "Score", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${it.likes}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // PostBody's column without its zone: the header, the title, the text, then the one row (no date line).
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostBody
    @Composable
    private fun PostOnPage(shown: Post) {
        val title = shown.text.substringBefore("\n\n").trim()
        val body = shown.text.substringAfter("\n\n", "").trim()
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(url = null, name = shown.authorName, size = 48.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        shown.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "u/${shown.relatedHandle}, 2h",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp))
            // The counts on the start side, the actions on the end side; when the line is full the actions drop under the
            // counts, still at the end (the weighted item takes the rest of its line and lays its icons at the end).
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                shown.stats?.let { StatsRow(it) }
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoldIconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
                        Icon(FrontrIcons.Share, contentDescription = "Share")
                    }
                    BoldIconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
                        Icon(FrontrIcons.Globe, contentDescription = "Open on Reddit")
                    }
                    BoldIconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
                        Icon(LinkIcon, contentDescription = "Copy link")
                    }
                }
            }
        }
    }

    // The feed card's counts, as they are drawn there.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#StatsRow
    @Composable
    private fun StatsRow(stats: PostStats) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(top = 2.dp)) {
            stats.replies?.let { Stat(FrontrIcons.Comment, it) }
            stats.reposts?.let { Stat(FrontrIcons.Repost, it) }
            stats.likes?.let { Stat(FrontrIcons.Heart, it) }
        }
    }

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#Stat
    @Composable
    private fun Stat(icon: ImageVector, value: Int) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(compactCount(value), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    // Material Symbols Rounded "link", a vector file read as it is written (viewport 960, path white; Icon tints it).
    // https://github.com/google/material-design-icons/blob/master/symbols/android/link/materialsymbolsrounded/link_24px.xml
    private val LinkIcon: ImageVector by lazy {
        val pathData = "M280,680Q197,680 138.5,621.5Q80,563 80,480Q80,397 138.5,338.5Q197,280 280,280L400,280Q417,280 428.5,291.5" +
            "Q440,303 440,320Q440,337 428.5,348.5Q417,360 400,360L280,360Q230,360 195,395Q160,430 160,480Q160,530 195,565" +
            "Q230,600 280,600L400,600Q417,600 428.5,611.5Q440,623 440,640Q440,657 428.5,668.5Q417,680 400,680L280,680Z" +
            "M360,520Q343,520 331.5,508.5Q320,497 320,480Q320,463 331.5,451.5Q343,440 360,440L600,440Q617,440 628.5,451.5" +
            "Q640,463 640,480Q640,497 628.5,508.5Q617,520 600,520L360,520Z" +
            "M560,680Q543,680 531.5,668.5Q520,657 520,640Q520,623 531.5,611.5Q543,600 560,600L680,600Q730,600 765,565" +
            "Q800,530 800,480Q800,430 765,395Q730,360 680,360L560,360Q543,360 531.5,348.5Q520,337 520,320Q520,303 531.5,291.5" +
            "Q543,280 560,280L680,280Q763,280 821.5,338.5Q880,397 880,480Q880,563 821.5,621.5Q763,680 680,680L560,680Z"
        ImageVector.Builder("Link", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f).apply {
            addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
        }.build()
    }
}

// The indent of a reply: 16 dp per depth.
private const val INDENT_STEP = 16
