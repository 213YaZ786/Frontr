package com.frontr.app.screenshot

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.R
import com.frontr.app.di.appModule
import com.frontr.app.feature.post.StatsLine
import androidx.compose.ui.res.pluralStringResource
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.ScreenBanner
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.component.compactCount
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
 * DRAFT for the user's yes (requests.md points 33 and 34), nothing of app/src/main changes.
 * Point 34: the opened post's main card as PostDetailScreen's PostBody draws it. PostBody is private and needs the
 * downloader and the link router, so its column is COPIED here (PostBody, lines 381-518: the zone, the column's 12 dp
 * spacing, the author row with the avatar, the title, the body, the date, the counts, the buttons; the context line,
 * the media, the link card and the quote are left out, the post has none). "now" keeps the two HorizontalDivider and
 * StatsLine's one string joined by three spaces ("1 replies"); "proposed" has no divider (the counts are set apart by
 * the column's own spacing) and one item per count in a wrapping row, the number and its word kept together, the
 * word in the singular when the count is 1, as Bluesky's ThreadItemAnchor (repost/quote/like counts in a wrapping
 * row, Plural one/other) and ProfileHeaderMetrics (the number in semi bold, its word beside it, plural() one/other).
 * Pictures: counts_now, counts_proposed (replies 128, reposts 1, quotes 2, likes 9300), counts_one_now and
 * counts_one_proposed (every count 1, the last also at 200 % font and 360 dp: counts_one_proposed_edge_*).
 * Point 33: Saved media's account row and total as SavedMediaScreen.kt:109 and :153 write them, COPIED here (the
 * screen needs its view model): media_files_now ("1 files", "3 files") and media_files_proposed ("1 file", "3 files").
 * Ports:
 * https://github.com/bluesky-social/social-app/blob/main/src/screens/PostThread/components/ThreadItemAnchor.tsx#ThreadItemAnchor
 * https://github.com/bluesky-social/social-app/blob/main/src/screens/Profile/Header/Metrics.tsx#ProfileHeaderMetrics
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class CountsDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private fun opened(stats: PostStats) = Post(
        id = "t3_1abcde",
        authorHandle = "android",
        authorName = "r/Android",
        relatedHandle = "pixelfan",
        text = "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock and fixes the battery " +
            "drain some of you reported on the first one.",
        publishedAtMillis = FIXED_NOW - 2 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/",
        stats = stats
    )

    private val many = opened(PostStats(replies = 128, reposts = 1, quotes = 2, likes = 9_300))
    private val ones = opened(PostStats(replies = 1, reposts = 1, quotes = 1, likes = 1))

    @Test
    fun now() = capture("counts_now") { Screen("Post") { ThreadItemAnchor(many, proposed = false) } }

    @Test
    fun proposed() = capture("counts_proposed") { Screen("Post") { ThreadItemAnchor(many, proposed = true) } }

    @Test
    fun oneNow() = capture("counts_one_now") { Screen("Post") { ThreadItemAnchor(ones, proposed = false) } }

    @Test
    fun oneProposed() = captureBoth("counts_one_proposed") { Screen("Post") { ThreadItemAnchor(ones, proposed = true) } }

    @Test
    fun filesNow() = capture("media_files_now") { SavedMedia(proposed = false) }

    @Test
    fun filesProposed() = capture("media_files_proposed") { SavedMedia(proposed = true) }

    // The phone and tablet pictures, then the 200 % font and 360 dp ones.
    private fun captureBoth(name: String, body: @Composable () -> Unit) {
        capture(name, body = body)
        captureEdge(name, body = body)
    }

    @Composable
    private fun Screen(title: String, content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            ScreenBanner(title = title, subtitle = "r/Android")
            content()
        }
    }

    // The words of a count: one in the singular (Metrics.tsx plural(count, {one, other})).
    private fun plural(count: Int, one: String, other: String) = if (count == 1) one else other

    /** The counts Frontr has, each with its word, a count it did not get left out (StatsLine's listOfNotNull). */
    private fun formatPostStatCount(stats: PostStats, proposed: Boolean): List<Pair<String, String>> = listOfNotNull(
        stats.replies?.let { compactCount(it) to if (proposed) plural(it, "reply", "replies") else "replies" },
        stats.reposts?.let { compactCount(it) to if (proposed) plural(it, "repost", "reposts") else "reposts" },
        stats.quotes?.let { compactCount(it) to if (proposed) plural(it, "quote", "quotes") else "quotes" },
        stats.likes?.let { compactCount(it) to if (proposed) plural(it, "like", "likes") else "likes" }
    )

    // COPY of PostDetailScreen.kt PostBody's card (private), with Bluesky's ThreadItemAnchor counts in "proposed".
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ThreadItemAnchor(post: Post, proposed: Boolean) {
        ZoneSurface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            shape = ShapeDefaults.ExtraLarge
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Avatar(url = post.avatarUrl, name = post.authorName, size = 48.dp, sharedKey = post.id)
                    Column {
                        Text(post.authorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "u/${post.relatedHandle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    post.text.substringBefore("\n\n"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    post.text.substringAfter("\n\n"),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "8 November 2026, 10:00",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val stats = post.stats
                if (stats != null) {
                    if (proposed) {
                        // The app's own StatsLine.
                        StatsLine(stats)
                    } else {
                        HorizontalDivider()
                        // StatsLine as it is today.
                        Text(
                            formatPostStatCount(stats, false).joinToString("   ") { (number, word) -> "$number $word" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider()
                    }
                }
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

    // COPY of SavedMediaScreen.kt :109 (the total) and :153 (an account row), "now" as written, "proposed" in the singular.
    @Composable
    private fun SavedMedia(proposed: Boolean) {
        val context = LocalContext.current
        @Composable
        fun files(count: Int) =
            if (proposed) pluralStringResource(R.plurals.files, count, count.toString()) else "$count files"
        Screen("Saved media") {
            Text(
                files(4) + ", " + Formatter.formatShortFileSize(context, 5_400_000L),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
            )
            listOf(Triple("android", 1, 1_100_000L), Triple("grapheneos", 3, 4_300_000L)).forEach { (handle, count, bytes) ->
                ZoneSurface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("r/$handle", style = MaterialTheme.typography.titleSmall)
                            Text(
                                files(count) + ", " + Formatter.formatShortFileSize(context, bytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BoldButton(onClick = {}) { Text("Delete all") }
                    }
                }
            }
        }
    }
}
