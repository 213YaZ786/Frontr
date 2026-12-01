package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.CapsuleMenuOffset
import com.frontr.app.feature.timeline.AllReadState
import com.frontr.app.feature.timeline.HideReadGroup
import com.frontr.app.ui.component.DropdownMenuGroup
import com.frontr.app.ui.component.SelectableDropdownMenuItem
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT for the user's yes (requests.md point 37), nothing of app/src/main changes: "Hide read" in Home's feed menu.
 * hide_read_menu_now: today's menu as TimelineScreen.kt:219-240 builds it (All with its count and two folders, then
 * Liked and Archived), All selected.
 * hide_read_menu_draft: a third group holding the checked row "Hide read" (GlassMenu.kt's CheckableDropdownMenuItem), the
 * way NetNewsWire's sidebar keeps its "Hide Read Feeds" filter
 * https://raw.githubusercontent.com/Ranchero-Software/NetNewsWire/main/Modules/Account/Sources/Account/SidebarItem.swift#readFiltered
 * hide_read_empty_draft: Home when every post is read, TimelineScreen's EmptyState (EmptyZone) with its way back.
 * Each draft also with its 200 % text and 360 dp edges. The menu is a Popup that Robolectric does not draw:
 * MenuOverScreen (HomeTopDraftScreenshotTest) stands for it.
 * not ported: SidebarItem's other members (its Feed and Folder cases, unread counts, the ID and the children), the
 * per-feed storage of the filter (code, not a picture)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class HideReadDraftScreenshotTest : ScreenshotBase() {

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
    fun now() = capture("hide_read_menu_now") { FeedMenu(hideRead = null) }

    @Test
    fun draft() = capture("hide_read_menu_draft") { FeedMenu(hideRead = true) }

    @Test
    fun draftEdge() = captureEdge("hide_read_menu_draft") { FeedMenu(hideRead = true) }

    @Test
    fun empty() = capture("hide_read_empty_draft") { AllRead() }

    @Test
    fun emptyEdge() = captureEdge("hide_read_empty_draft") { AllRead() }

    // [hideRead] null: today's two groups; otherwise the third group with the row checked or not.
    @Composable
    private fun FeedMenu(hideRead: Boolean?) {
        var anchor by remember { mutableStateOf(IntOffset.Zero) }
        val groups = if (hideRead == null) 2 else 3
        MenuOverScreen(
            open = true,
            anchor = anchor,
            contentOffset = CapsuleMenuOffset,
            screen = { HomeScreen { A2Capsule("All", HomeHints, alert = false, onSwitch = { anchor = it }) } }
        ) {
            DropdownMenuGroup(index = 0, count = groups) {
                SelectableDropdownMenuItem(selected = true, onClick = {}, text = "All", count = 12)
                SelectableDropdownMenuItem(selected = false, onClick = {}, text = "Tech", count = 7)
                SelectableDropdownMenuItem(selected = false, onClick = {}, text = "News", count = 5)
            }
            DropdownMenuGroup(index = 1, count = groups) {
                listOf("Liked", "Archived").forEach { SelectableDropdownMenuItem(selected = false, onClick = {}, text = it) }
            }
            if (hideRead != null) {
                HideReadGroup(checked = hideRead, onCheckedChange = {})
            }
        }
    }

    // The capsule, then the screen's own empty state.
    @Composable
    private fun AllRead() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(Modifier.padding(horizontal = LocalReadableInset.current)) {
                Column { A2Capsule("All", HomeHints, alert = false, onSwitch = {}) }
            }
            AllReadState(onShowRead = {}, modifier = Modifier.weight(1f))
        }
    }
}
