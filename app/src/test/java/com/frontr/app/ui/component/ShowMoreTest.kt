package com.frontr.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.di.appModule
import com.frontr.app.ui.theme.FrontrTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config

/**
 * Point 82 (2): Bluesky's MAX_POST_LINES rule on a card's text
 * (https://github.com/bluesky-social/social-app/blob/main/src/lib/constants.ts#MAX_POST_LINES): showsMoreAction's states,
 * then the real PostCard folded at 25 lines with Show more, opened in place with Show less, kept by its saved state, and
 * whole with no action on the post's own page (limitLines false) or when the text fits. Koin is started with the app's
 * module, as the card asks for the post marks (PostCardScreenshotTest's way); the saved state is checked with Compose's
 * StateRestorationTester (https://developer.android.com/develop/ui/compose/state-saving#test-state-restoration).
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class ShowMoreTest {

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

    @Test
    fun `folded, the action shows only when the text overflows`() {
        assertTrue(showsMoreAction(expanded = false, lineCount = MAX_POST_LINES, hasSupportingTextOverflowed = true))
        assertFalse(showsMoreAction(expanded = false, lineCount = 3, hasSupportingTextOverflowed = false))
        assertFalse(showsMoreAction(expanded = false, lineCount = MAX_POST_LINES, hasSupportingTextOverflowed = false))
    }

    @Test
    fun `opened, the action stays while the text is longer than the limit`() {
        assertTrue(showsMoreAction(expanded = true, lineCount = MAX_POST_LINES + 1, hasSupportingTextOverflowed = false))
        assertFalse(showsMoreAction(expanded = true, lineCount = MAX_POST_LINES, hasSupportingTextOverflowed = false))
        assertFalse(showsMoreAction(expanded = true, lineCount = 4, hasSupportingTextOverflowed = false))
    }

    @Test
    fun `the limit is Bluesky's 25 lines`() = assertEquals(25, MAX_POST_LINES)

    private fun post(lines: Int) = Post(
        id = "t3_long$lines", authorHandle = "android", authorName = "r/Android",
        text = "A long text post\n\n" + (1..lines).joinToString("\n") { "Line $it of the body" },
        publishedAtMillis = System.currentTimeMillis() - 60_000,
        permalink = "https://www.reddit.com/r/Android/comments/long$lines/a/"
    )

    @Test
    fun `a card longer than 25 lines folds, opens in place and folds back`() {
        val restore = StateRestorationTester(compose)
        restore.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PostCard(post = post(40), onClick = {}, onOpenLink = {}, onDownload = {})
                }
            }
        }
        compose.onNodeWithText("Show more").assertExists()
        compose.onNodeWithText("Show more").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Show less").assertExists()
        assertTrue(compose.onAllNodesWithText("Show more").fetchSemanticsNodes().isEmpty())

        // Opened stays opened through a recreation (rememberSaveable per post).
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Show less").assertExists()

        compose.onNodeWithText("Show less").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Show more").assertExists()
    }

    @Test
    fun `a text that fits and the post's own page carry no action`() {
        compose.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PostCard(post = post(10), onClick = {}, onOpenLink = {}, onDownload = {})
                    PostCard(post = post(40), onClick = {}, onOpenLink = {}, onDownload = {}, limitLines = false)
                }
            }
        }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Show more").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Show less").fetchSemanticsNodes().isEmpty())
    }
}
