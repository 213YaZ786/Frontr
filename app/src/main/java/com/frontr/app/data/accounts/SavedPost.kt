package com.frontr.app.data.accounts

import com.frontr.app.core.link.RedditLink
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.core.model.LinkCard
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.core.model.QuotedPost

/** A liked or an archived post read from a backup, field by field: a file is as hostile as a page. */
internal object SavedPost {

    private const val MAX_TEXT = 100_000
    private const val MAX_NAME = 300
    private const val MAX_LINKS = 50
    private const val MAX_MEDIA = 40
    private const val TOMORROW = 86_400_000L
    private const val DELETED = "[deleted]"

    // Reddit's thing id of a post, the only kind a reader can like or archive.
    private val ID = Regex("t3_[A-Za-z0-9]{3,12}")

    /**
     * A post from a file, null when it cannot be one of Reddit's or is marked sensitive (such a post never comes in by
     * a file). Its link is made again from its community and its id, every picture and film comes by https, every text
     * has an end: nothing the file says can open a file of the phone or a site in Reddit's place.
     * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/core/model/Post.kt#Post
     * not ported: mergedWith (in app/src/main/java/com/frontr/app/core/model/Post.kt#Post)
     */
    fun checked(post: Post): Post? {
        val authorHandle = FollowedAccount.normalise(post.authorHandle) ?: return null
        if (!ID.matches(post.id) || post.sensitive || post.publishedAtMillis !in 0..System.currentTimeMillis() + TOMORROW) return null
        val authorName = post.authorName.take(MAX_NAME).ifBlank { "r/$authorHandle" }
        // Reddit's spelling of the community, when the name is the handle's own.
        val sub = authorName.removePrefix("r/").takeIf { it.equals(authorHandle, ignoreCase = true) } ?: authorHandle
        val text = post.text.take(MAX_TEXT)
        return post.copy(
            authorHandle = authorHandle,
            authorName = authorName,
            avatarUrl = post.avatarUrl?.takeIf(::isHttps),
            text = text,
            links = post.links.filter(::isWeb).take(MAX_LINKS),
            permalink = "${RedditLink.subUrl(sub)}comments/${RedditLink.postIdOf(post.id)}/",
            kind = PostKind.ORIGINAL,
            relatedHandle = post.relatedHandle?.takeIf { it == DELETED || RedditLink.userUrl(it) != null },
            media = checked(post.media),
            quoted = post.quoted?.let(::checked),
            card = post.card?.let(::checked),
            spoilerRuns = post.spoilerRuns.filter { it.start >= 0 && it.start < it.end && it.end <= text.length }.take(MAX_LINKS)
        )
    }

    private fun checked(quoted: QuotedPost): QuotedPost? {
        val handle = FollowedAccount.normalise(quoted.handle) ?: return null
        val quotedId = (RedditLink.parse(quoted.permalink) as? RedditLink.Post)?.id ?: return null
        return quoted.copy(
            handle = handle,
            name = quoted.name.take(MAX_NAME),
            text = quoted.text.take(MAX_TEXT),
            permalink = "${RedditLink.subUrl(handle)}comments/$quotedId/"
        )
    }

    private fun checked(card: LinkCard): LinkCard = card.copy(
        title = card.title.take(MAX_NAME),
        description = card.description?.take(MAX_TEXT),
        destination = card.destination?.take(MAX_NAME),
        imageUrl = card.imageUrl?.takeIf(::isHttps),
        url = card.url?.takeIf(::isWeb)
    )

    private fun checked(media: List<MediaItem>): List<MediaItem> =
        media.filter { isHttps(it.previewUrl) && isHttps(it.downloadUrl) }.take(MAX_MEDIA)

    private fun isHttps(url: String) = url.startsWith("https://")

    private fun isWeb(url: String) = isHttps(url) || url.startsWith("http://")
}
