package com.frontr.app.feature.post

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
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
 * The fold on the real PostPage, kept through a recreation, as KeptPlaceTest keeps a list's place with androidx's
 * StateRestorationTester (setContent, then emulateSavedInstanceStateRestore: the saved state is written and read back)
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/KeptPlaceTest.kt
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-test-junit4/src/androidMain/kotlin/androidx/compose/ui/test/junit4/StateRestorationTester.kt#emulateSavedInstanceStateRestore
 * Koin as PostPageScreenshotTest starts it (the page asks for the downloader and the settings).
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class CommentFoldTest {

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
        CommentLine.Reply(post("t1_c3", "maintainer", "Release notes are in the sticky post"), 0)
    )

    private fun show(tester: StateRestorationTester) = tester.setContent {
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

    private val folded = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Folded, 1 reply")

    @Test
    fun aTapFoldsTheThreadAndItStaysFoldedThroughARecreation() {
        val tester = StateRestorationTester(compose)
        show(tester)
        compose.onNodeWithText("Same here, the gesture bar too", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("The clock is the first thing I noticed", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Same here, the gesture bar too", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("The clock is the first thing I noticed", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText(", +1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNode(folded).assertExists()

        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Same here, the gesture bar too", useUnmergedTree = true).assertDoesNotExist()
        compose.onNode(folded).assertExists()

        // The click action TalkBack reads, on the folded row, opens it again.
        compose.onNode(folded).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("Same here, the gesture bar too", useUnmergedTree = true).assertIsDisplayed()
        compose.onNode(folded).assertDoesNotExist()
    }

    @Test
    fun opIsReadAsTheAuthorOfThePost() {
        show(StateRestorationTester(compose))
        compose.onNodeWithContentDescription("author of the post", useUnmergedTree = true).assertExists()
        compose.onNodeWithText(" OP", useUnmergedTree = true).assertExists()
    }

    @Test
    fun theNextCommentActionIsThereWithTwoTopComments() {
        show(StateRestorationTester(compose))
        compose.onNodeWithContentDescription("Next comment").assertExists()
    }
}
