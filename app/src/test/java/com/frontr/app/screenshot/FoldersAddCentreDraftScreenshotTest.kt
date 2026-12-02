package com.frontr.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.BarTitle
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.BoldIconButton
import com.frontr.app.ui.component.MovableAction
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.LocalGlassBackdrop
import com.frontr.app.ui.glass.glassSource
import com.frontr.app.ui.glass.rememberGlassBackdrop
import com.frontr.app.ui.icon.FrontrIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT (requests.md), nothing of app/src/main changes: the Folders page with three folders and its "+" at the bottom
 * centre, above the system bar, in place of the bottom right corner. The "+" is the app's own MovableAction "New folder"
 * with its place kept as a snap fraction of 2.5 (the middle of the bottom side of its movement bounds, the clockwise
 * ring of getSnapFraction); the finger still moves it to either side. Pictures: folders_add_centre_draft and its _edge_
 * pictures at 200 % text and on 360 dp.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersFloatingAddDraftScreenshotTest.kt#FoldersFloatingAddDraftScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/MovableAction.kt#MovableAction
 * The page is FoldersScreen's (its folder zones, drawn closed: a copy, FolderZone is private there).
 * not ported: the draft's own MovableAdd, snapRectToClosestEdge copy and the lifted and snapped frames (MovableAction is the
 * app's own now); FoldersScreen's view model, rename, delete and open
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FoldersAddCentreDraftScreenshotTest : ScreenshotBase() {

    private val folders = listOf("Main" to 3, "Tech" to 5, "News" to 4)

    // MovableAction places itself after the first frame: frames are given before the picture.
    private fun settle() {
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    @Test
    fun centre() = capture("folders_add_centre_draft", interact = ::settle) { Page() }

    @Test
    fun edge() = captureEdge("folders_add_centre_draft", interact = ::settle) { Page() }

    // The page: the list recorded as the glass backdrop, the + floating over it as a sibling.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersFloatingAddDraftScreenshotTest.kt#Page
    @Composable
    private fun Page() {
        val look = LocalGlass.current
        val backdrop = rememberGlassBackdrop()
        CompositionLocalProvider(LocalGlassBackdrop provides backdrop.takeIf { look != null }) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().then(if (look != null) Modifier.glassSource(backdrop, look) else Modifier)) {
                    FolderList()
                }
                // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/MovableAction.kt#MovableAction
                MovableAction(
                    icon = FrontrIcons.Add,
                    label = "New folder",
                    snapFraction = 2.5f,
                    onSnapFraction = {},
                    onClick = {}
                )
            }
        }
    }

    // The list with the title as its first item: bold, centred, on the page with no zone, scrolling away with the list.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersFloatingAddDraftScreenshotTest.kt#FolderList
    @Composable
    private fun FolderList() {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp + LocalReadableInset.current,
                end = 16.dp + LocalReadableInset.current,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Box(
                    Modifier.fillMaxWidth().padding(top = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() } + 16.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) { BarTitle("Folders") }
                }
            }
            items(folders, key = { it.first }) { (name, count) -> FolderZone(name, count) }
        }
    }

    // A faithful copy of FolderZone (FoldersScreen.kt, private), closed, its corner from ShapeDefaults.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/FoldersFloatingAddDraftScreenshotTest.kt#FolderZone
    @Composable
    private fun FolderZone(name: String, count: Int) {
        ZoneSurface(shape = ShapeDefaults.ExtraLarge, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (count == 1) "1 subreddit" else "$count subreddits",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (name != "Main") {
                    BoldButton(onClick = {}) { Text("Rename") }
                    BoldIconButton(onClick = {}) {
                        Icon(FrontrIcons.Delete, contentDescription = "Delete $name", modifier = Modifier.size(20.dp))
                    }
                }
                BoldButton(onClick = {}) { Text("Open") }
            }
        }
    }
}
