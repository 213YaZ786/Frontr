package com.frontr.app.core.link

/**
 * What a Reddit link points at. Pure, no Android.
 *
 * Reads reddit.com/r/<sub>, reddit.com/r/<sub>/comments/<id>/..., the bare
 * reddit.com/comments/<id>, and redd.it/<id>, on every Reddit host (www, old,
 * new, m, np). A post read without its sub, from a short link, is still
 * opened: Reddit answers /comments/<id> for any post. Users, share links and
 * anything else are left to the browser.
 */
sealed interface RedditLink {
    data class Sub(val name: String) : RedditLink

    // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/core/link/RedditLink.kt#Sub
    /** A user's page: /user/<name> or /u/<name>, the name as Reddit allows it. */
    data class User(val name: String) : RedditLink

    data class Post(val sub: String?, val id: String) : RedditLink {
        /** The post's id in Frontr, Reddit's own thing id. */
        val thingId: String get() = "t3_$id"
    }

    companion object {

        fun parse(raw: String): RedditLink? {
            val trimmed = raw.trim()
            val scheme = trimmed.substringBefore("://", "").lowercase()
            if (scheme != "https" && scheme != "http") return null
            val rest = trimmed.substringAfter("://")
            val host = rest.substringBefore('/').substringBefore('?').lowercase()
            val segments = rest.substringAfter('/', "").substringBefore('?').substringBefore('#')
                .split('/').filter { it.isNotEmpty() }
            if (host == "redd.it") {
                return segments.singleOrNull()?.takeIf(::isPostId)?.let { Post(null, it.lowercase()) }
            }
            if (host != "reddit.com" && !host.endsWith(".reddit.com")) return null
            return when {
                segments.size >= 2 && segments[0].lowercase() == "r" && isSubreddit(segments[1]) -> {
                    val sub = segments[1]
                    if (segments.size >= 4 && segments[2] == "comments" && isPostId(segments[3])) {
                        Post(sub, segments[3].lowercase())
                    } else if (segments.size == 2) {
                        Sub(sub)
                    } else {
                        null
                    }
                }
                segments.size == 2 && (segments[0].lowercase() == "user" || segments[0].lowercase() == "u") && USER.matches(segments[1]) -> User(segments[1])
                segments.size >= 2 && segments[0] == "comments" && isPostId(segments[1]) -> Post(null, segments[1].lowercase())
                else -> null
            }
        }

        /** The post id inside a thing id, t3_abc123 becomes abc123. */
        fun postIdOf(thingId: String): String = thingId.removePrefix("t3_")

        /** The first http or https URL inside shared text, for the share sheet. */
        fun firstUrlIn(text: String): String? = URL.find(text)?.value?.trimEnd('.', ',', ')', '!', '?')

        fun subUrl(name: String): String = "https://www.reddit.com/r/$name/"

        // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/core/link/RedditLink.kt#subUrl
        /** A user's page on Reddit, opened through the link sheet; null for a name outside Reddit's own rule. */
        fun userUrl(name: String): String? = if (USER.matches(name)) "https://www.reddit.com/user/$name/" else null

        // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/core/link/RedditLink.kt#userUrl
        // (isSubreddit's rule applied to the key). A sub's name never holds a hyphen, so no sub can take this key and a user
        // named like a sub keeps its own cache file.
        fun userKey(name: String): String = USER_KEY + name.lowercase()

        // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/core/link/RedditLink.kt#postUrl
        /** The thing id of the post a comment's or post's address is under, /comments/<id>/ in any of Reddit's forms. */
        fun threadIdOf(permalink: String): String? = THREAD.find(permalink)?.let { "t3_" + it.groupValues[1].lowercase() }

        /** The user a key names, null when it is a sub's handle. */
        fun userOfKey(handle: String): String? = handle.removePrefix(USER_KEY).takeIf { handle.startsWith(USER_KEY) && USER.matches(it) }

        /** The web address of a post from its thing id. Reddit redirects it to the full permalink. */
        fun postUrl(thingId: String): String = "https://www.reddit.com/comments/${postIdOf(thingId)}/"

        /** Reddit's own rule: 2 to 21 letters, digits or underscores, not starting with an underscore. */
        fun isSubreddit(value: String): Boolean = SUB.matches(value)

        private fun isPostId(value: String) = POST_ID.matches(value)

        private const val USER_KEY = "user-"
        private val THREAD = Regex("/comments/([A-Za-z0-9]{3,12})/")
        private val SUB = Regex("^[A-Za-z0-9][A-Za-z0-9_]{1,20}$")
        private val USER = Regex("^[A-Za-z0-9_-]{3,20}$")
        private val POST_ID = Regex("^[A-Za-z0-9]{3,12}$")
        private val URL = Regex("""https?://\S+""")
    }
}
