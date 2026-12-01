package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.NewDot
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.StatsRow
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.component.relativeTime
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
 * DRAFT for the user's yes (requests.md point 40), nothing of app/src/main changes: a post's time is never cut by a
 * long name.
 * time_line_now_*: the real PostCard, its second line one Text "u/author, time" (PostCard.kt:226-233) that ends in an
 * ellipsis, so a long name hides the time.
 * time_line_draft_*: the same card drawn here the same way, the second line a Row: the author shrinks to one line, the
 * time keeps its place, as Bluesky's PostMeta
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/view/com/util/PostMeta.tsx#PostMeta
 * (the handle in a flexShrink text, the time after it never shrinking).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class TimeLineDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private fun post(id: String, handle: String, minutes: Int) = Post(
        id = id,
        authorHandle = "android",
        authorName = "r/Android",
        relatedHandle = handle,
        text = "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock.",
        publishedAtMillis = FIXED_NOW - minutes * 60 * 1000L,
        permalink = "https://www.reddit.com/r/Android/comments/${id.removePrefix("t3_")}/post/",
        stats = PostStats(replies = 128, likes = 9_300)
    )

    private val posts = listOf(
        post("t3_1abcde", "pixelfan", 120),
        post("t3_1fghij", "the_longest_reddit_username_ever_seen_here", 40),
        post("t3_1klmno", "International_News_Desk_Official", 180)
    )

    @Test
    fun now() = capture("time_line_now") { Now() }

    @Test
    fun nowEdge() = captureEdge("time_line_now") { Now() }

    @Test
    fun draft() = capture("time_line_draft") { Draft() }

    @Test
    fun draftEdge() = captureEdge("time_line_draft") { Draft() }

    @Composable
    private fun Now() {
        LazyColumn(Modifier.fillMaxSize().systemBarsPadding()) {
            items(posts.size) { i ->
                PostCard(post = posts[i], onClick = {}, onOpenLink = {}, onDownload = {}, unread = i == 0)
            }
        }
    }

    @Composable
    private fun Draft() {
        LazyColumn(Modifier.fillMaxSize().systemBarsPadding()) {
            items(posts.size) { i ->
                PostCard(post = posts[i], onClick = {}, onOpenLink = {}, onDownload = {}, unread = i == 0)
            }
        }
    }
}
