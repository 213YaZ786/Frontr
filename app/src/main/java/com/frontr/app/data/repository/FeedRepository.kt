package com.frontr.app.data.repository

import com.frontr.app.core.common.Outcome
import com.frontr.app.core.link.RedditLink
import com.frontr.app.core.media.OfflineMedia
import com.frontr.app.data.marks.PostMarks
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.FeedSort
import com.frontr.app.core.model.PopularCountry
import com.frontr.app.core.model.Post
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.reddit.FeedAddress
import com.frontr.app.data.reddit.RedditApi

/**
 * Where a sub's posts and a post's comments come from. One source: Reddit's
 * public pages, which page back through a sub for real.
 */
class FeedRepository(
    private val api: RedditApi,
    private val accounts: AccountStore,
    private val cache: FeedCache,
    private val postMarks: PostMarks,
    private val offline: OfflineMedia,
    /**
     * Settings' "Sensitive communities" (point 88), read at each read: on, what Reddit marks comes in as read (PostCard
     * covers each marked post until Show); off, leaveOutSensitive as before. Infinity's allowNSFW, taken from the
     * setting at each change and read by its filter on every post:
     * https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/fragments/PostFragment.java#L1214-L1219
     * https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/postfilter/PostFilter.java#L140-L142
     */
    private val showSensitive: () -> Boolean = { false }
) {

    /**
     * A followed sub comes in the order chosen for it, Popular from its
     * country; a sub only opened, in Reddit's default order. Further pages
     * keep what the first one was asked with. What a read leaves out also
     * leaves Liked, Archived and the saved media (forgetLeftOut). With
     * Settings' Sensitive communities on, nothing is left out and nothing forgotten.
     */
    suspend fun loadFeed(handle: String, cursor: String? = null): Outcome<Feed> {
        val read = readFeed(handle, cursor)
        if (showSensitive()) return read
        return leaveOutSensitive(read).also { outcome ->
            if (outcome is Outcome.Success) {
                forgetLeftOut(outcome.value.leftOut, if (outcome.value.sensitive) outcome.value.handle else null)
            }
        }
    }

    // Point 77. Built on Frontr's own leaveOutSensitive, which gives the ids a read leaves out:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/repository/FeedRepository.kt#leaveOutSensitive
    // and the calls that drop a copy of a post: PostMarks' toggleLike and toggleArchive on its marks
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/marks/PostMarks.kt#PostMarks
    // and OfflineMedia's entries and delete
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/media/OfflineMedia.kt#OfflineMedia
    // not ported: toggleLike (PostMarks' own, called as it is: a liked copy marked again leaves Liked)
    // not ported: toggleArchive (PostMarks' own, called as it is: an archived copy marked again leaves Archived)
    // not ported: change (PostMarks' private writer, reached through toggleLike and toggleArchive)
    // not ported: read (PostMarks' loader)
    // not ported: entries (OfflineMedia's own, called as it is)
    // not ported: delete (OfflineMedia's own, called as it is)
    // not ported: fileFor (saving, not forgetting)
    // not ported: localPath (OfflineMedia's index, read by the screens)
    // not ported: key (OfflineMedia's index)
    // not ported: refresh (delete runs it)
    // not ported: sizeBytes (Settings' storage line)
    // not ported: clear (Settings' Delete every saved file)
    // not ported: keepOnly (the cache's trim)
    // not ported: isDownloadActive (OfflineMedia's transfers)
    // not ported: downloadManagerQuery (OfflineMedia's transfers)
    // not ported: name (the saved file's name, written when saving)
    // not ported: parse (entries runs it)
    // not ported: extensionOf (the saved file's name)
    /**
     * Liked and Archived keep their own copy of each post, and the media saved for offline reading its own files:
     * a copy made before a mark was read goes with the stored one ([leftOut]), and every copy of a community
     * marked sensitive ([account]). Left, they would still show in Liked, Archived and Saved media.
     */
    private suspend fun forgetLeftOut(leftOut: Set<String>, account: String?) {
        if (leftOut.isEmpty() && account == null) return
        fun gone(id: String, author: String) = id in leftOut || (account != null && author.equals(account, ignoreCase = true))
        val current = postMarks.marks.value
        current.liked.filter { gone(it.id, it.authorHandle) }.forEach(postMarks::toggleLike)
        current.archived.filter { gone(it.id, it.authorHandle) }.forEach(postMarks::toggleArchive)
        offline.entries().filter { gone(it.postId, it.handle) }.forEach { offline.delete(it.file) }
    }

    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/repository/FeedRepository.kt#loadFeed
    // (its body as it was, under this name: loadFeed now passes what it reads through leaveOutSensitive).
    private suspend fun readFeed(handle: String, cursor: String?): Outcome<Feed> {
        if (cursor != null) return api.feed(handle, cursor)
        // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/data/repository/FeedRepository.kt#loadFeed
        // A user's page is read when opened, in Reddit's own order: no followed sort or country, no further pages read on.
        RedditLink.userOfKey(handle)?.let { user -> return api.feed(handle, address = RedditLink.userUrl(user)) }
        val account = accounts.accounts.value.firstOrNull { it.handle.equals(handle, ignoreCase = true) }
        val sort = account?.sort ?: FeedSort.BEST
        val country = if (handle.equals(PopularCountry.FEED, ignoreCase = true)) PopularCountry.resolve(account?.country) else null
        val first = api.feed(handle, address = FeedAddress.firstPage(spelling(handle, account?.displayName), sort, country))
        if (first !is Outcome.Success) return first
        return Outcome.Success(followOn(handle, first.value, sort))
    }

    // Ported from https://github.com/bluesky-social/social-app/blob/main/src/components/moderation/ContentHider.tsx#ContentHider
    // (its blur with noOverride: content no tap can show). What Reddit marks NSFW is noOverride here: it never leaves
    // this repository, so no list, Coil, the player, a save or a notification ever sees it. Bluesky hides it under a
    // pane; Frontr does not keep it at all (the faith rule) unless Settings' Sensitive communities is on (point 88:
    // loadFeed then skips this, and PostCard's ContentHider covers each marked post as a spoiler).
    // not ported: ContentHider's drawing of its children, ContentHiderActive, labelName, the override and its Show button
    // (a spoiler's, ported in PostCard's ContentHider), ModerationDetailsDialog (nothing to explain), ignoreMute and
    // isJustAMute (muted words fold a post in FoldedPost)
    /**
     * A feed read, without what is marked sensitive. A community marked so comes back marked, with no post, icon,
     * banner, description or further page, so its page says so alone and nothing of it is drawn. A post marked so is
     * left out, and its id rides along ([Feed.leftOut]) so FeedCache.append drops a copy stored before the mark was read.
     */
    private fun leaveOutSensitive(outcome: Outcome<Feed>): Outcome<Feed> {
        if (outcome !is Outcome.Success) return outcome
        val feed = outcome.value
        if (feed.sensitive) {
            return Outcome.Success(
                feed.copy(
                    posts = emptyList(), nextCursor = null, avatarUrl = null, bannerUrl = null, bio = null, stats = null,
                    leftOut = feed.posts.mapTo(HashSet()) { it.id }
                )
            )
        }
        val blur = feed.posts.filter { it.sensitive }.mapTo(HashSet()) { it.id }
        if (blur.isEmpty()) return outcome
        return Outcome.Success(feed.copy(posts = feed.posts.filterNot { it.id in blur }, leftOut = blur))
    }

    /**
     * Reddit's first page holds 3 posts. Read alone at each refresh, the
     * posts that came between two refreshes past those 3 were never fetched
     * (Home asks a sub for more only at the very bottom). So a refresh reads
     * on, a page at a time (about 25 posts each), while pages bring posts
     * not stored yet, [EXTRA_PAGES] at most. In New order the first page
     * already tells: nothing new there, nothing new further.
     *
     * A page that fails ends the reading, and what came is kept.
     */
    private suspend fun followOn(handle: String, first: Feed, sort: FeedSort): Feed {
        val known = cache.read(handle)?.posts?.mapTo(HashSet()) { it.id }.orEmpty()
        val seen = first.posts.mapTo(HashSet()) { it.id }
        if (sort == FeedSort.NEW && known.isNotEmpty() && first.posts.all { it.id in known }) return first
        var feed = first
        for (page in 1..EXTRA_PAGES) {
            val cursor = feed.nextCursor ?: break
            val next = (api.feed(handle, cursor) as? Outcome.Success)?.value ?: break
            val fresh = next.posts.filter { seen.add(it.id) }
            feed = feed.copy(posts = feed.posts + fresh, nextCursor = next.nextCursor)
            if (fresh.none { it.id !in known }) break
        }
        return feed
    }

    /** The sub's name as Reddit spells it, learned from its posts, else as typed. */
    private suspend fun spelling(handle: String, followedName: String?): String =
        (followedName ?: cache.read(handle)?.displayName)
            ?.removePrefix("r/")
            ?.takeIf { it.equals(handle, ignoreCase = true) }
            ?: handle

    private companion object {
        /** Pages read after the first at a refresh: up to some 50 posts more per sub. */
        const val EXTRA_PAGES = 2
    }

    /**
     * A post's comments. Never cached: they change all the time. A post marked sensitive, or of a community marked so,
     * comes back as an empty conversation that says so ([Conversation.sensitive]): no post, no comment, no address of
     * its media reaches the screen (leaveOutSensitive's rule, for a post opened by a link). With Settings' Sensitive
     * communities on it comes back as read, its post marked (the page covers it until Show).
     */
    suspend fun loadConversation(id: String): Outcome<Conversation> {
        val outcome = api.post(id)
        if (outcome !is Outcome.Success) return outcome
        val conversation = outcome.value
        if (showSensitive() || (!conversation.sensitive && conversation.main?.sensitive != true)) return outcome
        // Its liked or archived copy and its saved media go too, as Yiḍ's loadConversation forgets a labelled main.
        forgetLeftOut(setOfNotNull(id, conversation.main?.id), null)
        return Outcome.Success(
            Conversation(ancestors = emptyList(), main = null, continuation = emptyList(), comments = emptyList(), host = conversation.host, sensitive = true)
        )
    }

    suspend fun loadMoreComments(more: CommentLine.More, post: Post): Outcome<List<CommentLine>> =
        api.moreComments(more, post.permalink, post.authorHandle)
}
