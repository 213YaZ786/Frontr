package com.frontr.app.core.model

import kotlinx.serialization.Serializable

/**
 * One post, normalised.
 *
 * Every source produces this exact type, which is what lets a source be swapped
 * without the UI knowing. Fields a given source cannot supply stay null rather
 * than being faked, so the UI can hide what it does not have instead of showing
 * a plausible lie.
 */
@Serializable
data class Post(
    val id: String,
    val authorHandle: String,
    val authorName: String,
    val avatarUrl: String? = null,
    val text: String,
    val links: List<String> = emptyList(),
    val publishedAtMillis: Long,
    val permalink: String,
    val kind: PostKind = PostKind.ORIGINAL,
    val relatedHandle: String? = null,
    val isPinned: Boolean = false,
    val media: List<MediaItem> = emptyList(),
    val quoted: QuotedPost? = null,
    val card: LinkCard? = null,
    val stats: PostStats? = null,
    /**
     * Reddit marks the post NSFW (the bare `nsfw` attribute of its element, or a community marked so). With Settings'
     * Sensitive communities off (the default) Frontr never shows it (FeedRepository leaves it out); on, it comes in and
     * is stored, its body, media and card under PostCard's pane until Show, its community's letter for an avatar.
     * False by default, so a post stored before the mark was read still decodes.
     */
    val sensitive: Boolean = false,
    /** Reddit marks the post a spoiler: its title shows, its body, media and card wait for a tap (PostCard's ContentHider). */
    val spoiler: Boolean = false,
    /** A comment's inline spoilers (`<shreddit-spoiler>`), as character ranges of [text], covered until a tap. */
    val spoilerRuns: List<TextRange> = emptyList()
) {
    /**
     * The same post seen again. The stored post keeps its identity, which
     * includes how it reached the feed (a repost, a pin), and takes the newer
     * counts, since replies and likes move. A post that was not stored with
     * its avatar or its embeds takes them too.
     */
    fun mergedWith(fresh: Post): Post {
        if (fresh.id != id) return this
        val merged = copy(
            // A sub's list gives a text post its title only, its own page
            // the title and the body: the fuller text wins.
            text = if (fresh.text.length > text.length) fresh.text else text,
            links = (links + fresh.links).distinct(),
            avatarUrl = fresh.avatarUrl ?: avatarUrl,
            media = media.ifEmpty { fresh.media },
            quoted = fresh.quoted ?: quoted,
            card = fresh.card ?: card,
            stats = stats?.let { old -> fresh.stats?.let(old::mergedWith) ?: old } ?: fresh.stats,
            // A mark Reddit adds later is kept: a post stored before it was marked takes it from the fresh read.
            sensitive = sensitive || fresh.sensitive,
            spoiler = spoiler || fresh.spoiler
        )
        return if (merged == this) this else merged
    }
}

@Serializable
enum class PostKind { ORIGINAL, REPOST, REPLY, QUOTE }

// Ported from https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/TextRange.kt#TextRange
// A run of a text from start up to end excluded, as Compose's TextRange, kept as a plain serializable class: the
// model is stored as JSON, and TextRange is a value class packed in a Long that kotlinx.serialization does not know.
// not ported: packWithCheck, packInts and the value class's packed Long (two Ints are kept as they are), reversed,
// intersects, contains, coerceIn, the TextRange(index) collapsed form, Zero, substring (the parser only builds forward runs)
@Serializable
data class TextRange(val start: Int, val end: Int) {
    /** The minimum offset of the range. */
    val min: Int get() = minOf(start, end)

    /** The maximum offset of the range. */
    val max: Int get() = maxOf(start, end)

    /** Returns true if the range is collapsed. */
    val collapsed: Boolean get() = start == end

    /** Returns the length of the range. */
    val length: Int get() = max - min
}

@Serializable
enum class MediaType { PHOTO, VIDEO, GIF }

/**
 * [previewUrl] is what gets shown, [downloadUrl] is the full resolution
 * original. Reddit serves both, and conflating them means either a blurry
 * gallery or a very slow timeline. A video's [downloadUrl] is its HLS
 * playlist, resolved to the original file only when it is saved. A GIF is
 * a short video its author sent as one, which loops without sound.
 */
@Serializable
data class MediaItem(
    val previewUrl: String,
    val downloadUrl: String,
    val type: MediaType
)

@Serializable
data class QuotedPost(
    val handle: String,
    val name: String,
    val text: String,
    val permalink: String
)

/** A link preview, as the author's app attached it to the post. */
@Serializable
data class LinkCard(
    val title: String,
    val description: String?,
    val destination: String?,
    val imageUrl: String?,
    val url: String?
)

@Serializable
data class PostStats(
    val replies: Int? = null,
    val reposts: Int? = null,
    val quotes: Int? = null,
    val likes: Int? = null
) {
    /** Newer counts win, a count the fresh answer does not carry is kept. */
    fun mergedWith(fresh: PostStats) = PostStats(
        replies = fresh.replies ?: replies,
        reposts = fresh.reposts ?: reposts,
        quotes = fresh.quotes ?: quotes,
        likes = fresh.likes ?: likes
    )
}

/** A single account's feed, a profile and the posts read from it. */
@Serializable
data class Feed(
    val handle: String,
    val displayName: String,
    val posts: List<Post>,
    val fetchedFromHost: String,
    val fetchedAtMillis: Long,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val nextCursor: String? = null,
    /** Profile card details, from getProfile. */
    val bannerUrl: String? = null,
    /** For example "Joined March 2023". */
    val joined: String? = null,
    val stats: ProfileStats? = null,
    /**
     * The community's page data says isNsfw. With Settings' Sensitive communities off Frontr shows none of it and it
     * cannot be followed; on, it is read and followed as any other, without its icon or banner (FeedCache).
     */
    val sensitive: Boolean = false,
    /**
     * Ids of posts this read found marked sensitive and left out (FeedRepository): FeedCache.append drops a copy
     * stored before the mark was read. Never written to disk.
     */
    @kotlinx.serialization.Transient
    val leftOut: Set<String> = emptySet()
)

/** The numbers on a profile card. Any may be missing. */
@Serializable
data class ProfileStats(
    val posts: Long? = null,
    val following: Long? = null,
    val followers: Long? = null,
    val likes: Long? = null
)

/**
 * A post with its surroundings, as read from its own page. Not cached: replies
 * change constantly and are only worth reading fresh.
 *
 * [ancestors] are the posts it answers, oldest first. [continuation] is the
 * author's own thread under it. [comments] is the comment tree in reading
 * order, each comment with its depth, and where Reddit left comments out of
 * the page, the line that loads them.
 */
data class Conversation(
    val ancestors: List<Post>,
    val main: Post?,
    val continuation: List<Post>,
    val comments: List<CommentLine>,
    val host: String,
    /**
     * The post or its community is marked NSFW. With Settings' Sensitive communities off FeedRepository empties the
     * conversation and the page says so alone; on, the conversation comes as read, its post covered until Show.
     */
    val sensitive: Boolean = false
)

/** One line of a post's comment tree. */
sealed interface CommentLine {
    val depth: Int

    data class Reply(val post: Post, override val depth: Int) : CommentLine

    /**
     * Comments Reddit leaves out of the page until the reader asks: the rest
     * of the comments at the end ([topLevel]), or the rest of a thread.
     * [path] and [cursor] are what Reddit's own page sends to get them.
     * [remaining] is how many are left, when Reddit says.
     */
    data class More(
        val path: String,
        val cursor: String,
        override val depth: Int,
        val topLevel: Boolean,
        val remaining: Int? = null
    ) : CommentLine
}
