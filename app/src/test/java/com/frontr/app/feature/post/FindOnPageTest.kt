package com.frontr.app.feature.post

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.CommentLine
import com.frontr.app.core.model.Conversation
import com.frontr.app.core.model.Post
import com.frontr.app.di.appModule
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config

/**
 * Find in comments on the real PostPage (point 83): the post's round action opens the field, a match inside a folded
 * thread opens its fold, the count follows next, and closing gives the next comment action back. Koin, the page and the
 * clicks as KeptPlaceTest and the fold's test draw them, with androidx's compose test rule
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/KeptPlaceTest.kt#KeptPlaceTest
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class FindOnPageTest {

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
        text = "Android 17 beta 2 is out", publishedAtMillis = 0,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/"
    )

    private val lines = listOf(
        CommentLine.Reply(post("t1_c1", "strcat", "The clock is the first thing I noticed"), 0),
        CommentLine.Reply(post("t1_c2", "pixelfan", "Same here, the gesture bar too"), 1),
        CommentLine.Reply(post("t1_c3", "maintainer", "Release notes name the gesture bar"), 0)
    )

    private fun show() = compose.setContent {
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

    @Test
    fun aMatchInAFoldedThreadOpensItAndNextCountsOn() {
        show()
        // The first thread folded: its reply is gone from the page.
        compose.onNodeWithText("The clock is the first thing I noticed", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Same here, the gesture bar too", useUnmergedTree = true).assertDoesNotExist()

        compose.onNodeWithContentDescription("Find in comments").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("GESTURE")
        compose.waitForIdle()
        compose.onNodeWithText("1 of 2", useUnmergedTree = true).assertIsDisplayed()
        // The fold holding the first match opened by itself.
        compose.onNodeWithText("Same here, the gesture bar too", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Next comment").assertDoesNotExist()

        compose.onNodeWithContentDescription("Next match").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("2 of 2", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Next match").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("1 of 2", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Previous match").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("2 of 2", useUnmergedTree = true).assertExists()
    }

    @Test
    fun noMatchIsSaidAndCloseClearsTheField() {
        show()
        compose.onNodeWithContentDescription("Find in comments").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("battery")
        compose.waitForIdle()
        compose.onNodeWithText("No match", useUnmergedTree = true).assertExists()

        compose.onNodeWithContentDescription("Close find").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText("No match", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Next comment").assertExists()

        // Opened again, the field is empty.
        compose.onNodeWithContentDescription("Find in comments").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Find in comments", useUnmergedTree = true).assertExists()
    }
}
