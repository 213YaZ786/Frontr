package com.frontr.app.feature.post

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
 * What is new since the last visit, on the real PostPage (point 83): the new dot only on comments written after the
 * visit, none at a first visit, and AutoModerator's comment folded at the start, opened by a tap. The page drawn as
 * KeptPlaceTest and the fold's test draw it
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/KeptPlaceTest.kt#KeptPlaceTest
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class NewCommentsTest {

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

    private fun post(id: String, author: String, text: String, at: Long) = Post(
        id = id, authorHandle = "android", authorName = "u/$author", text = text,
        publishedAtMillis = at, permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/$id/"
    )

    private val main = Post(
        id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan",
        text = "Android 17 beta 2 is out", publishedAtMillis = 0,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/"
    )

    private val lines = listOf(
        CommentLine.Reply(post("t1_c0", "AutoModerator", "Please read the rules before posting", 500), 0),
        CommentLine.Reply(post("t1_c1", "strcat", "The clock is the first thing I noticed", 1_000), 0),
        CommentLine.Reply(post("t1_c2", "pixelfan", "Same here, the gesture bar too", 3_000), 1),
        CommentLine.Reply(post("t1_c3", "maintainer", "Release notes are in the sticky post", 4_000), 0)
    )

    private fun show(lastVisit: Long?) = compose.setContent {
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
            shareLink = main.permalink,
            lastVisit = lastVisit
        )
    }

    @Test
    fun onlyTheCommentsWrittenAfterTheVisitCarryTheDot() {
        show(lastVisit = 2_000)
        compose.onAllNodesWithContentDescription("New", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun aFirstVisitShowsNoDot() {
        show(lastVisit = null)
        compose.onAllNodesWithContentDescription("New", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun autoModeratorStartsFoldedAndATapOpensIt() {
        show(lastVisit = null)
        compose.onNodeWithText("Please read the rules before posting", useUnmergedTree = true).assertDoesNotExist()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Folded, 0 replies")).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Please read the rules before posting", useUnmergedTree = true).assertExists()
        // The others open as always.
        compose.onNodeWithText("The clock is the first thing I noticed", useUnmergedTree = true).assertExists()
    }
}
