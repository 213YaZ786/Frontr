package com.frontr.app.feature.post

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Color
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Find in comments (point 83) as Infinity's searchComment walks the comments: the matches, case and accents aside,
 * next and previous wrapping round, the folds that hide a match, and the marks drawn over a comment's text. Written as
 * CommentThreadTest checks the fold's helpers, one assertion per case
 * https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/ViewPostDetailFragment.java#searchComment
 */
class FindInCommentsTest {

    private fun reply(id: String, text: String, depth: Int = 0) = CommentLine.Reply(
        Post(
            id = id, authorHandle = "android", authorName = "u/reader", text = text,
            publishedAtMillis = 0, permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/$id/"
        ),
        depth
    )

    private val visibleComments: List<CommentLine> = listOf(
        reply("a", "The Clock app changed", 0),
        reply("b", "Same here", 1),
        CommentLine.More(path = "/p", cursor = "m1", depth = 2, topLevel = false),
        reply("c", "Le café et l'horloge, clock clock", 0),
        reply("d", "Nothing to see", 0),
        reply("e", "CLOCK widget", 1)
    )

    @Test
    fun caseIsIgnored() = assertEquals(listOf(0, 3, 5), commentMatches(visibleComments, "clock"))

    @Test
    fun accentsAreIgnoredBothWays() {
        assertEquals(listOf(3), commentMatches(visibleComments, "cafe"))
        assertEquals(listOf(3), commentMatches(visibleComments, "CAFÉ"))
    }

    @Test
    fun aCommentWithSeveralMatchesCountsOnce() = assertEquals(3, commentMatches(visibleComments, "clock").size)

    @Test
    fun noMatchAndABlankQueryFindNothing() {
        assertEquals(emptyList<Int>(), commentMatches(visibleComments, "battery"))
        assertEquals(emptyList<Int>(), commentMatches(visibleComments, "   "))
        assertEquals(-1, searchComment(visibleComments, "battery", -1, true))
        assertEquals(-1, searchComment(visibleComments, "", 0, false))
    }

    @Test
    fun nextWalksDownThenWrapsToTheTop() {
        assertEquals(0, searchComment(visibleComments, "clock", -1, true))
        assertEquals(3, searchComment(visibleComments, "clock", 0, true))
        assertEquals(5, searchComment(visibleComments, "clock", 3, true))
        assertEquals(0, searchComment(visibleComments, "clock", 5, true))
    }

    @Test
    fun previousWalksUpThenWrapsToTheEnd() {
        assertEquals(5, searchComment(visibleComments, "clock", -1, false))
        assertEquals(3, searchComment(visibleComments, "clock", 5, false))
        assertEquals(0, searchComment(visibleComments, "clock", 3, false))
        assertEquals(5, searchComment(visibleComments, "clock", 0, false))
    }

    @Test
    fun aSingleMatchFindsItselfAgain() {
        assertEquals(3, searchComment(visibleComments, "café", 3, true))
        assertEquals(3, searchComment(visibleComments, "café", 3, false))
    }

    @Test
    fun theFoldsAboveAMatchAndItsOwnAreOpened() {
        // a (0) folded, b (1) folded under it: b's line is hidden by both.
        val folded = setOf("a", "b")
        assertEquals(listOf("b", "a"), foldedAround(visibleComments, 1, isExpanded = { it !in folded }))
        // e (1) hangs under d (0), not under a: nothing to open.
        assertEquals(emptyList<String>(), foldedAround(visibleComments, 5, isExpanded = { it !in folded }))
        // Nothing folded: nothing to open.
        assertEquals(emptyList<String>(), foldedAround(visibleComments, 1, isExpanded = { true }))
    }

    @Test
    fun everyPlaceIsMarkedAndTheLinksStay() {
        val style = SpanStyle(background = Color.Yellow)
        val text = AnnotatedString("Clock, CLOCK and clöck")
        val marked = markedComment(text, "clock", style)
        assertEquals(text.text, marked.text)
        assertEquals(listOf(0 to 5, 7 to 12, 17 to 22), marked.spanStyles.filter { it.item == style }.map { it.start to it.end })
        assertTrue(markedComment(text, null, style).spanStyles.isEmpty())
        assertTrue(markedComment(text, "  ", style).spanStyles.isEmpty())
    }
}
