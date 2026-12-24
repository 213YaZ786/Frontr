package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.FeedSort
import com.frontr.app.di.appModule
import com.frontr.app.feature.accounts.AccountCard
import com.frontr.app.feature.accounts.AccountRow
import com.frontr.app.feature.accounts.CandidateCard
import com.frontr.app.feature.accounts.FeedChoiceChips
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.PageGutter
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The rows of Subreddits, AccountsScreen's own cards on the kit's ListCapsule, with fixed data. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class AccountsCapsuleDraftScreenshotTest : ScreenshotBase() {

    // Avatar and the haptics read the settings through Koin.
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val hour = 60 * 60 * 1000L

    // Beside each row, whether its folder chip shows: none while nobody made a folder.
    private val rows = listOf(
        AccountRow("android", "Android", null, FIXED_NOW - 2 * hour, "Tech") to true,
        AccountRow("linux", null, null, null) to false,
        AccountRow(
            "worldnews",
            "International news and politics from every country of the world",
            null,
            FIXED_NOW - 26 * hour,
            "News"
        ) to true,
        AccountRow("arabs", "مكتبة المدينة", null, FIXED_NOW - 72 * hour, "News") to true
    )

    @Test
    fun accountsCapsule() = capture("accounts_capsule_draft") { Rows() }

    // A followed community held (point 95): Open, File, then Unfollow, the capsule lifted over the blurred page. The menu
    // is a Dialog, so the picture is the window's, as PostMenuScreenshotTest's holdPost takes the post's.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostMenuScreenshotTest.kt#holdPost
    private fun holdRow() {
        compose.onNodeWithText("Android", useUnmergedTree = true).performTouchInput { longClick() }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    @Test
    fun followedMenu() = capture("accounts_menu", interact = ::holdRow, window = true) { Rows() }

    @Composable
    private fun Rows() {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = PageGutter + LocalReadableInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { (row, filed) ->
                AccountCard(row, onClick = {}, onSort = {}, onCountry = {}, onFile = if (filed) ({}) else null, onUnfollow = {})
            }
            CandidateCard("grapheneos", onOpen = {}, onFollow = {}) {
                FeedChoiceChips(handle = "grapheneos", sort = FeedSort.BEST, country = null, onSort = {}, onCountry = {})
            }
        }
    }
}
