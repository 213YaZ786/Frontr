package com.frontr.app.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.frontr.app.core.model.Post
import com.frontr.app.data.mute.MutedWord
import com.frontr.app.data.mute.mutedWordIn

// The fields a muted word is looked for in, moved from Home's list so every list reads the same ones:
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
// not ported: TimelineScreen (in app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen)
// not ported: alert (in app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#alert)
// not ported: showFeed (in app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#showFeed)
/** Every word a post shows: its text, its quote's, its card's, its community, its author, its links. */
fun Post.mutedFields(): List<String> =
    listOfNotNull(text, quoted?.text, card?.title, card?.description, authorName, authorHandle, relatedHandle) + links

/** The muted words that still fold a post in Search: one the reader typed is what they are looking for. */
fun mutedWordsBeside(typed: String, mutedWords: List<MutedWord>): List<MutedWord> =
    mutedWords.filter { mutedWordIn(listOf(it), listOf(typed)) == null }

/**
 * [content], or in its place the fold "Muted word" when [post] holds one of [mutedWords], until Show is tapped
 * ([revealed], kept by the page for this visit).
 */
@Composable
fun MutedPost(
    post: Post,
    mutedWords: List<MutedWord>,
    revealed: Set<String>,
    onReveal: (String) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val mutedWord = remember(post, mutedWords) { mutedWordIn(mutedWords, post.mutedFields()) }
    if (mutedWord != null && post.id !in revealed) {
        Box(modifier) { FoldedPost(mutedWord, onShow = { onReveal(post.id) }) }
    } else {
        content()
    }
}
