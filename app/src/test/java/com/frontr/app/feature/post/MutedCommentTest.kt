package com.frontr.app.feature.post

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.Post
import com.frontr.app.data.mute.MutedWordStore
import com.frontr.app.di.appModule
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config

/**
 * Point 93 on the real PostPage: a comment holding a muted word is folded in its place, its answers stay, Show gives it
 * back, Find in comments landing on it does too, and the post opened itself is never folded. Written as FindOnPageTest:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/feature/post/FindOnPageTest.kt#FindOnPageTest
 * not ported: aMatchInAFoldedThreadOpensItAndNextCountsOn, noMatchIsSaidAndCloseClearsTheField
 * (in app/src/test/java/com/frontr/app/feature/post/FindOnPageTest.kt#FindOnPageTest)
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class MutedCommentTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private fun post(id: String, author: String, text: String) = Post(
        id = id, authorHandle = "android", authorName = "u/$author", text = text,
        publishedAtMillis = 0, permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/$id/"
    )

    private val main = Post(
        id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan",
        text = "The battery of Android 17 beta 2", publishedAtMillis = 0,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/"
    )

    private val lines = listOf(
        CommentLine.Reply(post("t1_c1", "strcat", FIRST), 0),
        CommentLine.Reply(post("t1_c2", "reader", ANSWER), 1),
        CommentLine.Reply(post("t1_c3", "maintainer", DEEP), 2)
    )

    private fun show(vararg muted: String) {
        muted.forEach { GlobalContext.get().get<MutedWordStore>().addMutedWord(it) }
        compose.setContent {
            PostPage(
                listState = rememberLazyListState(),
                post = main,
                thread = ThreadState.Ready(Conversation(emptyList(), main, emptyList(), lines, "www.reddit.com")),
                loadingMore = emptySet(),
                failedMore = emptySet(),
                onLoadMore = {},
                onOpenProfile = {},
                onOpenPost = {},
                onRetry = {},
                shareLink = main.permalink
            )
        }
        compose.waitForIdle()
    }

    private fun shown(text: String) = compose.onNodeWithText(text, useUnmergedTree = true)

    @Test
    fun theCommentIsFoldedItsAnswersStayAndShowGivesItBack() {
        show("clock")
        shown("Muted word: clock").assertExists()
        shown(FIRST).assertDoesNotExist()
        shown(ANSWER).assertExists()
        shown(DEEP).assertExists()

        shown("Show").performClick()
        compose.waitForIdle()
        shown(FIRST).assertExists()
        shown("Muted word: clock").assertDoesNotExist()
    }

    @Test
    fun aFoldKeepsItsDepth() {
        show("clock", "gesture")
        val first = shown("Muted word: clock").fetchSemanticsNode().boundsInRoot
        val answer = shown("Muted word: gesture").fetchSemanticsNode().boundsInRoot
        assertTrue("in its place", answer.top > first.bottom)
        assertTrue("$first, $answer", answer.center.x > first.center.x)
        shown(DEEP).assertExists()
    }

    @Test
    fun findLandingOnAFoldedCommentShowsIt() {
        show("gesture")
        shown(ANSWER).assertDoesNotExist()
        compose.onNodeWithContentDescription("Find in comments").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("same here")
        compose.waitForIdle()
        shown("Muted word: gesture").assertDoesNotExist()
        compose.onAllNodesWithText(ANSWER, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun thePostOpenedIsNeverFolded() {
        show("battery")
        shown("Muted word: battery").assertDoesNotExist()
        compose.onNodeWithText("The battery of Android 17 beta 2", substring = true, useUnmergedTree = true).assertExists()
    }

    private companion object {
        const val FIRST = "The clock is the first thing I noticed"
        const val ANSWER = "Same here, the gesture bar too"
        const val DEEP = "It hides in games now"
    }
}
