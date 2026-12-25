package com.frontr.app.feature.feed

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.frontr.app.core.media.rememberMediaSource
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.data.mute.MutedWord
import com.frontr.app.data.mute.mutedWordIn
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.MediaGridCell
import com.frontr.app.ui.component.MediaGridTile
import com.frontr.app.ui.component.ModerationUI
import com.frontr.app.ui.component.mediaGrid
import com.frontr.app.ui.component.mutedFields
import com.frontr.app.ui.component.rememberMediaPolicy
import com.frontr.app.ui.icon.FrontrIcons

/**
 * One media of a post, with its place in it, for a community's grid. [modui] is the pane its card waits under: such a
 * post has one cell, with no picture.
 * https://raw.githubusercontent.com/Teskann/QuaX/master/lib/profile/media_grid/media_grid_items/media_grid_item.dart#MediaGridItem
 * not ported: toWidget (in app/src/main/java/com/frontr/app/ui/component/MediaGrid.kt#MediaGridTile)
 */
internal class MediaGridItem(val post: Post, val mediaIndex: Int, val media: MediaItem, val modui: ModerationUI? = null) {
    val key: String get() = "${post.id} $mediaIndex"
}

/**
 * Every media of the posts the page holds, in their order. A post folded on a muted word is left out until it is shown
 * on the page, and one Reddit marks sensitive as long as Settings' Sensitive communities is off ([showSensitive]); on,
 * it is covered as a spoiler is, by PostCard's own rule.
 * https://raw.githubusercontent.com/Teskann/QuaX/master/lib/profile/media_grid/media_grid_items/media_grid_item.dart#mediaItemsFromChains
 */
internal fun mediaItemsFromChains(
    tweets: List<Post>,
    mutedWords: List<MutedWord>,
    revealed: Set<String>,
    showSensitive: Boolean
): List<MediaGridItem> {
    val out = mutableListOf<MediaGridItem>()
    for (tweet in tweets) {
        val medias = tweet.media
        if (medias.isEmpty() || (tweet.sensitive && !showSensitive)) continue
        if (tweet.id !in revealed && mutedWordIn(mutedWords, tweet.mutedFields()) != null) continue
        if (tweet.sensitive || tweet.spoiler) {
            val modui = ModerationUI(listOfNotNull("Sensitive".takeIf { tweet.sensitive }, "Spoiler".takeIf { tweet.spoiler }))
            out.add(MediaGridItem(tweet, 0, medias[0], modui))
            continue
        }
        for (i in medias.indices) out.add(MediaGridItem(tweet, i, medias[i]))
    }
    return out
}

/**
 * The page's grid as QuaX builds its own: [columns] of [items], each by [itemBuilder], and [emptyMessage] alone when
 * there is none. Its rows, its padding of 2 dp and its paging are the kit's and the page's list's.
 * https://raw.githubusercontent.com/Teskann/QuaX/master/lib/profile/media_grid/media_grid.dart#MediaGrid
 * not ported: createState, initState, dispose, wantKeepAlive (platform: a Compose list keeps its own state)
 * not ported: build (in app/src/main/java/com/frontr/app/ui/component/MediaGrid.kt#mediaGrid)
 */
internal fun LazyListScope.mediaGrid(
    items: List<MediaGridItem>,
    columns: Int,
    emptyMessage: String,
    padding: PaddingValues,
    itemBuilder: @Composable (MediaGridItem) -> Unit
) {
    mediaGrid(items, columns, key = { item -> item.key }, modifier = Modifier.padding(padding), itemBuilder = itemBuilder)
    if (items.isEmpty()) item(key = "no media") {
        EmptyZone(emptyMessage, message = "Pull down to refresh", modifier = Modifier.fillParentMaxHeight(0.4f).padding(padding))
    }
}

/**
 * A cell of the grid by the card's own rule: a covered post draws no picture and asks for none, only its mark, and a
 * tap opens the post, where its pane has Show ([onOpenPost]).
 * https://raw.githubusercontent.com/Teskann/QuaX/master/lib/profile/media_grid/media_grid.dart#_MediaGridTile
 * not ported: _GifGridCell (platform: one player at a time in these lists)
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#ContentHider
 * not ported: ContentHider (in app/src/main/java/com/frontr/app/ui/component/PostCard.kt#ContentHider)
 */
@Composable
internal fun AccountMediaTile(item: MediaGridItem, onOpenPost: () -> Unit, onTap: () -> Unit) {
    val media = item.media
    val blur = item.modui?.blurs?.firstOrNull()
    if (blur != null) {
        MediaGridCell(semanticLabel = blur, onClickLabel = "Open post", onTap = onOpenPost) {
            Icon(FrontrIcons.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val typeLabel = mediaTypeLabel(media)
    MediaGridTile(
        thumbnailUrl = rememberMediaSource(item.post.id, item.mediaIndex, media).preview,
        semanticLabel = typeLabel ?: "Photo",
        typeLabel = typeLabel,
        held = rememberMediaPolicy().hold,
        onTap = onTap
    )
}

/** What a film is, Reddit's pages giving no length; nothing on a photo. */
private fun mediaTypeLabel(media: MediaItem): String? = when (media.type) {
    MediaType.PHOTO -> null
    MediaType.GIF -> "GIF"
    MediaType.VIDEO -> "Video"
}
