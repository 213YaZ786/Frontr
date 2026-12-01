package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.ZoneSurface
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
 * DRAFT for the user's yes (requests.md point 43), nothing of app/src/main changes: no text under 14 sp. The type scale
 * is Material 3's (Typography.kt#Typography) as Frontr's FrontrTypography sets it, with the proposed change made inside
 * the test by Typography.copy: bodySmall takes bodyMedium's size and line height, labelSmall and labelMedium take
 * labelLarge's, every weight kept. Drawn with the real PostCard (a pinned post with a Video badge and counts, a post
 * with a link card holding its host and description) and faithful copies of the two private pieces: an Activity log
 * entry (DebugLogScreen.kt:170-205) and a Folders card with its count (FoldersScreen.kt:207-240).
 * Pictures: text_size_cards_now and text_size_cards_draft, text_size_small_now and text_size_small_draft (phone and
 * tablet, light and dark), with _edge_font200 and _edge_narrow for the drafts.
 * Ported from PostCardScreenshotTest (its Koin start and its sample posts):
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * Typography: https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Typography.kt#Typography
 * not ported: Typography's other members (its deprecated styles, the emphasized set, copy's unchanged parameters), the
 * comment sample, ScreenBanner
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class TextSizeDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // A pinned post: the context line "Pinned", a video with its badge, the counts.
    private val pinned = Post(
        id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan",
        text = "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock.",
        publishedAtMillis = FIXED_NOW - 2 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/",
        isPinned = true,
        media = listOf(MediaItem("https://preview.redd.it/example.jpg", "https://v.redd.it/example/DASH_720.mp4", MediaType.VIDEO)),
        stats = PostStats(replies = 128, likes = 9_300)
    )

    // A link post: the card with its host and its description.
    private val linked = Post(
        id = "t3_1fghij", authorHandle = "grapheneos", authorName = "r/GrapheneOS", relatedHandle = "strcat",
        text = "Release notes for the latest build",
        publishedAtMillis = FIXED_NOW - 26 * 60 * 60 * 1000,
        permalink = "https://www.reddit.com/r/GrapheneOS/comments/1fghij/release_notes_for_the_latest_build/",
        card = LinkCard(
            title = "2026112800 release", description = "Security fixes, a new camera mode and the November patches.",
            destination = "grapheneos.org", imageUrl = null, url = "https://grapheneos.org/releases"
        ),
        stats = PostStats(replies = 41, likes = 2_100)
    )

    // The app's own theme now carries the scale (FrontrTypography: bodySmall, labelMedium and labelSmall at 14 sp), so the
    // pictures are drawn with it as it is; the "now" pictures of the old scale are gone.
    @Test
    fun cardsDraft() = capture("text_size_cards_draft") { Cards() }

    @Test
    fun cardsDraftEdge() = captureEdge("text_size_cards_draft") { Cards() }

    @Test
    fun smallDraft() = capture("text_size_small_draft") { Small() }

    @Test
    fun smallDraftEdge() = captureEdge("text_size_small_draft") { Small() }

    @Composable
    private fun Cards() {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PostCard(post = pinned, onClick = {}, onOpenLink = {}, onDownload = {})
            PostCard(post = linked, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    // An Activity log entry and a Folders card, as DebugLogScreen and FoldersScreen draw them.
    @Composable
    private fun Small() {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp + LocalReadableInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZoneSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ShapeDefaults.Large,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("12:00:48  PAGE  ok", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "https://www.reddit.com/r/Android/",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "http 200, 2140ms, 412880 bytes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("25 posts read", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
            ZoneSurface(shape = ShapeDefaults.ExtraLarge, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("News", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "3 subreddits",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BoldButton(onClick = {}) { Text("Rename") }
                    BoldButton(onClick = {}) { Text("Open") }
                }
            }
        }
    }
}
