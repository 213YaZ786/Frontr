package com.frontr.app.feature.timeline

import com.frontr.app.core.model.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Hide read as NetNewsWire's readFiltered keeps it per feed
 * https://raw.githubusercontent.com/Ranchero-Software/NetNewsWire/main/Modules/Account/Sources/Account/SidebarItem.swift#readFiltered
 */
class HideReadTest {

    private fun post(id: String) = Post(
        id = id, authorHandle = "android", authorName = "r/Android", relatedHandle = "x", text = id,
        publishedAtMillis = 0, permalink = "https://www.reddit.com/r/Android/comments/$id/"
    )

    private val posts = listOf(post("a"), post("b"), post("c"))

    private fun ids(list: List<Post>) = list.map { it.id }

    @Test
    fun readPostsAreLeftOut() {
        assertEquals(listOf("c"), ids(withoutRead(posts, setOf("a", "b"))))
    }

    @Test
    fun aPostMarkedAfterTheSnapshotStays() {
        val snapshot = setOf("a")
        // "b" is read now, the snapshot was taken before.
        assertEquals(listOf("b", "c"), ids(withoutRead(posts, snapshot)))
    }

    @Test
    fun aNewSnapshotDropsIt() {
        assertEquals(listOf("c"), ids(withoutRead(posts, setOf("a", "b"))))
    }

    @Test
    fun theChoiceIsPerFeedAndOffByDefault() {
        val table = mapOf("" to true, "Tech" to false)
        assertTrue(readFiltered(table, ""))
        assertFalse(readFiltered(table, "Tech"))
        assertFalse(readFiltered(table, "News"))
    }

    @Test
    fun anEmptyTableShowsEverything() {
        assertFalse(readFiltered(emptyMap(), ""))
        assertEquals(listOf("a", "b", "c"), ids(withoutRead(posts, emptySet())))
    }
}
