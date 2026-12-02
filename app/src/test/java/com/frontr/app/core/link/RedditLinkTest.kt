package com.frontr.app.core.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RedditLinkTest {

    @Test
    fun `reads a sub on every Reddit host`() {
        assertEquals(RedditLink.Sub("Android"), RedditLink.parse("https://www.reddit.com/r/Android/"))
        assertEquals(RedditLink.Sub("Android"), RedditLink.parse("https://old.reddit.com/r/Android"))
        assertEquals(RedditLink.Sub("Android"), RedditLink.parse("http://m.reddit.com/r/Android/?feed=home"))
    }

    @Test
    fun `reads a post with or without its sub`() {
        assertEquals(RedditLink.Post("Android", "abc123"), RedditLink.parse("https://www.reddit.com/r/Android/comments/abc123/a_title/"))
        assertEquals(RedditLink.Post(null, "abc123"), RedditLink.parse("https://www.reddit.com/comments/abc123/"))
        assertEquals(RedditLink.Post(null, "abc123"), RedditLink.parse("https://redd.it/abc123"))
        assertEquals("t3_abc123", RedditLink.Post(null, "abc123").thingId)
    }

    @Test
    fun `leaves share links and other sites to the browser`() {
        assertNull(RedditLink.parse("https://www.reddit.com/r/Android/s/AbCdEf"))
        assertNull(RedditLink.parse("https://example.com/r/Android"))
        assertNull(RedditLink.parse("r/Android"))
    }

    // Same as the sub's test above, for a user: https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/core/link/RedditLinkTest.kt#RedditLinkTest
    @Test
    fun `a user is read as user or u, on every Reddit host`() {
        assertEquals(RedditLink.User("someone"), RedditLink.parse("https://www.reddit.com/user/someone"))
        assertEquals(RedditLink.User("some-one_9"), RedditLink.parse("https://www.reddit.com/user/some-one_9/"))
        assertEquals(RedditLink.User("someone"), RedditLink.parse("https://old.reddit.com/u/someone/?utm=x"))
        assertEquals(RedditLink.User("spez"), RedditLink.parse(RedditLink.userUrl("spez")!!))
        // A name outside Reddit's rule, a user's sub page and the bare /user are not a user's page.
        assertNull(RedditLink.parse("https://www.reddit.com/user/ab"))
        assertNull(RedditLink.parse("https://www.reddit.com/user/" + "a".repeat(21)))
        assertNull(RedditLink.parse("https://www.reddit.com/user/someone/comments/"))
        assertNull(RedditLink.parse("https://www.reddit.com/user/"))
    }

    @Test
    fun `a user is kept apart from a sub of the same name`() {
        assertEquals("user-spez", RedditLink.userKey("Spez"))
        assertEquals("spez", RedditLink.userOfKey("user-spez"))
        assertNull(RedditLink.userOfKey("spez"))
        assertNull(RedditLink.userOfKey("user-"))
        // No sub's name holds a hyphen, so no sub's handle is a user's key.
        assertEquals(false, RedditLink.isSubreddit("user-spez"))
        assertEquals("t3_1vgbkge", RedditLink.threadIdOf("https://www.reddit.com/user/spez/comments/1vgbkge/comment/p1wosm9/?context=3"))
        assertNull(RedditLink.threadIdOf("https://www.reddit.com/user/spez/"))
    }

    // Same as subUrl's test, for a user: https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/core/link/RedditLink.kt#subUrl
    @Test
    fun `builds a user page and refuses a name Reddit never gives`() {
        assertEquals("https://www.reddit.com/user/pixelfan/", RedditLink.userUrl("pixelfan"))
        assertEquals("https://www.reddit.com/user/a-b_9/", RedditLink.userUrl("a-b_9"))
        assertNull(RedditLink.userUrl("ab"))
        assertNull(RedditLink.userUrl("a".repeat(21)))
        assertNull(RedditLink.userUrl("bad/name"))
        assertNull(RedditLink.userUrl("na me"))
        assertNull(RedditLink.userUrl("name?x=1"))
        assertNull(RedditLink.userUrl(""))
    }

    @Test
    fun `builds the addresses it opens and shares`() {
        assertEquals("https://www.reddit.com/r/android/", RedditLink.subUrl("android"))
        assertEquals("https://www.reddit.com/comments/abc123/", RedditLink.postUrl("t3_abc123"))
    }
}
