package com.frontr.app.data.reddit

import com.frontr.app.core.link.RedditLink
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.PostKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shapes of the pages Reddit served a logged out phone in September 2026,
 * reduced to the elements and attributes read, with neutral content.
 */
class RedditParserTest {

    @Test
    fun `reads the posts of a sub page`() {
        val feed = RedditParser.feed(LISTING, "examples", nowMillis = 1_000)
        assertEquals("examples", feed.handle)
        assertEquals("r/Examples", feed.displayName)
        assertEquals(listOf("t3_aaa111", "t3_bbb222", "t3_ccc333", "t3_ddd444"), feed.posts.map { it.id })
        val link = feed.posts[0]
        assertEquals("A title with an & and a quote's mark", link.text)
        assertEquals("someone", link.relatedHandle)
        assertEquals("examples", link.authorHandle)
        assertEquals("https://www.reddit.com/r/Examples/comments/aaa111/a_title/", link.permalink)
        assertEquals(327, link.stats?.likes)
        assertEquals(65, link.stats?.replies)
        assertEquals(1790626533123L, link.publishedAtMillis)
    }

    @Test
    fun `a link post is a card, an image a picture, a video its largest file`() {
        val posts = RedditParser.posts(LISTING)
        val card = posts[0].card!!
        assertEquals("example.org", card.destination)
        assertEquals("https://example.org/article", card.url)
        assertEquals("https://external-preview.redd.it/article.jpeg?width=140&height=78&auto=webp&s=abc", card.imageUrl)
        assertTrue(posts[0].media.isEmpty())

        val image = posts[1].media.single()
        assertEquals(MediaType.PHOTO, image.type)
        assertEquals("https://i.redd.it/picture.jpeg", image.downloadUrl)

        val video = posts[2].media.single()
        assertEquals(MediaType.VIDEO, video.type)
        assertEquals("https://packaged-media.redd.it/v1/pb/m2-res_720p.mp4?e=1", video.downloadUrl)
        assertEquals("https://external-preview.redd.it/poster.jpg", video.previewUrl)
    }

    @Test
    fun `a link to a site's home is titled by its bare host, a link with a path keeps it`() {
        val cards = listOf("https://www.kernel.org/", "https://www.kernel.org/doc/html/latest/", "https://kernel.org/?q=1").map { href ->
            RedditParser.posts(
                "<shreddit-post id=\"t3_ggg777\" post-title=\"A site\" subreddit-name=\"linux\" post-type=\"link\" " +
                    "content-href=\"$href\" domain=\"kernel.org\" permalink=\"/r/linux/comments/ggg777/a/\"></shreddit-post>"
            ).single().card!!
        }
        assertEquals("kernel.org", cards[0].title)
        assertEquals("kernel.org", cards[0].destination)
        assertEquals("kernel.org/doc/html/latest/", cards[1].title)
        assertEquals("kernel.org/?q=1", cards[2].title)
        assertEquals("example.org/article", RedditParser.posts(LISTING)[0].card!!.title)
    }

    @Test
    fun `a text post shows its title in the list`() {
        assertEquals("Only a title here", RedditParser.posts(LISTING)[3].text)
    }

    @Test
    fun `a sub page gives its icon, banner and description, and its posts wear the icon`() {
        val page = SUB_HEADER.replace("BANNER_STYLE", "--small-banner:url(https://styles.redditmedia.com/t5_1/styles/banner_s.png);" +
            " --large-banner:url(&quot;https://styles.redditmedia.com/t5_1/styles/banner_l.png&quot;)") + LISTING
        val feed = RedditParser.feed(page, "examples", nowMillis = 1_000)
        assertEquals("https://styles.redditmedia.com/t5_1/styles/communityIcon_x.png?width=128&frame=1", feed.avatarUrl)
        assertEquals("https://styles.redditmedia.com/t5_1/styles/banner_l.png", feed.bannerUrl)
        assertEquals("Examples & more, for everyone.", feed.bio)
        assertTrue(feed.posts.all { it.avatarUrl == feed.avatarUrl })
    }

    @Test
    fun `a sub without a banner has none, and the header picture gives the icon`() {
        val page = SUB_HEADER.replace("BANNER_STYLE", "").replace(Regex("<reddit-page-data[^>]*></reddit-page-data>"), "")
        assertNull(RedditParser.subBanner(page))
        assertEquals("https://b.thumbs.redditmedia.com/header.png", RedditParser.subIcon(page))
        assertNull(RedditParser.subIcon(LISTING))
        // A post's sub icon in a listing of many subs is not the page's.
        val listing = page.replace("community-icon-t5_1", "community-icon-t5_9")
        assertNull(RedditParser.subIcon(listing))
        assertNull(RedditParser.feed(LISTING, "examples", nowMillis = 1_000).posts.first().avatarUrl)
    }

    @Test
    fun `a banner named only in the page data is found, never another sub's`() {
        val page = SUB_HEADER.replace("BANNER_STYLE", "") +
            "<x data=\"https://styles.redditmedia.com/t5_2/styles/bannerBackgroundImage_other.png\"></x>" +
            "<x data=\"{&quot;banner&quot;:&quot;https://styles.redditmedia.com/t5_1/styles/bannerBackgroundImage_mine.png?width=4000&amp;s=1&quot;}\"></x>"
        assertEquals("https://styles.redditmedia.com/t5_1/styles/bannerBackgroundImage_mine.png", RedditParser.subBanner(page))
    }

    @Test
    fun `the next page is the more posts partial, not the side column`() {
        assertEquals(
            "/svc/shreddit/community-more-posts/best/?after=dDNf&t=DAY&name=Examples",
            RedditParser.nextPage(LISTING)
        )
        assertNull(RedditParser.nextPage("<faceplate-partial src=\"/svc/shreddit/feeds/subreddit-right-rail?name=Examples\"></faceplate-partial>"))
    }

    @Test
    fun `Popular keeps its own name and continues in its country`() {
        assertEquals("r/popular", RedditParser.feed(LISTING, "popular", nowMillis = 1_000).displayName)
        assertEquals(
            "/svc/shreddit/feeds/popular-feed?after=dDNf&cursor=dDNf&sort=TOP&t=DAY&geo_filter=FR",
            RedditParser.nextPage("<faceplate-partial src=\"/svc/shreddit/feeds/popular-feed?after=dDNf&amp;cursor=dDNf&amp;sort=TOP&amp;t=DAY&amp;geo_filter=FR\"></faceplate-partial>")
        )
    }

    // Ktor's takeFromUnsafe reads "@" as the end of a user name and "\" as a delimiter, "//" as an authority:
    // https://github.com/ktorio/ktor/blob/main/ktor-http/common/src/io/ktor/http/URLParser.kt#takeFromUnsafe
    @Test
    fun `a next page cursor never names another host`() {
        fun partial(src: String) = "<faceplate-partial src=\"$src\"></faceplate-partial>"
        listOf(
            "@evil.example/svc/shreddit/feeds/x?after=1",
            ".evil.example/svc/shreddit/feeds/x?after=1",
            "//evil.example/svc/shreddit/feeds/x?after=1",
            "/\\evil.example/svc/shreddit/feeds/x?after=1",
            "/svc/shreddit/feeds/x?after=1\\@evil.example",
            "svc/shreddit/feeds/x?after=1",
            "/svc/shreddit/feeds/x?after=1\u0007",
            "/svc/shreddit/feeds/x?after=1\n"
        ).forEach { assertNull(it, RedditParser.nextPage(partial(it))) }
        // A refused partial leaves the next one a chance.
        assertEquals(
            "/svc/shreddit/feeds/y?after=2",
            RedditParser.nextPage(partial("@evil.example/svc/shreddit/feeds/x?after=1") + partial("/svc/shreddit/feeds/y?after=2"))
        )
        // The real partials still give their cursor, and the address built from it is Reddit's.
        assertTrue(RedditHost.owns("https://${RedditParser.HOST}${RedditParser.nextPage(LISTING)}"))
    }

    // Character references of the HTML standard (named character references, numeric: a code point up to 10FFFF):
    // https://github.com/w3c/html/blob/master/sections/syntax.include
    @Test
    fun `a character reference that is no character stays as it was written`() {
        assertEquals("&#1114112; &#xFFFFFFFF; &#99999999999; A", RedditParser.decode("&#1114112; &#xFFFFFFFF; &#99999999999; &#65;"))
        assertEquals(String(Character.toChars(0x1F600)), RedditParser.decode("&#x1F600;"))
    }

    // Found by the fuzz reading: bannerStyle's lastIndexOf('<') is -1 when no tag precedes the block.
    @Test
    fun `a banner block at the very start of a page is read, not thrown at`() {
        val note = RedditParser.headerNote("id=\"subreddit-banner-img\" style=\"--small-banner:x\">")
        assertTrue(note, "banner style \"--small-banner:x\"" in note)
    }

    // Catastrophic backtracking of nested quantifiers on a tag cut off before its ">" (OWASP, ReDoS):
    // https://owasp.org/www-community/attacks/Regular_expression_Denial_of_Service_-_ReDoS
    @Test
    fun `a tag with many quoted attributes and no end is read in no time`() {
        val flood = "<shreddit-post" + " a=\"b c d\"".repeat(60)
        val started = System.nanoTime()
        assertTrue(RedditParser.posts(flood).isEmpty())
        assertTrue(RedditParser.comments(flood.replace("shreddit-post", "shreddit-comment"), "examples").isEmpty())
        assertTrue("took ${(System.nanoTime() - started) / 1_000_000} ms", System.nanoTime() - started < 2_000_000_000L)
    }

    // Quadratic scans: a regex retried from every position of a long run (RedditParserFuzzTest, iteration 1310 took 110 s).
    // https://owasp.org/www-community/attacks/Regular_expression_Denial_of_Service_-_ReDoS
    @Test
    fun `a very long attribute, a flood of open brackets and a flood of open tags are read in no time`() {
        val started = System.nanoTime()
        val longValue = "<reddit-page-data data=\"" + "A".repeat(300_000) + "\"></reddit-page-data>"
        assertNull(RedditParser.subIcon(longValue))
        val longName = "<shreddit-post id=\"t3_aaa111\" subreddit-name=\"x\" " + "A".repeat(300_000) + "=\"1\"></shreddit-post>"
        assertTrue(RedditParser.posts(longName).isNotEmpty())
        val brackets = "<".repeat(300_000)
        assertTrue(RedditParser.describe(brackets).isNotEmpty())
        assertTrue(RedditParser.tags("<img ".repeat(100_000), "img").isEmpty())
        assertTrue(RedditParser.comments("<shreddit-comment ".repeat(100_000), "examples").isEmpty())
        assertTrue("took ${(System.nanoTime() - started) / 1_000_000} ms", System.nanoTime() - started < 2_000_000_000L)
    }

    @Test
    fun `reads a post page with its text and its whole comment tree`() {
        val conversation = RedditParser.conversation(POST_PAGE)!!
        val main = conversation.main!!
        assertEquals("A question\n\nFirst paragraph with a link.\n\nSecond paragraph.", main.text)
        assertEquals(
            listOf("t1_c1 0", "t1_c2 1", "t1_c3 2", "more 1 Y3Vyc29yMQ==", "t1_c4 0", "more 0 Y3Vyc29yMg== 75"),
            conversation.comments.map { it.describe() }
        )
        val first = (conversation.comments[0] as CommentLine.Reply).post
        assertEquals("u/alpha", first.authorName)
        assertEquals("A first answer & more", first.text)
        assertEquals(listOf("https://example.org/source"), first.links)
        assertEquals(60, first.stats?.likes)
        val nested = conversation.comments[3] as CommentLine.More
        assertEquals("/svc/shreddit/more-comments/Examples/t3_eee555?sort=CONFIDENCE&startingDepth=1&commentParentPositions=0", nested.path)
        assertTrue((conversation.comments.last() as CommentLine.More).topLevel)
    }

    @Test
    fun `more comments go under the thread they belong to, however Reddit counts depth`() {
        val at = RedditParser.conversation(POST_PAGE)!!.comments[3] as CommentLine.More
        fun answer(depth: Int) = """
            <shreddit-comment author="eps" depth="$depth" permalink="/r/Examples/comments/eee555/comment/c5/" score="3">
              <div id="t1_c5-comment-rtjson-content" slot="comment"><div><p>Loaded later</p></div></div>
              <shreddit-comment author="zeta" depth="${depth + 1}" permalink="/r/Examples/comments/eee555/comment/c6/" score="1">
                <div id="t1_c6-comment-rtjson-content" slot="comment"><div><p>And its answer</p></div></div>
              </shreddit-comment>
            </shreddit-comment>
        """
        assertEquals(listOf("t1_c5 1", "t1_c6 2"), RedditParser.comments(answer(1), "examples", at).map { it.describe() })
        assertEquals(listOf("t1_c5 1", "t1_c6 2"), RedditParser.comments(answer(0), "examples", at).map { it.describe() })
        assertEquals("Loaded later", (RedditParser.comments(answer(0), "examples", at)[0] as CommentLine.Reply).post.text)
    }

    private fun CommentLine.describe() = when (this) {
        is CommentLine.Reply -> "${post.id} $depth"
        is CommentLine.More -> listOfNotNull("more", depth, cursor, remaining).joinToString(" ")
    }

    @Test
    fun `a text post page without its body is told apart`() {
        assertTrue(!RedditParser.bodyMissing(POST_PAGE))
        val bare = POST_PAGE.replace(Regex("(?s)<div slot=\"text-body\">.*?</div></div>"), "")
        assertTrue(RedditParser.bodyMissing(bare))
    }

    // A user's page, cut from the one the Internet Archive saved on 2026-10-22 (user_page.html names it), as the sub page tests above read theirs.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/data/reddit/RedditParserTest.kt#RedditParserTest
    private val USER_PAGE = RedditParserTest::class.java.getResource("/reddit/user_page.html")!!.readText()

    @Test
    fun `a user page gives its header, its comments and its post in the page's order`() {
        val feed = RedditParser.feed(USER_PAGE, RedditLink.userKey("spez"), nowMillis = 1_000)
        assertEquals("user-spez", feed.handle)
        assertEquals("spez", feed.displayName)
        assertEquals(
            "https://styles.redditmedia.com/t5_3k30p/styles/profileIcon_uj015iwx9s7g1.png?frame=1&auto=webp&crop=256%3A256%2Csmart&s=54cdc94b6359f38240017e6737d3c56933e0206b",
            feed.avatarUrl
        )
        // The saved page holds seven comments, then one post (its other shreddit-post-* elements are parts of it).
        assertEquals(
            listOf("t1_p1wosm9", "t1_p1w9sot", "t1_p1w9j2v", "t1_p1vy2h1", "t1_p1vttld", "t1_p1vrya9", "t1_p1vrf3r", "t3_1vgbkge"),
            feed.posts.map { it.id }
        )
        assertEquals(1, feed.posts.count { it.id.startsWith("t3_") })
        assertEquals(7, feed.posts.count { it.kind == PostKind.REPLY })
    }

    @Test
    fun `a user's comment gives its text, the post's title, its thread and its time`() {
        val comments = RedditParser.profileItems(USER_PAGE).filter { it.kind == PostKind.REPLY }
        val first = comments.first()
        assertEquals("That was the thinking. Otherwise it would be easier to just replicate the UI.", first.text)
        assertEquals("Modernizing Reddit’s infrastructure with you", first.quoted?.name)
        assertEquals("https://www.reddit.com/user/spez/comments/1vgbkge/comment/p1wosm9/?context=3", first.permalink)
        assertEquals("u/spez", first.authorName)
        assertEquals(1785954710140L, first.publishedAtMillis)
        // Entities are decoded in the text, the time is each comment's own.
        assertTrue(comments[4].text.startsWith("Yep. We'll work closely with mod teams to test the new tools along side your old tools"))
        assertEquals("I'm sorry what", comments[5].text)
        assertEquals(1785946503911L, comments[6].publishedAtMillis)
        assertTrue(comments.all { it.text.isNotBlank() && it.quoted?.name == "Modernizing Reddit’s infrastructure with you" && it.publishedAtMillis > 0 })
        assertEquals("t3_1vgbkge", RedditLink.threadIdOf(first.permalink))
    }

    @Test
    fun `a user's post is read as a post, on the user's own profile`() {
        val post = RedditParser.feed(USER_PAGE, RedditLink.userKey("spez"), nowMillis = 1_000).posts.last()
        assertEquals("t3_1vgbkge", post.id)
        assertEquals("u/spez", post.authorName)
        assertEquals("Modernizing Reddit’s infrastructure with you", post.text.substringBefore("\n"))
        assertEquals("https://www.reddit.com/user/spez/comments/1vgbkge/modernizing_reddits_infrastructure_with_you/", post.permalink)
        assertEquals(357, post.stats?.likes)
        assertEquals(480, post.stats?.replies)
        assertTrue(post.publishedAtMillis > 0)
    }

    @Test
    fun `a user page's next page is the profile partial, on Reddit's own host`() {
        val next = RedditParser.nextPage(USER_PAGE)!!
        assertEquals(
            "/svc/shreddit/profiles/profile_overview-more-posts/new/?after=dDNfMXZnYmtnZQ%3D%3D&name=spez&navigationSessionId=5331618e-1baf-4f73-9440-46d1b4a00afe&feedLength=8",
            next
        )
        assertTrue(RedditHost.owns("https://${RedditParser.HOST}$next"))
        assertEquals(next, RedditParser.feed(USER_PAGE, RedditLink.userKey("spez"), nowMillis = 1_000).nextCursor)
    }

    @Test
    fun `a page of a user without a header keeps the name asked and has no icon`() {
        val feed = RedditParser.feed("<p>nothing</p>", RedditLink.userKey("quiet-one"), nowMillis = 1_000)
        assertEquals("quiet-one", feed.displayName)
        assertNull(feed.avatarUrl)
        assertNull(RedditParser.profileName("<p>nothing</p>"))
        assertTrue(feed.posts.isEmpty())
    }

    @Test
    fun `a page without a post is no conversation`() {
        assertNull(RedditParser.conversation("<html><body>blocked</body></html>"))
        assertNotNull(RedditParser.conversation(POST_PAGE))
    }

    @Test
    fun `a page without posts is described by its title and first words`() {
        val page = "<html><head><title>Check &amp; wait</title><script>var x = 1;</script></head>" +
            "<body><div>Please  wait</div><p>while we check</p></body></html>"
        assertEquals(
            "title \"Check & wait\", 0 post elements, 0 Reddit elements, text \"Check & wait Please wait while we check\"",
            RedditParser.describe(page)
        )
    }

    @Test
    fun `tells Reddit's browser check page from a sub page`() {
        val check = "<title>Reddit</title><form hidden method=\"GET\" action=\"/r/examples/\">" +
            "<input type=\"hidden\" name=\"solution\" /><input type=\"hidden\" name=\"js_challenge\" value=\"1\"/></form>"
        assertTrue(RedditParser.isCheckPage(check))
        assertTrue(!RedditParser.isCheckPage(LISTING))
    }

    @Test
    fun `reads a post whose attributes hold a raw greater than sign`() {
        val page = "<shreddit-post class=\"[&>*]:block\" is-embeddable=\"\" id=\"t3_fff666\" post-title=\"a > b\" " +
            "subreddit-name=\"Examples\" post-type=\"text\" permalink=\"/r/Examples/comments/fff666/a/\"></shreddit-post>"
        val post = RedditParser.posts(page).single()
        assertEquals("t3_fff666", post.id)
        assertEquals("a > b", post.text)
    }

    // Reduced shapes of Reddit's marks as its logged out pages write them (requests.md point 60), neutral words only:
    // the bare `nsfw` and `spoiler` attributes of a post's element, on their own line of a multi-line tag or last
    // before its >, the community's isNsfw in its page data, a comment's inline `<shreddit-spoiler>`.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/reddit/RedditParser.kt#RedditParser
    private fun marked(id: String, marks: String, title: String = "A plain title", last: Boolean = false): String {
        val head = "<shreddit-post permalink=\"/r/Examples/comments/$id/a/\" id=\"t3_$id\"\n" +
            "  class=\"block relative\"\n"
        val tail = "  post-title=\"$title\" post-type=\"text\" subreddit-name=\"Examples\"\n" +
            "  subreddit-prefixed-name=\"r/Examples\" author=\"someone\""
        return if (last) "$head$tail $marks>\n</shreddit-post>" else "$head     $marks\n$tail>\n</shreddit-post>"
    }

    @Test
    fun `a post's bare nsfw and spoiler attributes are its marks, in the middle of the tag or last`() {
        val nsfw = RedditParser.posts(marked("m1", "nsfw")).single()
        assertTrue(nsfw.sensitive)
        assertTrue(!nsfw.spoiler)
        val spoiler = RedditParser.posts(marked("m2", "spoiler", last = true)).single()
        assertTrue(spoiler.spoiler)
        assertTrue(!spoiler.sensitive)
        val both = RedditParser.posts(marked("m3", "spoiler nsfw")).single()
        assertTrue(both.sensitive && both.spoiler)
        val bothLast = RedditParser.posts(marked("m4", "nsfw\n  spoiler", last = true)).single()
        assertTrue(bothLast.sensitive && bothLast.spoiler)
        val neither = RedditParser.posts(marked("m5", "is-desktop-viewport")).single()
        assertTrue(!neither.sensitive && !neither.spoiler)
    }

    @Test
    fun `a title that says nsfw or spoiler marks nothing`() {
        val post = RedditParser.posts(marked("m6", "is-embeddable", title = "nsfw spoiler is only words here")).single()
        assertEquals("nsfw spoiler is only words here", post.text)
        assertTrue(!post.sensitive && !post.spoiler)
        // Nor an attribute whose name only holds the word, as Reddit's is-post-nsfw on another element.
        val other = RedditParser.posts(marked("m7", "is-post-nsfw data-spoiler=\"x\"")).single()
        assertTrue(!other.sensitive && !other.spoiler)
        // An explicit false is no mark.
        assertTrue(!RedditParser.posts(marked("m8", "nsfw=\"false\"")).single().sensitive)
    }

    // The walk of bare attributes reads each character once (\G): a flood of bare names, of marks in quoted values,
    // with or without the tag's end, as the ReDoS cases above.
    // https://owasp.org/www-community/attacks/Regular_expression_Denial_of_Service_-_ReDoS
    @Test
    fun `a flood of bare attributes and of marks inside values is read in no time`() {
        val started = System.nanoTime()
        // 2,000 names: far more than any tag of Reddit's holds. tags()' own attribute loop recurses once per attribute in
        // java.util.regex, so a tag of a hundred thousand attributes overflows the stack (caught by RedditApi.readPage).
        val bare = "<shreddit-post id=\"t3_aaa111\" subreddit-name=\"x\"" + " nsfw spoiler".repeat(1_000) + "></shreddit-post>"
        assertTrue(RedditParser.posts(bare).single().let { it.sensitive && it.spoiler })
        val quoted = "<shreddit-post id=\"t3_aaa111\" subreddit-name=\"x\" post-title=\"" + "nsfw ".repeat(100_000) + "\"></shreddit-post>"
        assertTrue(RedditParser.posts(quoted).single().let { !it.sensitive && !it.spoiler })
        assertTrue(RedditParser.posts("<shreddit-post" + " nsfw a=\"b spoiler\"".repeat(60)).isEmpty())
        val spoilers = "<div id=\"t1_s1-comment-rtjson-content\">" + "<shreddit-spoiler>x".repeat(50_000) + "</div>"
        RedditParser.comments("<shreddit-comment permalink=\"/r/x/comments/a/comment/s1/\">$spoilers</shreddit-comment>", "x")
        assertTrue("took ${(System.nanoTime() - started) / 1_000_000} ms", System.nanoTime() - started < 2_000_000_000L)
    }

    @Test
    fun `the listing without marks reads as before`() {
        assertTrue(RedditParser.posts(LISTING).none { it.sensitive || it.spoiler })
    }

    @Test
    fun `a community's page data isNsfw marks it and every post of its page`() {
        fun page(value: String) = "<reddit-page-data data=\"{&quot;subreddit&quot;:{&quot;id&quot;:&quot;t5_1&quot;," +
            "&quot;isQuarantined&quot;:false,&quot;isNsfw&quot;:$value,&quot;name&quot;:&quot;Examples&quot;}}\"></reddit-page-data>\n" +
            marked("m9", "is-embeddable")
        val marked = RedditParser.feed(page("true"), "examples", nowMillis = 1_000)
        assertTrue(marked.sensitive)
        assertTrue(marked.posts.single().sensitive)
        val plain = RedditParser.feed(page("false"), "examples", nowMillis = 1_000)
        assertTrue(!plain.sensitive)
        assertTrue(!plain.posts.single().sensitive)
        // A post page of a community marked sensitive marks the conversation and its post.
        val conversation = RedditParser.conversation(page("true"))!!
        assertTrue(conversation.sensitive)
        assertTrue(conversation.main!!.sensitive)
        assertTrue(!RedditParser.conversation(page("false"))!!.sensitive)
        // No page data, no mark.
        assertTrue(!RedditParser.feed(LISTING, "examples", nowMillis = 1_000).sensitive)
    }

    @Test
    fun `a comment's inline spoiler is kept as a run of its text`() {
        val page = """
            <shreddit-comment created="2026-09-28T09:30:00.000000+0000" author="alpha" depth="0"
              permalink="/r/Examples/comments/eee555/comment/s1/" score="3">
              <div id="t1_s1-comment-rtjson-content" slot="comment"><div>
                <p>Before <shreddit-spoiler
                >the hidden part</shreddit-spoiler
              > and after</p>
              </div></div>
            </shreddit-comment>
        """.trimIndent()
        val comment = (RedditParser.comments(page, "examples").single() as CommentLine.Reply).post
        assertEquals("Before the hidden part and after", comment.text)
        val run = comment.spoilerRuns.single()
        assertEquals("the hidden part", comment.text.substring(run.start, run.end))
        // A comment without one has no run.
        val plain = (RedditParser.conversation(POST_PAGE)!!.comments.first() as CommentLine.Reply).post
        assertTrue(plain.spoilerRuns.isEmpty())
    }

    // The golden pages are shared with RedditParserFuzzTest.
    companion object {
        val LISTING = """
            <shreddit-subreddit-header name="Examples" prefixed-name="r/Examples"></shreddit-subreddit-header>
            <shreddit-post permalink="/r/Examples/comments/aaa111/a_title/" content-href="https://example.org/article"
              comment-count="65" created-timestamp="2026-09-28T20:15:33.123000+0000" domain="example.org" id="t3_aaa111"
              post-title="A title with an &amp; and a quote&#39;s mark" post-type="link" score="327"
              subreddit-prefixed-name="r/Examples" author="someone" subreddit-name="Examples">
              <img src="https://styles.redditmedia.com/t5_1/styles/profileIcon.png" alt="u/someone avatar">
              <img src="https://external-preview.redd.it/article.jpeg?width=140&amp;height=78&amp;auto=webp&amp;s=abc" alt="r/Examples - A title">
            </shreddit-post>
            <shreddit-post permalink="/r/Examples/comments/bbb222/a_picture/" content-href="https://i.redd.it/picture.jpeg"
              comment-count="3" created-timestamp="2026-09-28T13:45:00.198000+0000" domain="i.redd.it" id="t3_bbb222"
              post-title="A picture" post-type="image" score="11" subreddit-prefixed-name="r/Examples"
              author="other" subreddit-name="Examples">
            </shreddit-post>
            <shreddit-post permalink="/r/Examples/comments/ccc333/a_video/" content-href="https://v.redd.it/v1"
              comment-count="0" created-timestamp="2026-09-28T12:00:00.000000+0000" domain="v.redd.it" id="t3_ccc333"
              post-title="A video" post-type="video" score="4" subreddit-prefixed-name="r/Examples"
              author="third" subreddit-name="Examples">
              <shreddit-player src="https://v.redd.it/v1/HLSPlaylist.m3u8?f=hd&amp;v=1" post-id="t3_ccc333"
                poster="https://external-preview.redd.it/poster.jpg"
                packaged-media-json="{&quot;playbackMp4s&quot;:{&quot;permutations&quot;:[{&quot;source&quot;:{&quot;dimensions&quot;:{&quot;height&quot;:220},&quot;url&quot;:&quot;https://packaged-media.redd.it/v1/pb/m2-res_220p.mp4?e=1&quot;}},{&quot;source&quot;:{&quot;dimensions&quot;:{&quot;height&quot;:720},&quot;url&quot;:&quot;https://packaged-media.redd.it/v1/pb/m2-res_720p.mp4?e=1&quot;}}]}}"></shreddit-player>
            </shreddit-post>
            <shreddit-post permalink="/r/Examples/comments/ddd444/only_a_title/" comment-count="9"
              created-timestamp="2026-09-27T08:00:00.000000+0000" id="t3_ddd444" post-title="Only a title here"
              post-type="text" score="2" subreddit-prefixed-name="r/Examples" author="fourth" subreddit-name="Examples">
            </shreddit-post>
            <faceplate-partial src="/svc/shreddit/feeds/subreddit-right-rail?name=Examples&amp;refresh=1"></faceplate-partial>
            <faceplate-partial src="/svc/shreddit/community-more-posts/best/?after=dDNf&amp;t=DAY&amp;name=Examples"></faceplate-partial>
        """.trimIndent()

        val POST_PAGE = """
            <shreddit-post permalink="/r/Examples/comments/eee555/a_question/" comment-count="3"
              created-timestamp="2026-09-28T09:00:00.000000+0000" id="t3_eee555" post-title="A question" post-type="text"
              score="12" subreddit-prefixed-name="r/Examples" author="asker" subreddit-name="Examples">
              <div slot="text-body"><div id="t3_eee555-post-rtjson-content" class="md">
                <p>First paragraph with <a href="https://example.org">a link</a>.</p>
                <p>Second paragraph.</p>
              </div></div>
            </shreddit-post>
            <shreddit-comment created="2026-09-28T09:30:00.000000+0000" author="alpha" depth="0"
              permalink="/r/Examples/comments/eee555/comment/c1/" score="60">
              <div slot="commentMeta">alpha</div>
              <div id="t1_c1-comment-rtjson-content" slot="comment"><div id="t1_c1-post-rtjson-content">
                <p>A first answer &amp; <a href="https://example.org/source">more</a></p>
              </div></div>
              <div slot="actionRow"></div>
              <shreddit-comment created="2026-09-28T09:40:00.000000+0000" author="beta" depth="1"
                permalink="/r/Examples/comments/eee555/comment/c2/" score="5">
                <div id="t1_c2-comment-rtjson-content" slot="comment"><div><p>A reply</p></div></div>
                <shreddit-comment created="2026-09-28T09:50:00.000000+0000" author="gamma" depth="2"
                  permalink="/r/Examples/comments/eee555/comment/c3/" score="1">
                  <div id="t1_c3-comment-rtjson-content" slot="comment"><div><p>Deeper</p></div></div>
                </shreddit-comment>
              </shreddit-comment>
              <div id="comment-children">
                <faceplate-partial class="more-comments-partial" loading="action" src="/svc/shreddit/more-comments/Examples/t3_eee555?sort=CONFIDENCE&amp;startingDepth=1&amp;commentParentPositions=0" method="post" slot="children">
                  <input type="hidden" name="cursor" value="Y3Vyc29yMQ==">
                  <button type="button">1 more reply</button>
                </faceplate-partial>
              </div>
            </shreddit-comment>
            <shreddit-comment created="2026-09-28T10:00:00.000000+0000" author="delta" depth="0"
              permalink="/r/Examples/comments/eee555/comment/c4/" score="2">
              <div id="t1_c4-comment-rtjson-content" slot="comment"><div><p>Another answer</p></div></div>
            </shreddit-comment>
            <faceplate-partial name="CommentShareMenu" src="/svc/shreddit/comment-share-menu" loading="programmatic"></faceplate-partial>
            <faceplate-partial class="top-level" id="top-level-more-comments-partial" loading="lazy" src="/svc/shreddit/more-comments/Examples/t3_eee555?top-level=1&amp;comments-remaining=75&amp;commentPositionOffset=2" method="post">
              <input type="hidden" name="cursor" value="Y3Vyc29yMg==">
              <shreddit-loading></shreddit-loading>
            </faceplate-partial>
        """.trimIndent()
    }
}

internal val SUB_HEADER = """
<reddit-page-data data="{&quot;subreddit&quot;:{&quot;id&quot;:&quot;t5_1&quot;,&quot;prefixedName&quot;:&quot;r/Examples&quot;,&quot;name&quot;:&quot;Examples&quot;,&quot;communityIcon&quot;:&quot;https://styles.redditmedia.com/t5_1/styles/communityIcon_x.png?width=128&amp;frame=1&quot;}}"></reddit-page-data>
<shreddit-subreddit-header name="Examples" subreddit-id="t5_1" display-name="Examples" prefixed-name="r/Examples" description="Examples &amp; more, for everyone. " weekly-active-users="4"></shreddit-subreddit-header>
<div class="masthead"><div class="@container"><div id="subreddit-banner-img" class="community-banner relative bg-center" style="BANNER_STYLE"></div></div></div>
<span rpl id="subreddit-icon-img"><img src="https://b.thumbs.redditmedia.com/header.png" alt="" class="mb-0 shreddit-subreddit-icon__icon rounded-full community-icon-t5_1 w-full h-full" width="40" style="color: #11483C;" loading="lazy"></span>
"""
