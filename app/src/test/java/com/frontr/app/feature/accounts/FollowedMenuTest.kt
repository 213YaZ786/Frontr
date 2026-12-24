package com.frontr.app.feature.accounts

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.FrontrSurface
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.settings.Settings
import com.frontr.app.di.appModule
import com.frontr.app.screenshot.ScreenshotBase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 95 on the real AccountsScreen: a followed community held opens the menu, File only once there is a folder,
 * Unfollow asks before anything is dropped, a tap still opens the community and its chips still work. The long press
 * and the frames that settle it are PostMenuScreenshotTest's:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostMenuScreenshotTest.kt#holdPost
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FollowedMenuTest : ScreenshotBase() {

    private val store get() = GlobalContext.get().get<AccountStore>()
    private val opened = mutableListOf<String>()

    @Before
    fun startKoinOnce() {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
        store.accounts.value.forEach { store.remove(it.handle) }
        store.add("linux")
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private fun show() {
        compose.activity.setContent {
            FrontrSurface(Settings(), dynamicColor = false) {
                AccountsScreen(onOpenFeed = { opened += it }, onOpenFolders = {})
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("r/linux").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun settle() {
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    private fun hold() {
        compose.onNodeWithText("r/linux", useUnmergedTree = true).performTouchInput { longClick() }
        settle()
    }

    private fun handles() = store.accounts.value.map { it.handle.lowercase() }

    @Test
    fun aLongPressOpensTheMenuAndOpenOpensTheCommunity() {
        show()
        hold()
        compose.onNodeWithText("Unfollow").assertExists()
        // With Main alone there is no folder to file in.
        compose.onAllNodesWithText("File").assertCountEquals(0)
        assertEquals(emptyList<String>(), opened)
        compose.onNodeWithText("Open").performClick()
        settle()
        assertEquals(listOf("linux"), opened.map { it.lowercase() })
    }

    @Test
    fun fileIsThereOnceAFolderIs() {
        store.createFolder("Tech")
        show()
        hold()
        compose.onNodeWithText("File").performClick()
        settle()
        compose.onNodeWithText("File r/linux", ignoreCase = true).assertExists()
    }

    @Test
    fun unfollowAsksFirst() {
        show()
        hold()
        compose.onNodeWithText("Unfollow").performClick()
        settle()
        compose.onNodeWithText("Unfollow r/linux?").assertExists()
        assertEquals("nothing dropped before the answer", listOf("linux"), handles())
        compose.onNodeWithText("Cancel").performClick()
        settle()
        assertEquals(listOf("linux"), handles())

        hold()
        compose.onNodeWithText("Unfollow").performClick()
        settle()
        compose.onAllNodes(hasText("Unfollow")).onLast().performClick()
        settle()
        assertEquals(emptyList<String>(), handles())
    }

    @Test
    fun aTapAndTheChipsStillWork() {
        var sorted = 0
        var clicked = 0
        compose.activity.setContent {
            FrontrSurface(Settings(), dynamicColor = false) {
                AccountCard(
                    AccountRow("linux", null, null, null),
                    onClick = { clicked++ }, onSort = { sorted++ }, onCountry = {}, onFile = null, onUnfollow = {}
                )
            }
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("Best", useUnmergedTree = true).onFirst().performClick()
        compose.waitForIdle()
        assertEquals(1 to 0, sorted to clicked)
        compose.onNodeWithText("r/linux", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals(1 to 1, sorted to clicked)
    }
}
