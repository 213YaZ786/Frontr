package com.frontr.app.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import com.frontr.app.ui.component.relativeTime
import com.frontr.app.ui.icon.FrontrIcons
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.LoadingMark
import com.frontr.app.ui.component.PageGutter
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.statusBarTop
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
 * DRAFT (requests.md), nothing of app/src/main changes: a post's own page as PostDetailScreen draws it today, with no top
 * capsule and the post straight on the page. The post starts under the status bar at the page gutter, not in a card: the
 * sub's avatar and name with "u/pixelfan, 2h" under it, the title (titleLarge), the text (bodyLarge) and today's actions
 * row; then one centred heading, "128 comments" in titleMedium bold, then the comments as the screen draws them
 * (PostCard, answers indented 14 dp a level): two top-level comments and one reply.
 * Pictures: post_page_draft_comments, post_page_draft_none (the heading "No comments yet", nothing after it) and
 * post_page_draft_loading (the heading, then the mark centred), each with its _edge_ pictures.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
 * PostBody and ConversationView are private there: a copy of the post's header, title, text and actions on the page, and of
 * ReplyCard (PostCard with the indent) over fixed data.
 * not ported: the media viewer, the context line, the quote and link blocks, the full date and StatsLine (today's page
 * draws them; the draft's post has none), "Earlier in the conversation" and "Thread" labels, MoreComments, the failed state,
 * share and copy (the buttons only)
 */
@OptIn(ExperimentalLayoutApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostPageDraftScreenshotTest : ScreenshotBase() {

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
    fun withComments() = capture("post_page_draft_comments") { Page(Mode.Comments) }

    @Test
    fun none() = capture("post_page_draft_none") { Page(Mode.None) }

    @Test
    fun loading() = capture("post_page_draft_loading") { Page(Mode.Loading) }

    @Test
    fun withCommentsEdge() = captureEdge("post_page_draft_comments") { Page(Mode.Comments) }

    @Test
    fun noneEdge() = captureEdge("post_page_draft_none") { Page(Mode.None) }

    @Test
    fun loadingEdge() = captureEdge("post_page_draft_loading") { Page(Mode.Loading) }

    private enum class Mode { Comments, None, Loading }

    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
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
            item(key = "main") { PostOnPage() }
            item(key = "heading") {
                Text(
                    if (mode == Mode.None) "No comments yet" else "128 comments",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                )
            }
            when (mode) {
                Mode.Comments -> comments.forEach { (item, depth) ->
                    item(key = item.id) { Comment(item, depth) }
                }
                Mode.Loading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        // Still: a test waiting for idle does not wait for the running mark.
                        LoadingMark(size = 32.dp, running = false, progress = 0.4f)
                    }
                }
                Mode.None -> Unit
            }
        }
    }

    // A comment opens nothing, so it has no card: drawn on the page, its indentation bar on the start side, the author's
    // icon and name, the text, the score, as Infinity's item_comment.xml (CommentIndentationView, author_icon, author, content,
    // score): a reply is set in 16 dp per depth, a 2 dp rounded thread line (outlineVariant) on the start side of its indent.
    // https://raw.githubusercontent.com/Docile-Alligator/Infinity-For-Reddit/master/app/src/main/res/layout/item_comment.xml
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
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

    // PostBody's column without its ZoneSurface: the header, the title, the text, the actions row.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostBody
    @Composable
    private fun PostOnPage() {
        val title = post.text.substringBefore("\n\n").trim()
        val body = post.text.substringAfter("\n\n", "").trim()
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(url = null, name = post.authorName, size = 48.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        post.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "u/${post.relatedHandle}, 2h",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoldButton(onClick = {}, filled = true) { Text("Open on Reddit") }
                BoldButton(onClick = {}) { Text("Share") }
                BoldButton(onClick = {}) { Text("Copy link") }
            }
        }
    }
}

// The indent of a reply: 16 dp per depth.
private const val INDENT_STEP = 16
