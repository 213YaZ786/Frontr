package com.frontr.app.data.reddit

import com.frontr.app.core.link.RedditLink
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.PostStats
import com.frontr.app.core.model.QuotedPost
import com.frontr.app.core.model.TextRange
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField

/**
 * Turns the pages Reddit serves a logged out browser into Frontr's models.
 * Pure, tested on pages saved from a phone (September 2026).
 *
 * Reddit's pages carry their data as attributes of their own elements: a post
 * is a `<shreddit-post>` whose attributes hold the title, the author, the
 * score, the counts and the date, a video is the `<shreddit-player>` beside
 * it, a comment is a `<shreddit-comment>`. Text bodies are the only part read
 * from markup, from the block Reddit marks as the post's or the comment's
 * rich text. Nothing else of the page is relied on.
 */
internal object RedditParser {

    const val HOST = "www.reddit.com"

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * A sub's posts from its page or from a further page, and where the next
     * page starts. [name] is the sub as followed.
     */
    fun feed(html: String, name: String, nowMillis: Long): Feed {
        RedditLink.userOfKey(name)?.let { return userFeed(html, name, it, nowMillis) }
        val header = tags(html, "shreddit-subreddit-header").firstOrNull()
        val icon = subIcon(html)
        // A community its page data marks isNsfw: every post of it is marked too, whatever its own element says.
        val sensitive = subSensitive(html)
        // Every post of a sub's page is the sub's, so each wears its icon.
        val posts = posts(html)
            .map { if (icon != null && it.avatarUrl == null) it.copy(avatarUrl = icon) else it }
            .map { if (sensitive && !it.sensitive) it.copy(sensitive = true) else it }
        // Popular gathers many subs: its first post's sub is not its name.
        val display = (if (name.lowercase() in GATHERING) "r/${name.lowercase()}" else null)
            ?: posts.firstOrNull()?.authorName
            ?: header?.get("prefixed-name")
            ?: "r/$name"
        return Feed(
            handle = name.lowercase(),
            displayName = display,
            posts = posts,
            fetchedFromHost = HOST,
            fetchedAtMillis = nowMillis,
            avatarUrl = icon,
            bio = header?.get("description")?.trim()?.takeIf { it.isNotEmpty() },
            nextCursor = nextPage(html),
            bannerUrl = subBanner(html),
            sensitive = sensitive
        )
    }

    // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/data/reddit/RedditParser.kt#feed
    /**
     * A user's page, or a further page of it: the header (name, u/ handle, icon, only on the first page), then the
     * user's posts and comments in the page's own order (Reddit's overview, newest first), and where the next page
     * starts. [key] is the user as kept (RedditLink.userKey), [user] the name as Reddit gives it.
     */
    private fun userFeed(html: String, key: String, user: String, nowMillis: Long): Feed {
        val icon = profileIcon(html)
        val items = profileItems(html).map {
            // A post on the user's own profile belongs to the sub u_<name>, which Reddit shows as u/<name>.
            if (it.id.startsWith("t3_") && it.authorName.startsWith("u_")) it.copy(authorName = "u/" + it.authorName.removePrefix("u_")) else it
        }
        return Feed(
            handle = key,
            displayName = profileName(html) ?: user,
            posts = items,
            fetchedFromHost = HOST,
            fetchedAtMillis = nowMillis,
            avatarUrl = icon,
            nextCursor = nextPage(html)
        )
    }

    /**
     * The name a user's page shows in its header, null on a page without one (a further page, or not a user's).
     * Reddit's h1 holds it among hover cards and icons: only its text is kept.
     */
    fun profileName(html: String): String? {
        val at = html.indexOf("data-testid=\"profile-display-name\"").takeIf { it >= 0 } ?: return null
        val start = html.indexOf('>', at) + 1
        val end = html.indexOf("</h1>", start).takeIf { it > 0 } ?: return null
        return decode(html.substring(start, end).replace(Regex("(?is)<(script|style|template)\\b.*?</\\1>"), " ").replace(Regex("<[^<>]+>"), " "))
            .replace(Regex("\\s+"), " ").trim().takeIf { it.isNotEmpty() }
    }

    /** The user's icon, the header's img#profile-icon. */
    fun profileIcon(html: String): String? =
        tags(html, "img").firstOrNull { it["id"] == "profile-icon" }?.get("src")?.takeIf { it.startsWith("https://") }

    /**
     * The posts and the comments of a user's page, in the order the page holds them. A post is read as any post,
     * a comment from its `<shreddit-profile-comment>`: the part up to the next such element is its own.
     */
    fun profileItems(html: String): List<Post> {
        val found = tagRuns(html, PROFILE_TAG)
        val seen = mutableSetOf<String>()
        return found.mapIndexedNotNull { i, m ->
            val a = attributes(m.attributes)
            val item = if (m.name.equals("shreddit-post", ignoreCase = true)) {
                post(a, html, body = null)
            } else {
                profileComment(a, html.substring(m.last + 1, found.getOrNull(i + 1)?.first ?: html.length))
            }
            item?.takeIf { seen.add(it.id) }
        }
    }

    /**
     * One comment of a user's page as a reply: its text, the title of the post it is on (in [Post.quoted]), the thread's
     * address and the sub (or u/ profile) the thread is in, read from that address. [part] is the markup of the
     * comment, up to the next element. The text sits in the div Reddit marks as rich text (its id has no comment id
     * in front on this page), read as a comment of a post's page.
     */
    private fun profileComment(a: Map<String, String>, part: String): Post? {
        val id = a["comment-id"]?.takeIf { it.startsWith("t1_") } ?: return null
        val href = a["href"]?.takeIf { it.startsWith("/") } ?: return null
        val title = H2_LINK.find(part)?.groupValues?.get(1)?.let(::decode)?.trim().orEmpty()
        val where = COMMENT_SUB.find(href)?.let { (if (it.groupValues[1] == "r") "r/" else "u/") + it.groupValues[2] }.orEmpty()
        val at = tags(part, "shreddit-overflow-menu").firstOrNull()?.get("comment-created-timestamp")
        val permalink = "https://$HOST$href"
        // Its inline spoilers are covered as a thread's comments are (spoilerText).
        val (text, runs) = spoilerText(richText(part, "-post-rtjson-content", spoilers = true).orEmpty())
        return Post(
            id = id,
            authorHandle = where.lowercase(),
            authorName = where,
            spoilerRuns = runs,
            text = text,
            links = richLinks(part, "-post-rtjson-content"),
            publishedAtMillis = at?.let(::millis) ?: 0L,
            permalink = permalink,
            kind = PostKind.REPLY,
            // In Reddit's spelling, as the card's header names it (point 103).
            quoted = QuotedPost(handle = where, name = title, text = "", permalink = permalink)
        )
    }

    /**
     * The sub's icon, as its page names it: in the page data Reddit keeps
     * for its own scripts, else on the icon picture of the sub's header.
     * Only a sub's first page has it, further pages do not.
     */
    fun subIcon(html: String): String? {
        val fromData = pageSubreddit(html)?.let { (it["communityIcon"] as? JsonPrimitive)?.content }
        // A listing of many subs shows each post's sub icon with the same
        // class: only the one marked with this sub's own id is its icon.
        val fromHeader = subId(html)?.let { id ->
            tags(html, "img").firstOrNull { "community-icon-$id" in it["class"].orEmpty().split(' ') }?.get("src")
        }
        return (fromData ?: fromHeader)?.takeIf { it.startsWith("https://") }
    }

    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/reddit/RedditParser.kt#subIcon
    // (its read of the page data's subreddit object, split out so the icon and the mark read the same object;
    // subIcon itself stays above, its header img fallback unchanged).
    /** The `subreddit` object of the page data Reddit keeps for its own scripts, on a sub's page or a post's. */
    private fun pageSubreddit(html: String): JsonObject? =
        tags(html, "reddit-page-data").firstNotNullOfOrNull { it["data"] }
            ?.let { runCatching { json.parseToJsonElement(it) as? JsonObject }.getOrNull() }
            ?.let { it["subreddit"] as? JsonObject }

    /**
     * Whether the page's community is marked sensitive: `isNsfw` true in its page data (seen on a logged out page,
     * `&quot;isNsfw&quot;:true` once decoded; "true" as a string reads the same). A missing key or another value
     * reads as not marked.
     */
    fun subSensitive(html: String): Boolean =
        (pageSubreddit(html)?.get("isNsfw") as? JsonPrimitive)?.content.equals("true", ignoreCase = true)

    /**
     * The sub's banner: the picture the header block's style points at,
     * several sizes named as custom properties, the largest taken. The style
     * is empty on a sub without a banner. Else a banner file of this very sub
     * named anywhere in the page, where Reddit's own data keeps it,
     * without the size query, which only works signed.
     */
    fun subBanner(html: String): String? {
        val urls = BANNER_URL.findAll(bannerStyle(html).orEmpty()).map { it.groupValues[1] to it.groupValues[2] }.toList()
        val styled = BANNER_SIZES.firstNotNullOfOrNull { size -> urls.firstOrNull { it.first == size }?.second }
            ?: urls.firstOrNull()?.second
        val named = subId(html)?.let { id -> Regex("https://styles\\.redditmedia\\.com/$id/styles/bannerBackgroundImage_[^\"'&\\s)?]+").find(html)?.value }
        return (styled?.trim('\'', '"', ' ') ?: named)?.takeIf { it.startsWith("https://") }
    }

    /** What a sub's page gave for its header, for the activity log. */
    fun headerNote(html: String): String =
        "icon ${if (subIcon(html) != null) "found" else "missing"}, " +
            "banner ${subBanner(html) ?: "none"}, banner style \"${bannerStyle(html)?.take(TEXT_LIMIT) ?: "no banner block"}\""

    private fun bannerStyle(html: String): String? {
        val at = html.indexOf("id=\"subreddit-banner-img\"").takeIf { it >= 0 } ?: return null
        val open = html.lastIndexOf('<', at).coerceAtLeast(0)
        val close = html.indexOf('>', at).takeIf { it > 0 } ?: return null
        return attributes(html.substring(open, close))["style"]
    }

    private fun subId(html: String): String? =
        tags(html, "shreddit-subreddit-header").firstNotNullOfOrNull { it["subreddit-id"] }?.takeIf { it.matches(Regex("t5_[a-z0-9]+")) }

    fun posts(html: String): List<Post> = tags(html, "shreddit-post").mapNotNull { post(it, html, body = null) }

    /**
     * Where the next page of posts is loaded from: the partial a browser
     * fetches when the reader nears the end. Null at the end of the sub.
     * Only a path of Reddit's own host (RedditHost.isPath).
     */
    fun nextPage(html: String): String? =
        tags(html, "faceplate-partial")
            .mapNotNull { it["src"] }
            .firstOrNull { ("more-posts" in it || "/feeds/" in it) && "after=" in it && "right-rail" !in it && RedditHost.isPath(it) }

    /**
     * A short account of a page that gave no posts, for the activity log:
     * its title, how many post elements and Reddit elements it holds, and the
     * start of its visible text, which is where a check page or a notice says
     * what it is. Nothing of the reader is in it.
     */
    fun describe(html: String): String {
        val title = Regex("<title[^<>]*>([^<]*)</title>", RegexOption.IGNORE_CASE).find(html)
            ?.groupValues?.get(1)?.let(::decode)?.trim().orEmpty()
        val posts = Regex("<shreddit-post[\\s>]").findAll(html).count()
        val reddit = Regex("<(shreddit|faceplate)-").findAll(html).count()
        val text = decode(
            html.replace(Regex("(?is)<(script|style|template)\\b.*?</\\1>"), " ")
                .replace(Regex("<[^<>]+>"), " ")
        ).replace(Regex("\\s+"), " ").trim()
        return "title \"${title.take(TITLE_LIMIT)}\", $posts post elements, $reddit Reddit elements, " +
            "text \"${text.take(TEXT_LIMIT)}\""
    }

    /**
     * Whether this is the page Reddit sends a browser it wants to check
     * before showing anything: a form its script fills in and submits.
     */
    fun isCheckPage(html: String): Boolean = "name=\"js_challenge\"" in html

    /**
     * How many different post ids a page of any kind mentions: the new
     * site, old Reddit, the RSS feed or the JSON listing. Tells a page that
     * carries posts Frontr does not read yet from one that carries none.
     */
    fun postIds(body: String): Int = Regex("t3_[a-z0-9]{4,12}\\b").findAll(body).map { it.value }.distinct().count()

    /** A post and its comments, from the post's own page. */
    fun conversation(html: String): Conversation? {
        val tag = tags(html, "shreddit-post").firstOrNull() ?: return null
        val id = tag["id"] ?: return null
        val main = post(tag, html, body = richText(html, "$id-post-rtjson-content"))?.let { it.copy(avatarUrl = it.avatarUrl ?: subIcon(html)) } ?: return null
        val sub = tag["subreddit-name"].orEmpty().lowercase()
        // A post of a community marked sensitive is marked with it, as the posts of its page are (feed).
        val sensitive = main.sensitive || subSensitive(html)
        return Conversation(
            ancestors = emptyList(),
            main = if (sensitive && !main.sensitive) main.copy(sensitive = true) else main,
            continuation = emptyList(),
            comments = comments(html, sub),
            host = HOST,
            sensitive = sensitive
        )
    }

    /**
     * The comment tree of a post's page, or of what a "more comments" call
     * answers, in reading order. Reddit nests each comment's answers inside
     * it, and puts the block that loads a thread's missing answers after the
     * answers it shows, so the page's own order is the tree's.
     *
     * [at] is the line the page answers, when it is one: Reddit may count
     * depth from that point rather than from the post, which puts the
     * answers back under the thread they belong to.
     */
    fun comments(html: String, sub: String, at: CommentLine.More? = null): List<CommentLine> {
        val lines = mutableListOf<CommentLine>()
        // A page read back from the web engine may hold a part twice.
        val seen = mutableSetOf<String>()
        for (m in tagRuns(html, TREE_TAG)) {
            val a = attributes(m.attributes)
            if (m.name.equals("shreddit-comment", ignoreCase = true)) {
                val depth = a["depth"]?.toIntOrNull() ?: at?.depth ?: 0
                comment(a, html, sub)?.takeIf { seen.add(it.id) }?.let { lines.add(CommentLine.Reply(it, depth)) }
            } else {
                more(a, html, m.last)?.takeIf { seen.add(it.cursor) }?.let(lines::add)
            }
        }
        if (at == null) return lines
        val shallowest = lines.minOfOrNull { it.depth } ?: return lines
        val shift = (at.depth - shallowest).coerceAtLeast(0)
        return if (shift == 0) lines else lines.map {
            when (it) {
                is CommentLine.Reply -> it.copy(depth = it.depth + shift)
                is CommentLine.More -> it.copy(depth = it.depth + shift)
            }
        }
    }

    /**
     * A block that loads comments left out of the page: its address, and the
     * cursor its hidden field holds, which the browser sends back with it.
     */
    private fun more(a: Map<String, String>, html: String, end: Int): CommentLine.More? {
        val src = a["src"]?.takeIf { it.startsWith("/svc/shreddit/more-comments/") } ?: return null
        val close = html.indexOf("</faceplate-partial>", end).takeIf { it > 0 } ?: html.length
        val cursor = tags(html.substring(end + 1, close), "input").firstOrNull { it["name"] == "cursor" }?.get("value") ?: return null
        val query = src.substringAfter('?', "").split('&').associate { it.substringBefore('=') to it.substringAfter('=', "") }
        val topLevel = query["top-level"] == "1"
        return CommentLine.More(
            path = src,
            cursor = cursor,
            depth = if (topLevel) 0 else query["startingDepth"]?.toIntOrNull() ?: 1,
            topLevel = topLevel,
            remaining = query["comments-remaining"]?.toIntOrNull()
        )
    }

    /**
     * Whether the page's post is a text post whose body is not in the page:
     * its text block is absent or empty. A text post with nothing but a title
     * has no block either, and the web engine then finds none as well.
     */
    fun bodyMissing(html: String): Boolean {
        val tag = tags(html, "shreddit-post").firstOrNull() ?: return false
        if (tag["post-type"] != "text") return false
        val id = tag["id"] ?: return false
        return richText(html, "$id-post-rtjson-content").isNullOrBlank()
    }

    // Ported from https://github.com/chromium/chromium/blob/main/components/url_formatter/url_formatter.h#kFormatUrlOmitTrailingSlashOnBareHostname
    // A link card's title is the address as a browser shows it: no scheme (kFormatUrlOmitHTTPS), no "www." (StripWWW),
    // and no path when the path is just a slash with no query or ref, so a site's home reads as its bare host.
    // not ported: FormatUrlWithOffsets, FormatUrlWithAdjustments (no offsets are kept), AppendFormattedHost, IDNToUnicode, UnsafeIDNToUnicodeWithDetails, StripMobilePrefix, StripWWWFromHostComponent, GetSkeletons, IsTopDomain, IsDomainAndRegistryATopDomain, LookupSkeletonInTopDomains, MaybeRemoveDiacritics (the card shows the address as Reddit gives it, with no host decoding or spoof check)
    private fun formatUrl(url: String): String {
        val output = stripWWW(url.substringAfter("://"))
        return if (canStripTrailingSlash(url)) output.removeSuffix("/") else output
    }

    private fun stripWWW(host: String): String = host.removePrefix("www.")

    /** Whether the path of [url] is only a slash, with no query or ref after it. */
    private fun canStripTrailingSlash(url: String): Boolean {
        val rest = url.substringAfter("://")
        val path = rest.indexOfFirst { it == '/' || it == '?' || it == '#' }
        return path >= 0 && rest.substring(path) == "/"
    }

    private fun post(a: Map<String, String>, html: String, body: String?): Post? {
        val id = a["id"]?.takeIf { it.startsWith("t3_") } ?: return null
        val sub = a["subreddit-name"] ?: return null
        val title = a["post-title"].orEmpty()
        val type = a["post-type"].orEmpty()
        val href = a["content-href"]
        val domain = a["domain"]
        val media = when {
            type == "video" -> video(html, id)
            type == "image" || type == "gif" || (href != null && isImage(href)) -> href?.let { listOf(MediaItem(it, it, MediaType.PHOTO)) }.orEmpty()
            else -> emptyList()
        }
        val card = if (type == "link" && href != null && media.isEmpty()) {
            LinkCard(
                title = formatUrl(href).take(TITLE_LIMIT),
                description = null,
                destination = domain?.removePrefix("www."),
                imageUrl = a["thumbnail-url"]?.takeIf { it.startsWith("https://") } ?: thumbnail(html, id),
                url = href
            )
        } else {
            null
        }
        return Post(
            id = id,
            authorHandle = sub.lowercase(),
            authorName = a["subreddit-prefixed-name"] ?: "r/$sub",
            text = listOfNotNull(title.takeIf { it.isNotBlank() }, body?.takeIf { it.isNotBlank() }).joinToString("\n\n"),
            links = listOfNotNull(href?.takeIf { type == "link" }),
            publishedAtMillis = a["created-timestamp"]?.let(::millis) ?: 0L,
            permalink = a["permalink"]?.let { "https://$HOST$it" } ?: RedditLink.postUrl(id),
            // The author is shown beside the sub, see PostCard.
            relatedHandle = a["author"]?.takeIf { it.isNotBlank() },
            media = media,
            card = card,
            stats = PostStats(replies = a["comment-count"]?.toIntOrNull(), likes = a["score"]?.toIntOrNull()),
            // Reddit's marks are bare attributes of the element (`nsfw`, `spoiler`), which attributes() reads as an
            // empty value (BARE_MARKS). Present with any value but "false", the post is marked; missing, it is not.
            sensitive = a["nsfw"]?.let { !it.trim().equals("false", ignoreCase = true) } ?: false,
            spoiler = a["spoiler"]?.let { !it.trim().equals("false", ignoreCase = true) } ?: false
        )
    }

    private fun comment(a: Map<String, String>, html: String, sub: String): Post? {
        val permalink = a["permalink"] ?: return null
        val id = permalink.trimEnd('/').substringAfterLast('/').takeIf { it.isNotBlank() } ?: return null
        val author = a["author"].orEmpty()
        val (text, runs) = spoilerText(richText(html, "t1_$id-comment-rtjson-content", spoilers = true).orEmpty())
        return Post(
            id = "t1_$id",
            authorHandle = sub,
            authorName = if (author.isBlank()) "[deleted]" else "u/$author",
            text = text,
            links = richLinks(html, "t1_$id-comment-rtjson-content"),
            publishedAtMillis = a["created"]?.let(::millis) ?: 0L,
            permalink = "https://$HOST$permalink",
            stats = PostStats(likes = a["score"]?.toIntOrNull()),
            spoilerRuns = runs
        )
    }

    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/reddit/RedditParser.kt#comment
    // (a comment's text, read through richText with the inline spoilers' ends marked).
    /**
     * A comment's marked text as its text and the runs to cover: an opening marker starts a run, a closing one ends
     * it; a run left open ends with the text, a stray close is dropped. One pass over the text.
     */
    private fun spoilerText(text: String): Pair<String, List<TextRange>> {
        // Most comments hold none: no copy then.
        if (text.indexOf(SPOILER_OPEN) < 0 && text.indexOf(SPOILER_CLOSE) < 0) return text to emptyList()
        val clean = StringBuilder(text.length)
        val runs = mutableListOf<TextRange>()
        var start = -1
        for (c in text) {
            when (c) {
                SPOILER_OPEN -> if (start < 0) start = clean.length
                SPOILER_CLOSE -> if (start >= 0) {
                    if (clean.length > start) runs.add(TextRange(start, clean.length))
                    start = -1
                }
                else -> clean.append(c)
            }
        }
        if (start >= 0 && clean.length > start) runs.add(TextRange(start, clean.length))
        return clean.toString() to runs
    }

    /**
     * A link post's picture: Reddit no longer names it on
     * the post element but draws it as an image inside it, a small preview
     * of the article's own picture. Reddit signs it at that size, a larger
     * one is refused.
     */
    private fun thumbnail(html: String, id: String): String? {
        val at = html.indexOf("id=\"$id\"").takeIf { it >= 0 } ?: return null
        val end = html.indexOf("</shreddit-post>", at).takeIf { it > 0 } ?: html.length
        return Regex("""<img\b[^<>]*\bsrc="(https://(?:external-preview\.redd\.it|preview\.redd\.it|b\.thumbs\.redditmedia\.com)/[^"]+)"""")
            .find(html.substring(at, end))?.groupValues?.get(1)?.let(::decode)
    }

    /**
     * A video: Reddit's player element names the poster and a list of MP4
     * files, one per size. The largest plays and is what gets saved. Reddit
     * signs those addresses for a limited time, so a video in an old saved
     * post may no longer play; the post opens on Reddit then.
     */
    private fun video(html: String, id: String): List<MediaItem> {
        val player = tags(html, "shreddit-player").firstOrNull { it["post-id"] == id } ?: return emptyList()
        val mp4 = player["packaged-media-json"]?.let(::largestMp4)
        val file = mp4 ?: player["src"] ?: return emptyList()
        return listOf(MediaItem(previewUrl = player["poster"] ?: file, downloadUrl = file, type = MediaType.VIDEO))
    }

    private fun largestMp4(packaged: String): String? {
        val root = runCatching { json.parseToJsonElement(packaged) as? JsonObject }.getOrNull() ?: return null
        val permutations = ((root["playbackMp4s"] as? JsonObject)?.get("permutations") as? JsonArray).orEmpty()
        return permutations.mapNotNull { it as? JsonObject }
            .mapNotNull { perm ->
                val source = perm["source"] as? JsonObject ?: return@mapNotNull null
                val url = (source["url"] as? JsonPrimitive)?.content ?: return@mapNotNull null
                val height = ((source["dimensions"] as? JsonObject)?.get("height") as? JsonPrimitive)?.content?.toIntOrNull() ?: 0
                height to url
            }
            .maxByOrNull { it.first }?.second
    }

    /**
     * The text of a rich text block, paragraphs kept, markup dropped. With [spoilers], each inline spoiler
     * (`<shreddit-spoiler>` and its closing tag, which Reddit writes with a line break before its >) is kept as
     * SPOILER_OPEN and SPOILER_CLOSE around its words, for comment() to turn into runs.
     */
    private fun richText(html: String, blockId: String, spoilers: Boolean = false): String? {
        val inner = divInner(html, blockId) ?: return null
        // A marker character already in the page would open or close a run of its own: dropped first, when there is one.
        val marking = spoilers && inner.contains("shreddit-spoiler", ignoreCase = true)
        val block = if (marking && (inner.indexOf(SPOILER_OPEN) >= 0 || inner.indexOf(SPOILER_CLOSE) >= 0)) inner.replace(SPOILER_MARKERS, "") else inner
        val lines = block
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|li|blockquote|h[1-6]|pre)>"), "\n\n")
            // A list item starts with a hyphen, as Reddit's own markdown writes a list (https://www.reddit.com/wiki/markdown), no bullet.
            .replace(Regex("(?i)<li[^<>]*>"), "- ")
        // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/reddit/RedditParser.kt#divInner
        // (its walk: one Matcher, find from where the last tag ended, java.util.regex.Matcher#find
        // https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/regex/Matcher.java#find).
        // The markup is dropped in that one walk, each inline spoiler's tags left as its markers: no more copies of
        // the block than the plain drop makes (RedditParserFuzzTest counts them).
        // not ported: divInner's depth count (here every tag is dropped, none balanced)
        val text = if (!marking) lines.replace(Regex("<[^<>]+>"), "") else {
            val tag = Regex("<[^<>]+>").toPattern().matcher(lines)
            val out = StringBuilder(lines.length)
            var i = 0
            while (tag.find(i)) {
                out.append(lines, i, tag.start())
                // The tag's name read in place, no Matcher or copy per tag: `<shreddit-spoiler` then a character that
                // ends a name (\b), `</shreddit-spoiler` then a space or the > (Reddit breaks the line before it).
                val start = tag.start()
                val nextOpen = lines.getOrElse(start + SPOILER_START.length) { '>' }
                val nextClose = lines.getOrElse(start + SPOILER_END.length) { '>' }
                when {
                    lines.regionMatches(start, SPOILER_START, 0, SPOILER_START.length, ignoreCase = true) &&
                        !(nextOpen.isLetterOrDigit() || nextOpen == '-' || nextOpen == '_') -> out.append(SPOILER_OPEN)
                    lines.regionMatches(start, SPOILER_END, 0, SPOILER_END.length, ignoreCase = true) &&
                        (nextClose.isWhitespace() || nextClose == '>') -> out.append(SPOILER_CLOSE)
                }
                i = tag.end()
            }
            out.append(lines, i, lines.length).toString()
        }
        return decode(text).lines().joinToString("\n") { it.trim() }
            .replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private fun richLinks(html: String, blockId: String): List<String> {
        val inner = divInner(html, blockId) ?: return emptyList()
        return Regex("""<a\b[^<>]*href="(https?://[^"]+)"""").findAll(inner).map { decode(it.groupValues[1]) }.distinct().toList()
    }

    /** What sits inside the div with this id, nested divs balanced. */
    private fun divInner(html: String, id: String): String? {
        val open = html.indexOf("id=\"$id\"").takeIf { it >= 0 } ?: return null
        val start = html.indexOf('>', open) + 1
        var depth = 1
        var i = start
        // One Matcher for the whole walk, its find(start) resetting it each time (java.util.regex.Matcher#find):
        // Kotlin's Regex.find made a Matcher, a MatchResult and a groupValues list per div, about 400 bytes each, so
        // a block of thousands of nested divs read by every comment allocated hundreds of times the page (RedditParserFuzzTest).
        // https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/regex/Matcher.java#find
        val tag = Regex("<(/?)div\\b", RegexOption.IGNORE_CASE).toPattern().matcher(html)
        while (depth > 0) {
            if (!tag.find(i)) return null
            depth += if (tag.end(1) > tag.start(1)) -1 else 1
            i = tag.end()
            if (depth == 0) return html.substring(start, tag.start())
        }
        return null
    }

    /**
     * Every opening tag with this name, as its decoded attributes. Quoted
     * values may hold a raw >, as a page read back from the web engine can.
     * The value group is atomic (?>): a tag cut off before its > would else be
     * tried every way, each quoted value with spaces read as one attribute or
     * as several, twice per attribute (RedditParserFuzzTest, "attribute flood").
     */
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/reddit/RedditParser.kt#tags
    // (the same tag read another way). The one regex's repeated group recursed once per attribute in
    // java.util.regex, so a tag of some 100,000 attributes overflowed the stack. Now each tag's start is found, its
    // attributes walked one after the other with BARE_ATTRIBUTE (anchored, \G), then its end read where the walk
    // stopped. The regex's backtracking never gave fewer attributes than the walk takes (after a whole attribute comes
    // a space and a name, never the tag's end), so every tag reads as before. Each step is a lookingAt on a region,
    // which never scans past where it starts: no failed find runs to the page's end.
    fun tags(html: String, name: String): List<Map<String, String>> {
        val start = Regex("<$name", RegexOption.IGNORE_CASE).toPattern().matcher(html)
        val walk = BARE_ATTRIBUTE.toPattern().matcher(html)
        val end = TAG_END.toPattern().matcher(html)
        val found = ArrayList<Map<String, String>>()
        var from = 0
        while (from <= html.length && start.find(from)) {
            val listStart = start.end()
            var at = listStart
            while (true) {
                walk.region(at, html.length)
                if (!walk.lookingAt()) break
                at = walk.end()
            }
            end.region(at, html.length)
            if (end.lookingAt()) {
                found += attributes(html.substring(listStart, at))
                from = end.end()
            } else {
                from = start.start() + 1
            }
        }
        return found
    }

    // A tag's end after its attributes, as the old regex closed it.
    private val TAG_END = Regex("\\s*/?>")

    private fun attributes(raw: String): Map<String, String> {
        val named = ATTRIBUTE.findAll(raw).associate { it.groupValues[1].lowercase() to decode(it.groupValues[2]) }
        // ATTRIBUTE sees name="value" pairs only. Reddit's marks are bare names (`nsfw`, `spoiler`), so the attribute
        // list is walked once more, one attribute after the other from where the last ended (\G), each value consumed
        // whole: a word inside a quoted value (a title saying nsfw) is never taken for a name. One Matcher for the walk,
        // as divInner's. Only BARE_MARKS are kept, so no other attribute reads differently than before.
        if (BARE_MARKS.none { raw.contains(it, ignoreCase = true) }) return named
        val marks = HashMap<String, String>(named)
        val walk = BARE_ATTRIBUTE.toPattern().matcher(raw)
        while (walk.find()) {
            val name = walk.group(1).lowercase()
            if (walk.start(2) < 0 && name in BARE_MARKS) marks.putIfAbsent(name, "")
        }
        return marks
    }

    private fun isImage(url: String): Boolean {
        val path = url.substringBefore('?').lowercase()
        return IMAGE_EXTENSIONS.any { path.endsWith(it) }
    }

    fun decode(text: String): String = ENTITY.replace(text) { m ->
        val e = m.groupValues[1]
        when {
            e.startsWith("#x") || e.startsWith("#X") -> e.substring(2).toIntOrNull(16)?.takeIf(Character::isValidCodePoint)?.let { String(Character.toChars(it)) } ?: m.value
            e.startsWith("#") -> e.substring(1).toIntOrNull()?.takeIf(Character::isValidCodePoint)?.let { String(Character.toChars(it)) } ?: m.value
            else -> NAMED[e] ?: m.value
        }
    }

    private fun millis(iso: String): Long? = runCatching { OffsetDateTime.parse(iso, TIME).toInstant().toEpochMilli() }.getOrNull()

    private val TIME = DateTimeFormatterBuilder()
        .appendPattern("yyyy-MM-dd'T'HH:mm:ss")
        .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true).optionalEnd()
        .optionalStart().appendOffset("+HHMM", "+0000").optionalEnd()
        .optionalStart().appendOffset("+HH:MM", "Z").optionalEnd()
        .toFormatter()

    /** Reddit's feeds that gather the posts of many subs. */
    private val GATHERING = setOf("popular", "all")

    /** A url(...) in a style, with the property it is set on, if any. */
    private val BANNER_URL = Regex("""(?:(--[a-z-]+)\s*:\s*)?url\(([^)]+)\)""")
    private val BANNER_SIZES = listOf("--large-banner", "--x-large-banner", "--medium-banner", "--small-banner")
    // The start of a thread's two elements; tagRuns walks the rest of each tag.
    private val TREE_TAG = Regex("<(shreddit-comment|faceplate-partial)", RegexOption.IGNORE_CASE)
    // A user's page holds posts and comments in one order: the two elements found in one walk, as TREE_TAG does for a thread.
    private val PROFILE_TAG = Regex("<(shreddit-post|shreddit-profile-comment)", RegexOption.IGNORE_CASE)

    /** One opening tag found by [tagRuns]: its name as written, its attribute list, where it starts and its `>`. */
    private class TagRun(val name: String, val attributes: String, val first: Int, val last: Int)

    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/reddit/RedditParser.kt#tags
    // (the walk tags() now does, for TREE_TAG's and PROFILE_TAG's names). Their old regexes held the same repeated
    // group, recursing once per attribute: a comment's or a profile's tag of 100,000 attributes overflowed the stack.
    // Each tag's start is found, its attributes walked with BARE_ATTRIBUTE (anchored, \G) by lookingAt on a region,
    // then its end read where the walk stopped, so every tag reads as the regex read it, with no recursion and no scan
    // past a step. [start] matches `<` and the name, the name in group 1.
    private fun tagRuns(html: String, start: Regex): List<TagRun> {
        val open = start.toPattern().matcher(html)
        val walk = BARE_ATTRIBUTE.toPattern().matcher(html)
        val end = TAG_END.toPattern().matcher(html)
        val found = ArrayList<TagRun>()
        var from = 0
        while (from <= html.length && open.find(from)) {
            val listStart = open.end()
            var at = listStart
            while (true) {
                walk.region(at, html.length)
                if (!walk.lookingAt()) break
                at = walk.end()
            }
            end.region(at, html.length)
            if (end.lookingAt()) {
                found += TagRun(open.group(1), html.substring(listStart, at), open.start(), end.end() - 1)
                from = end.end()
            } else {
                from = open.start() + 1
            }
        }
        return found
    }
    // The thread's title: the link inside the comment's h2. `[^<>]*` only, as everywhere in this parser.
    private val H2_LINK = Regex("<h2\\b[^<>]*>\\s*<a\\b[^<>]*>([^<>]*)</a>", setOf(RegexOption.IGNORE_CASE))
    // Where a comment's thread is: /r/<sub>/ or /user/<name>/ (a thread on a profile) at the start of its address.
    private val COMMENT_SUB = Regex("^/(r|user)/([A-Za-z0-9_-]+)/")
    // A name starts where no name character precedes it: else every position of a long run of letters (a 100 KB
    // attribute value) is tried as a start and reads the whole run to the end, quadratic (RedditParserFuzzTest).
    private val ATTRIBUTE = Regex("""(?<![a-zA-Z0-9:-])([a-zA-Z][a-zA-Z0-9:-]*)="([^"]*)"""")
    // One attribute of a tag's list, as tags() reads it (a name, then maybe = and a value, the value atomic), anchored
    // where the previous one ended (\G): the walk never scans or retries, each character is read once. Group 2 is the
    // value part, absent for a bare name.
    private val BARE_ATTRIBUTE = Regex("\\G\\s+([^\\s=>/<]+)(=(?>\"[^\"]*\"|'[^']*'|[^\\s<>]+))?")
    // The bare attributes read: Reddit's marks on a post's element, seen on its logged out pages.
    private val BARE_MARKS = setOf("nsfw", "spoiler")
    // A comment's inline spoiler, as the logged out page writes it: `<shreddit-spoiler\n    >words</shreddit-spoiler\n  >`.
    // Read by richText's walk at the start of each tag.
    private const val SPOILER_START = "<shreddit-spoiler"
    private const val SPOILER_END = "</shreddit-spoiler"
    // Two characters of Unicode's private use area, which no page text means, stand for the spoiler's ends while the
    // markup is stripped. One the page writes as an entity is decoded after and reads as a marker: at worst it covers
    // words of that comment until a tap, it never uncovers any.
    private const val SPOILER_OPEN = '' // U+E000, drawn here: ''
    private const val SPOILER_CLOSE = '' // U+E001, drawn here: ''
    private val SPOILER_MARKERS = Regex("[\\uE000\\uE001]")
    private val ENTITY = Regex("&(#?[a-zA-Z0-9]+);")
    private val NAMED = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")
    private val IMAGE_EXTENSIONS = listOf(".jpg", ".jpeg", ".png", ".gif", ".webp")
    private const val TITLE_LIMIT = 80
    private const val TEXT_LIMIT = 200
}
