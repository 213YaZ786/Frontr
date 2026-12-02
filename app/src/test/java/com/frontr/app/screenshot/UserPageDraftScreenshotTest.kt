package com.frontr.app.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.EmptyZone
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
 * DRAFT (requests.md), nothing of app/src/main changes: a Reddit user's page, opened from u/pixelfan. On top the header
 * of a sub's page (ProfileHeader: the banner band, the round icon 90 dp in its ring, the name bold, the handle under it),
 * here "pixelfan" and "u/pixelfan"; no Follow (Frontr follows subs, not users). Then in Reddit's order a post card,
 * a comment card on the card's glass (the post's title in titleSmall, the comment in bodyLarge, "r/Android, 3h" under it)
 * and another post card. user_page_draft_empty: the header, then the base kit's EmptyZone. Each with its _edge_ pictures.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/SubHeaderDraftScreenshotTest.kt#SubHeaderDraftScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/feed/ProfileHeader.kt#ProfileHeader
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
 * ProfileHeader prints "r/" before its handle, so the header is its copy with "u/" (Avatar, PostCard, ZoneSurface and
 * EmptyZone are the app's own).
 * not ported: ProfileHeader's FollowButton and its picture opening (a user page has no follow, no banner picture),
 * FeedScreen's pull, sort and footer
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class UserPageDraftScreenshotTest : ScreenshotBase() {

    // PostCard reads the post marks through Koin.
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    @Test
    fun page() = capture("user_page_draft") { UserPage(empty = false) }

    @Test
    fun empty() = capture("user_page_draft_empty") { UserPage(empty = true) }

    @Test
    fun pageEdge() = captureEdge("user_page_draft") { UserPage(empty = false) }

    @Test
    fun emptyEdge() = captureEdge("user_page_draft_empty") { UserPage(empty = true) }

    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
    @Composable
    private fun UserPage(empty: Boolean) {
        if (empty) {
            Column(Modifier.fillMaxSize()) {
                UserHeader("pixelfan")
                EmptyZone(title = "No posts or comments yet", message = "", modifier = Modifier.weight(1f))
            }
            return
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = LocalReadableInset.current, end = LocalReadableInset.current, bottom = 24.dp)
        ) {
            item(key = "header") { UserHeader("pixelfan") }
            item(key = "post1") {
                PostCard(post = DraftPosts[0], onClick = {}, onOpenLink = {}, onDownload = {})
            }
            item(key = "comment") {
                CommentCard(
                    on = "Android 17 beta 2 is out",
                    text = "The new lock screen clock is the first thing I noticed, and the battery drain is gone on my phone.",
                    where = "r/Android, 3h"
                )
            }
            item(key = "post2") {
                PostCard(post = DraftPosts[2], onClick = {}, onOpenLink = {}, onDownload = {})
            }
        }
    }

    // A comment on the card's glass: ZoneSurface with the cards' margins and padding (PostCard's).
    @Composable
    private fun CommentCard(on: String, text: String, where: String) {
        ZoneSurface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
            shape = ShapeDefaults.ExtraLarge
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("On: $on", style = MaterialTheme.typography.titleSmall)
                Text(text, style = MaterialTheme.typography.bodyLarge)
                Text(where, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/feed/ProfileHeader.kt#ProfileHeader
    // The banner band as ProfileHeader draws it with no banner (surfaceContainerHigh), the status bar shadow, the icon in
    // its ring (top 104, left 10), then the name and the handle at the start, "u/" in place of "r/".
    @Composable
    private fun UserHeader(handle: String) {
        val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val readable = LocalReadableInset.current
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().height(BannerHeight)
                    .semantics { contentDescription = "Banner" }
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
            Box(
                Modifier.fillMaxWidth().height(inset).background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent))
                )
            )
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.padding(top = AvatarTop, start = AvatarLeft + readable)
                            .size(AvatarSize + AvatarRing * 2)
                            .background(MaterialTheme.colorScheme.background, CircleShape)
                            .clip(CircleShape)
                            .semantics { contentDescription = "User icon" },
                        contentAlignment = Alignment.Center
                    ) {
                        Avatar(url = null, name = handle, size = AvatarSize)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Column(
                    Modifier.padding(start = 16.dp + readable, end = 16.dp + readable),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        handle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "u/$handle",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

// layout.ts PROFILE_BANNER_HEIGHT, Shell.tsx GrowableAvatar (top 104, left 10, size 90), as ProfileHeader.kt keeps them.
private val BannerHeight: Dp = 150.dp
private val AvatarSize: Dp = 90.dp
private val AvatarRing: Dp = 2.dp
private val AvatarTop: Dp = 104.dp
private val AvatarLeft: Dp = 10.dp
