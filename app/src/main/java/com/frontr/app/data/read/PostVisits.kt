package com.frontr.app.data.read

import com.frontr.app.core.common.writeTextAtomically
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * When each post was last opened, so its page can mark the comments that came since (point 83).
 *
 * The time is written when the post's conversation is loaded: the comments shown then are the ones read, and the next
 * visit's new ones are those Reddit says were written after it. A plain map of ids to times in a file of the app's own
 * (never backed up, never sent), bounded to the last [MAX_POSTS] posts opened, so it cannot grow.
 *
 * Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/read/ReadMarks.kt#ReadMarks
 * (its file in filesDir, Json with ignoreUnknownKeys, the read on Dispatchers.IO with runCatching, writeTextAtomically,
 * the bounded trim in its companion, the folder constructor for a JVM test).
 * not ported: read and readyState (one post's time is asked when its page opens, nothing observes it)
 * not ported: markReadIfOld (posts of a feed against the app's last launch, not a post's comments)
 * not ported: markReadBeforeLastVisit (the app's last launch; here each post keeps its own visit)
 * not ported: markRead (a set of ids; here one id and its time, visited)
 * not ported: add (the set's merge; visited merges one entry)
 */
class PostVisits(filesDir: File) {

    /** The app's own, as Koin builds it; the folder constructor is what a JVM test uses. */
    constructor(context: Context) : this(context.filesDir)

    private val file = File(filesDir, "post-visits.json")
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()

    /** Read once, on the first question; null until then. */
    private var visits: Map<String, Long>? = null

    private suspend fun load(): Map<String, Long> = visits ?: withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyMap()
        runCatching { json.decodeFromString<Map<String, Long>>(file.readText()) }
            .getOrDefault(emptyMap())
    }.also { visits = it }

    /** When [postId] was last opened, null when it never was. */
    suspend fun lastVisit(postId: String): Long? = lock.withLock { load()[postId] }

    /** [postId] opened at [at]; the oldest visits go past [MAX_POSTS]. */
    suspend fun visited(postId: String, at: Long = System.currentTimeMillis()) = lock.withLock {
        val merged = trim(load() + (postId to at))
        visits = merged
        withContext(Dispatchers.IO) {
            runCatching { file.writeTextAtomically(json.encodeToString(merged)) }
        }
    }

    companion object {
        /** The last posts opened whose visit is kept. */
        const val MAX_POSTS = 300

        /** Keeps the [max] latest visits, the oldest dropped first. */
        internal fun trim(visits: Map<String, Long>, max: Int = MAX_POSTS): Map<String, Long> {
            if (visits.size <= max) return visits
            return visits.entries.sortedByDescending { it.value }.take(max).associate { it.key to it.value }
        }
    }
}
