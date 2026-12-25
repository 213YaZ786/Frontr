package com.frontr.app.feature.feed

import androidx.compose.ui.unit.dp
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.data.mute.MutedWord
import com.frontr.app.ui.component.mediaGridColumns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Point 100, what the Media grid holds: each media of each post in the page's order, a post marked sensitive left out
 * as the feed leaves it (points 60, 88), or one covered cell for it and for a spoiler, never its pictures, a post folded
 * on a muted word left out, three columns on a phone and more on a wide window.
 * https://raw.githubusercontent.com/Teskann/QuaX/master/lib/profile/media_grid/media_grid_items/media_grid_item.dart#mediaItemsFromChains
 */
class AccountMediaTest {

    private fun post(id: String, medias: Int, text: String = "Post $id", sensitive: Boolean = false, spoiler: Boolean = false) = Post(
        id = id, authorHandle = "android", authorName = "r/Android", text = text, publishedAtMillis = 0,
        permalink = "https://www.reddit.com/r/Android/comments/$id/", sensitive = sensitive, spoiler = spoiler,
        media = (0 until medias).map { MediaItem("https://preview.redd.it/$id-$it.jpg", "https://i.redd.it/$id-$it.jpg", MediaType.PHOTO) }
    )

    private fun cells(posts: List<Post>, muted: List<String> = emptyList(), revealed: Set<String> = emptySet(), showSensitive: Boolean = false) =
        mediaItemsFromChains(posts, muted.map { MutedWord(it) }, revealed, showSensitive)

    private fun keys(posts: List<Post>, muted: List<String> = emptyList(), revealed: Set<String> = emptySet()) =
        cells(posts, muted, revealed).map { it.key }

    @Test
    fun `every media of every post, in their order`() =
        assertEquals(listOf("1 0", "1 1", "3 0"), keys(listOf(post("1", 2), post("2", 0), post("3", 1))))

    @Test
    fun `a post marked sensitive gives no cell while the setting is off`() =
        assertEquals(listOf("2 0"), keys(listOf(post("1", 2, sensitive = true), post("2", 1), post("3", 1, sensitive = true, spoiler = true))))

    @Test
    fun `with the setting on it has one covered cell, never its pictures`() {
        val cells = cells(listOf(post("1", 3, sensitive = true), post("2", 1)), showSensitive = true)
        assertEquals(listOf("1 0" to listOf("Sensitive"), "2 0" to null), cells.map { it.key to it.modui?.blurs })
    }

    @Test
    fun `a spoiler has one covered cell, whatever the setting`() {
        listOf(false, true).forEach { setting ->
            val cells = cells(listOf(post("1", 4, spoiler = true), post("2", 2)), showSensitive = setting)
            assertEquals(listOf(listOf("Spoiler"), null, null), cells.map { it.modui?.blurs })
        }
    }

    @Test
    fun `a post folded on a muted word is out until it is shown`() {
        val posts = listOf(post("1", 1, text = "Election night"), post("2", 1))
        assertEquals(listOf("2 0"), keys(posts, muted = listOf("election")))
        assertEquals(listOf("1 0", "2 0"), keys(posts, muted = listOf("election"), revealed = setOf("1")))
    }

    @Test
    fun `three columns on a phone, more on a wide window`() {
        assertEquals(listOf(3, 3, 3, 5), listOf(320.dp, 411.dp, 600.dp, 840.dp).map(::mediaGridColumns))
        assertTrue(mediaGridColumns(0.dp) == 3)
    }
}
