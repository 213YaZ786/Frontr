package com.frontr.app.data.read

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The visits' store (point 83): written, read, bounded to the last 300 posts and kept across a restart (a second store on
 * the same folder reads the file the first wrote). Written as ReadMarksTrimTest checks ReadMarks' trim
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/read/ReadMarks.kt#ReadMarks
 */
class PostVisitsTest {

    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `a post never opened has no visit`() = runBlocking {
        assertNull(PostVisits(folder.root).lastVisit("t3_a"))
    }

    @Test
    fun `a visit is read back and the latest one wins`() = runBlocking {
        val visits = PostVisits(folder.root)
        visits.visited("t3_a", at = 1_000)
        assertEquals(1_000L, visits.lastVisit("t3_a"))
        visits.visited("t3_a", at = 2_000)
        assertEquals(2_000L, visits.lastVisit("t3_a"))
    }

    @Test
    fun `the visits are kept across a restart`() = runBlocking {
        PostVisits(folder.root).visited("t3_a", at = 1_000)
        assertEquals(1_000L, PostVisits(folder.root).lastVisit("t3_a"))
    }

    @Test
    fun `at most 300 posts are kept, the oldest visits go first`() = runBlocking {
        val visits = PostVisits(folder.root)
        (1..301).forEach { visits.visited("t3_$it", at = it.toLong()) }
        val again = PostVisits(folder.root)
        assertNull(again.lastVisit("t3_1"))
        assertEquals(2L, again.lastVisit("t3_2"))
        assertEquals(301L, again.lastVisit("t3_301"))
    }

    @Test
    fun `trimming keeps the latest visits`() {
        val visits = mapOf("a" to 3L, "b" to 1L, "c" to 2L)
        assertEquals(visits, PostVisits.trim(visits, max = 3))
        assertEquals(mapOf("a" to 3L, "c" to 2L), PostVisits.trim(visits, max = 2))
    }

    @Test
    fun `a broken file reads as no visit`() = runBlocking {
        folder.newFile("post-visits.json").writeText("{not json")
        assertNull(PostVisits(folder.root).lastVisit("t3_a"))
    }
}
