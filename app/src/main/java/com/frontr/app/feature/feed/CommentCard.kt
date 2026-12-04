package com.frontr.app.feature.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import com.frontr.app.feature.post.coverSpoilers
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.frontr.app.core.model.Post
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.component.rememberHaptics
import com.frontr.app.ui.component.relativeTime
import com.frontr.app.ui.theme.LocalDisplayPrefs

// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#PostCard
// A comment on a user's page, on the post card's glass: the zone's margins, padding and spacing are PostCard's (compact or not).
// "On: title" (the post it is on, Post.quoted), the text, then the sub and the age ("r/Android, 3h"). A tap opens the post.
// not ported: PostCard (its long press menu, header, media, stats and unread dot are a post's; a comment has none of them)
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
// not ported: FeedScreen (the screen is its own file; only the card in its list is added here)
@Composable
internal fun CommentCard(
    comment: Post,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compact = LocalDisplayPrefs.current.compact
    val tap = rememberHaptics()
    val title = comment.quoted?.name.orEmpty()
    val age = relativeTime(comment.publishedAtMillis)
    ZoneSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (compact) 3.dp else 5.dp)
            .semantics { role = Role.Button },
        shape = ShapeDefaults.ExtraLarge,
        onClick = { tap.tick(); onClick() }
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            if (title.isNotBlank()) Text("On: $title", style = MaterialTheme.typography.titleSmall)
            // Its inline spoilers covered as a thread's comments are (PostDetailScreen's Comment, coverSpoilers): a tap on
            // the text shows them for as long as the page lives, a tap elsewhere on the card still opens the post.
            var shown by rememberSaveable(comment.id) { mutableStateOf(false) }
            // The comment's first strong letter sets its direction, on the card's width, covered or not (point 85, as
            // PostCard's body), so a short Arabic comment sits on the right:
            // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
            // not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified, valueOf, isSpecified, takeOrElse (Content only)
            val commentStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content)
            if (comment.text.isNotBlank() && comment.spoilerRuns.isNotEmpty() && !shown) {
                val cover = MaterialTheme.colorScheme.onSurfaceVariant
                val covered = remember(comment.text, comment.spoilerRuns, cover) { coverSpoilers(comment.text, comment.spoilerRuns, cover) }
                Text(
                    covered,
                    style = commentStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Show spoiler", role = Role.Button) { shown = true }
                        .clearAndSetSemantics { contentDescription = "Spoiler, hidden"; onClick(label = "Show spoiler") { shown = true; true } }
                )
            } else if (comment.text.isNotBlank()) Text(comment.text, style = commentStyle, modifier = Modifier.fillMaxWidth())
            val where = listOf(comment.authorName, age).filter { it.isNotBlank() }.joinToString(", ")
            if (where.isNotEmpty()) Text(where, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
