package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.FrontrSurface
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.media.OfflineMedia
import com.frontr.app.core.model.Feed
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.core.model.MediaItem
import com.frontr.app.core.model.MediaType
import com.frontr.app.core.network.HostThrottle
import com.frontr.app.core.network.WebCookieJar
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.reddit.RedditApi
import com.frontr.app.data.settings.Settings
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.data.settings.ThemeMode
import com.frontr.app.di.appModule
import com.frontr.app.feature.accounts.AccountRow
import com.frontr.app.feature.accounts.FoldersContent
import com.frontr.app.feature.feed.ProfileHeader
import com.frontr.app.feature.media.SavedMediaScreen
import com.frontr.app.feature.search.SearchContent
import com.frontr.app.feature.search.SearchUiState
import com.frontr.app.feature.settings.SettingsScreen
import com.frontr.app.feature.timeline.TimelineScreen
import com.frontr.app.feature.welcome.rememberSetupTiles
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.component.LocalLeftHanded
import com.frontr.app.ui.component.SetupTile
import com.frontr.app.ui.component.SyncFrequency
import com.frontr.app.ui.component.ZoneAlertDialog
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 97, the behaviour of Left-handed: the frame gives LocalLeftHanded from the setting, the Settings switch and the
 * guide's tile flip it, a kit dialog lays its buttons the other way round, Folders' Add stays at the bottom centre, and
 * Frontr's own rows (a recent search, saved media, a community's header) lay their button on the thumb's side; then
 * Home and Appearance with it on, on a phone by day and by night.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/LeftHandedTest.kt#LeftHandedTest
 * Home reads its posts from the cache with no request, as TabTopTest starts it:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/navigation/TabTopTest.kt#start
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class LeftHandedTest : ScreenshotBase() {

    @Before
    fun start() {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        // No request leaves the test.
        val answered = module {
            single {
                val client = HttpClient(OkHttp) {
                    engine {
                        addInterceptor { chain ->
                            Response.Builder()
                                .request(chain.request())
                                .protocol(Protocol.HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .body("".toResponseBody("text/html".toMediaType()))
                                .build()
                        }
                    }
                }
                RedditApi(client, HostThrottle(), get<RequestLog>(), { null }, WebCookieJar())
            }
        }
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule, answered)
        }
    }

    @After
    fun stop() = stopKoin()

    private fun store() = GlobalContext.get().get<SettingsStore>()

    private var shows = 0

    private fun show(settings: Settings = Settings(), body: @Composable () -> Unit) {
        val shown = shows++
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                FrontrSurface(settings, dynamicColor = false) { key(shown) { ReadableScroll { body() } } }
            }
        }
        compose.waitForIdle()
    }

    private fun left(node: SemanticsNode) = node.boundsInRoot.left

    private fun text(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()

    private fun button(description: String) =
        compose.onNodeWithContentDescription(description, useUnmergedTree = true).fetchSemanticsNode()

    @Test
    fun theFrameGivesTheSettingBothWays() {
        listOf(false, true).forEach { left ->
            var seen: Boolean? = null
            show(Settings(leftHanded = left)) { seen = LocalLeftHanded.current }
            assertEquals(left, seen)
        }
    }

    @Composable
    private fun SettingsPage() = SettingsScreen(onOpenDebugLog = {}, onOpenWelcome = {}, onOpenSavedMedia = {})

    private fun openLeftHanded() {
        compose.onAllNodesWithText("Appearance").onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Left-handed"))
        compose.waitForIdle()
    }

    @Test
    fun theSwitchFlipsTheSetting() {
        assertFalse(store().settings.value.leftHanded)
        show { SettingsPage() }
        openLeftHanded()
        compose.onNodeWithText("Left-handed").performClick()
        compose.waitForIdle()
        assertTrue(store().settings.value.leftHanded)
        compose.onNodeWithText("Left-handed").performClick()
        compose.waitForIdle()
        assertFalse(store().settings.value.leftHanded)
    }

    @Test
    fun theGuideTileFlipsTheSettingAndIsNeverAStepLeft() {
        var tile: SetupTile? = null
        show { tile = rememberSetupTiles().first { it.id == "leftHanded" } }
        assertEquals("Off", tile!!.state)
        assertTrue(tile!!.done)
        assertFalse(tile!!.required)
        compose.runOnIdle { tile!!.onClick() }
        compose.waitForIdle()
        assertTrue(store().settings.value.leftHanded)
        assertEquals("On", tile!!.state)
    }

    // A dialog's confirm button sits on the thumb's side: the right by default, the left when it is on.
    @Test
    fun aKitDialogSwapsItsButtons() {
        listOf(false, true).forEach { left ->
            show(Settings(leftHanded = left)) {
                ZoneAlertDialog(
                    onDismissRequest = {},
                    confirmButton = { Text("Confirm") },
                    dismissButton = { Text("Dismiss") }
                )
            }
            assertEquals("confirm after dismiss unless left-handed", !left, left(text("Confirm")) > left(text("Dismiss")))
        }
    }

    // The button's place is set once when it is first drawn, so each way gets its own activity (its own test).
    private fun foldersAddCentreAndWidth(left: Boolean): Pair<Float, Float> {
        show(Settings(leftHanded = left)) {
            FoldersContent(
                rows = emptyList<AccountRow>(),
                folders = listOf(FollowedAccount.MAIN),
                open = null,
                snapFraction = null,
                onSnapFraction = {},
                onToggle = {},
                onRename = {},
                onDelete = {},
                onFile = { _, _ -> },
                onCreate = {}
            )
        }
        return text("New folder").boundsInRoot.center.x to compose.onRoot().fetchSemanticsNode().boundsInRoot.width
    }

    @Test
    fun foldersAddStartsAtTheBottomCentreByDefault() {
        val (centre, width) = foldersAddCentreAndWidth(left = false)
        assertTrue("$centre of $width", kotlin.math.abs(centre - width / 2) < width / 10)
    }

    @Test
    fun foldersAddStaysAtTheBottomCentreWhenLeftHandedIsOn() {
        val (centre, width) = foldersAddCentreAndWidth(left = true)
        assertTrue("$centre of $width", kotlin.math.abs(centre - width / 2) < width / 10)
    }

    @Test
    fun aRecentSearchLaysItsRemoveOnTheThumbsSide() {
        listOf(false, true).forEach { left ->
            show(Settings(leftHanded = left)) {
                SearchContent(
                    state = SearchUiState(query = "", loaded = true, savedCount = 1, results = emptyList()),
                    typed = "",
                    showCounts = true,
                    onQueryChange = {},
                    onOpenPost = {},
                    onOpenFeed = {},
                    onDownload = { _, _ -> },
                    focusRequest = false,
                    recentSearchQueries = listOf("grapheneos")
                )
            }
            assertEquals("left-handed $left", left, left(button("Remove grapheneos")) < left(text("grapheneos")))
        }
    }

    @Test
    fun savedMediaLaysItsDeletesOnTheThumbsSide() {
        val offline = GlobalContext.get().get<OfflineMedia>()
        offline.fileFor("t3_1abcde", "android", 0, MediaItem("https://i.redd.it/a.jpg", "https://i.redd.it/a.jpg", MediaType.PHOTO))
            .writeBytes(ByteArray(2_048))
        listOf(false, true).forEach { left ->
            show(Settings(leftHanded = left)) { SavedMediaScreen(onBack = {}, onOpenPost = {}) }
            compose.waitUntil(10_000) { compose.onAllNodesWithText("r/android", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            compose.waitForIdle()
            assertEquals("left-handed $left", left, left(text("Delete all")) < left(text("r/android")))
            // The post's own line is the lowest of those naming its file count.
            val post = compose.onAllNodesWithText("1 file, ", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().maxBy { it.boundsInRoot.top }
            assertEquals("left-handed $left", left, left(button("Delete this post's media")) < left(post))
        }
    }

    // The icon stays at the start both ways. Follow comes right after it when left-handed, last otherwise.
    @Test
    fun aCommunitysHeaderBringsFollowToTheThumbsSide() {
        listOf(false, true).forEach { left ->
            show(Settings(leftHanded = left)) {
                ProfileHeader(
                    handle = "android", name = "Android", feed = null, isFollowing = false,
                    onToggleFollow = {}, onOpenAvatar = {}, onOpenBanner = {}, onAddToHome = {}
                )
            }
            val follow = text("Follow").boundsInRoot
            val icon = button("Sub icon").boundsInRoot
            assertEquals("left-handed $left", left, follow.left < left(button("Add to home screen")))
            assertTrue("the icon stays", icon.left < follow.left)
            assertTrue("never over the icon", follow.left >= icon.right)
        }
    }

    // A phone by day and by night with the setting on, taken as ScreenshotBase's capture, which has no Left-handed.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/ScreenshotBase.kt#capture
    private fun picture(name: String, interact: () -> Unit, body: @Composable () -> Unit) {
        listOf(false, true).forEach { night ->
            show(Settings(themeMode = if (night) ThemeMode.DARK else ThemeMode.LIGHT, leftHanded = true), body)
            interact()
            compose.onRoot().captureRoboImage(
                "src/test/screenshots/${name}_phone_${if (night) "dark" else "light"}.png",
                roborazziOptions = RoborazziOptions(
                    compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
                    recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
                )
            )
        }
    }

    @Test
    fun appearance() {
        store().update { it.copy(leftHanded = true) }
        picture("settings_appearance_left_handed", ::openLeftHanded) { SettingsPage() }
    }

    @Test
    fun home() {
        val koin = GlobalContext.get()
        store().update { it.copy(welcomeSeen = true, launchRefresh = SyncFrequency.NEVER, storedPostsSwept = true, leftHanded = true) }
        koin.get<AccountStore>().add("android")
        runBlocking {
            koin.get<FeedCache>().write(
                Feed("android", "r/Android", listOf(DraftPosts[0]), "www.reddit.com", FIXED_NOW)
            )
        }
        val title = DraftPosts[0].text.substringBefore("\n")
        picture("home_left_handed", {
            compose.waitUntil(10_000) { compose.onAllNodesWithText(title, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }) {
            TimelineScreen(onOpenAccounts = {}, onOpenPost = {}, onOpenFeed = {}, onOpenSearch = {}, onOpenFolders = {})
        }
    }
}
