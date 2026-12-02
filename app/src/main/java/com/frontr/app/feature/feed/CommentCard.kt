package com.frontr.app.feature.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
            if (comment.text.isNotBlank()) Text(comment.text, style = MaterialTheme.typography.bodyLarge)
            val where = listOf(comment.authorName, age).filter { it.isNotBlank() }.joinToString(", ")
            if (where.isNotEmpty()) Text(where, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
