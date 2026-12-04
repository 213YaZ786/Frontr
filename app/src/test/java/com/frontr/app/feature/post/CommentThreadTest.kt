package com.frontr.app.feature.post

import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The comments' fold, the top comments' indexes and the author's mark, as point 81 ports them: Jerboa's commentNodeItem
 * (isCollapsedByParent, collapsedCommentsCount), its Utils.kt scrollToNextParentComment and scrollToPreviousParentComment,
 * Infinity's isSubmitter. Written as Jerboa's own unit tests check its helpers, one assertion per case
 * https://github.com/LemmyNet/jerboa/blob/main/app/src/test/java/com/jerboa/UtilsKtTest.kt
 */
class CommentThreadTest {

    private fun comment(id: String, author: String = "reader") = Post(
        id = id, authorHandle = "android", authorName = "u/$author", text = id,
        publishedAtMillis = 0, permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/$id/"
    )

    private fun reply(id: String, depth: Int) = CommentLine.Reply(comment(id), depth)

    // a (0)
    //   b (1)
    //     c (2)
    //       more (3)
    //   d (1)
    // e (0)
    // more (0, the rest of the page)
    private val nodes: List<CommentLine> = listOf(
        reply("a", 0),
        reply("b", 1),
        reply("c", 2),
        CommentLine.More(path = "/p", cursor = "m1", depth = 3, topLevel = false),
        reply("d", 1),
        reply("e", 0),
        CommentLine.More(path = "/p", cursor = "m2", depth = 0, topLevel = true)
    )

    private fun hidden(vararg folded: String): List<Boolean> =
        isCollapsedByParent(nodes) { it !in folded }.toList()

    @Test
    fun nothingFoldedHidesNothing() {
        assertEquals(List(nodes.size) { false }, hidden())
    }

    @Test
    fun aTopCommentFoldedHidesEveryLineOfItsThread() {
        assertEquals(listOf(false, true, true, true, true, false, false), hidden("a"))
    }

    @Test
    fun aReplyFoldedHidesItsOwnRepliesAndTheirMoreLine() {
        assertEquals(listOf(false, false, true, true, false, false, false), hidden("b"))
    }

    @Test
    fun aDeepReplyFoldedHidesItsMoreLineOnly() {
        assertEquals(listOf(false, false, false, true, false, false, false), hidden("c"))
    }

    @Test
    fun aCommentWithoutRepliesFoldedHidesNothingElse() {
        assertEquals(List(nodes.size) { false }, hidden("e"))
    }

    @Test
    fun aFoldInsideAFoldStaysHidden() {
        assertEquals(hidden("a"), hidden("a", "b"))
    }

    @Test
    fun theCountIsTheRepliesUnderTheComment() {
        assertEquals(3, collapsedCommentsCount(nodes, 0))
        assertEquals(1, collapsedCommentsCount(nodes, 1))
        assertEquals(0, collapsedCommentsCount(nodes, 2))
        assertEquals(0, collapsedCommentsCount(nodes, 4))
        assertEquals(0, collapsedCommentsCount(nodes, 5))
    }

    @Test
    fun topCommentsAreCountedAfterThePost() {
        val main = comment("t3_main")
        val bare = Conversation(ancestors = emptyList(), main = main, continuation = emptyList(), comments = nodes, host = "www.reddit.com")
        assertEquals(1, firstCommentIndex(bare))
        assertEquals(listOf(1, 6), parentListStateIndexes(firstCommentIndex(bare), nodes))
        // Two earlier posts and their label, the post, one post of the thread and its label.
        val full = bare.copy(ancestors = listOf(comment("x"), comment("y")), continuation = listOf(comment("z")))
        assertEquals(6, firstCommentIndex(full))
        assertEquals(1, firstCommentIndex(null))
    }

    @Test
    fun nextAndPreviousTopComment() {
        val parents = listOf(3, 8, 12)
        assertEquals(3, nearestNextIndex(parents, 0))
        assertEquals(8, nearestNextIndex(parents, 3))
        assertEquals(12, nearestNextIndex(parents, 9))
        assertNull(nearestNextIndex(parents, 12))
        assertNull(nearestPreviousIndex(parents, 3))
        assertEquals(3, nearestPreviousIndex(parents, 8))
        assertEquals(8, nearestPreviousIndex(parents, 10))
        assertEquals(12, nearestPreviousIndex(parents, 40))
    }

    @Test
    fun opOnlyOnThePostsAuthor() {
        val post = comment("t3_main").copy(authorName = "r/Android", relatedHandle = "PixelFan")
        assertTrue(isSubmitter(comment("1", "pixelfan"), post))
        assertTrue(isSubmitter(comment("2", "PixelFan"), post))
        assertFalse(isSubmitter(comment("3", "strcat"), post))
        assertFalse(isSubmitter(comment("4").copy(authorName = "[deleted]"), post.copy(relatedHandle = "[deleted]")))
        assertFalse(isSubmitter(comment("5", "pixelfan"), post.copy(relatedHandle = null)))
    }

    @Test
    fun theFoldsSaveAndComeBack() {
        val saved = unExpandedCommentsSaver.run { androidx.compose.runtime.saveable.SaverScope { true }.save(setOf("a", "c")) }
        assertEquals(listOf("a", "c"), saved)
        assertEquals(setOf("a", "c"), unExpandedCommentsSaver.restore(saved!!))
    }
}
