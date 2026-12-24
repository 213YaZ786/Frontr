package com.frontr.app.feature.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.data.mute.MutedWord
import com.frontr.app.di.appModule
import com.frontr.app.ui.component.mutedFields
import org.junit.After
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
 * Point 93 in Search: a result holding a muted word is folded until Show, but not when that word is what the reader
 * typed. The real SearchContent, given its results as SearchScreenshotTest gives them:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SearchScreenshotTest.kt#Search
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class MutedSearchTest {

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

    private val result = Post(
        id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan",
        text = "A quiet release", publishedAtMillis = 0,
        permalink = "https://www.reddit.com/r/Android/comments/1abcde/a_quiet_release/"
    )

    private fun search(typed: String, muted: String) {
        compose.setContent {
            SearchContent(
                state = SearchUiState(query = typed, loaded = true, savedCount = 1, results = listOf(result)),
                typed = typed,
                showCounts = true,
                onQueryChange = {},
                onOpenPost = {},
                onOpenFeed = {},
                onDownload = { _, _ -> },
                focusRequest = false,
                mutedWords = listOf(MutedWord(value = muted))
            )
        }
        compose.waitForIdle()
    }

    private fun shown(text: String) = compose.onNodeWithText(text, useUnmergedTree = true)

    @Test
    fun aResultWithAMutedWordIsFoldedUntilShow() {
        search(typed = "release", muted = "quiet")
        shown("Muted word: quiet").assertExists()
        shown("A quiet release").assertDoesNotExist()
        shown("Show").performClick()
        compose.waitForIdle()
        shown("Muted word: quiet").assertDoesNotExist()
    }

    @Test
    fun aSearchForTheMutedWordItselfFoldsNothing() {
        search(typed = "quiet", muted = "quiet")
        shown("Muted word: quiet").assertDoesNotExist()
    }

    @Test
    fun theAuthorOfAPostIsRead() = assertTrue("pixelfan" in result.mutedFields())
}
