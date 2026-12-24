package com.frontr.app.feature.media

import com.frontr.app.ui.component.ZoneSurface
import androidx.compose.ui.res.pluralStringResource
import com.frontr.app.R
import androidx.compose.ui.graphics.Color
import com.frontr.app.ui.component.plus
import com.frontr.app.ui.component.BoldButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.PageGutter
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.frontr.app.ui.component.pageCanScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.frontr.app.ui.component.BoldIconButton
import com.frontr.app.ui.component.QuietButton
import com.frontr.app.ui.component.LocalLeftHanded
import com.frontr.app.ui.component.OneHandedMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.text.format.Formatter
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.FloatingTop
import com.frontr.app.ui.component.navigationBarBottom
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.icon.FrontrIcons
import org.koin.androidx.compose.koinViewModel

/**
 * What the app has saved so posts can be read with no network, and a way to
 * delete any of it.
 *
 * The files sit in the app's own folder, which Android 11 and later keep out
 * of the Files app, so a shortcut to the folder would lead nowhere on a modern
 * phone. This screen is that shortcut: the same list, reachable, and it knows
 * which account each file came from.
 */
// [onBack] stays for FrontrApp's route: the system back leaves the page, nothing on screen calls it.
@Composable
fun SavedMediaScreen(
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    viewModel: SavedMediaViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // "Saved media" bare and pinned in FloatingFrame's top, as Search's title; the subs scroll under it and fade out
    // (requests.md point 74). No bar, no back arrow: the system back leaves the page.
    // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
    // and the list itself from https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/media/SavedMediaScreen.kt#SavedMediaScreen
    // not ported: Search's GlassSearchField, its focusRequester and MediaViewer (this page has no field and opens posts).
    val listState = rememberLazyListState()
    FloatingFrame(
        bottom = navigationBarBottom(),
        scroll = listState,
        softEdge = true,
        top = { FloatingTop("Saved media") }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            if (state.groups.isEmpty()) {
                if (state.loading) {
                    Text(
                        "Reading the folder",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center).padding(32.dp)
                    )
                } else {
                    // The state alone, one title and one instruction (requests.md point 42).
                    EmptyZone(
                        title = "Nothing saved yet",
                        message = "Turn on saving in Settings, Media",
                        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = LocalReadableInset.current)
                    )
                }
                return@Box
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = LocalReadableInset.current,
                    end = LocalReadableInset.current,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 24.dp
                )
            ) {
                item(key = "total") {
                    Text(
                        pluralStringResource(R.plurals.files, state.fileCount, state.fileCount.toString()) + ", " +
                            Formatter.formatShortFileSize(context, state.totalBytes),
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalGlass.current?.headingTint ?: MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                    )
                }

                items(state.groups, key = { it.handle }) { group ->
                    AccountGroup(
                        group = group,
                        onOpenPost = onOpenPost,
                        onDeletePost = viewModel::deletePost,
                        onDeleteAccount = { viewModel.deleteAccount(group.handle) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountGroup(
    group: SavedMediaGroup,
    onOpenPost: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    // Left-handed, each row lays its Delete first, as the kit's ListCapsule lays its end, the words after it.
    val oneHandedMode = if (LocalLeftHanded.current) OneHandedMode.START else OneHandedMode.END
    val rowArrangement = if (oneHandedMode == OneHandedMode.START) Arrangement.spacedBy(12.dp) else Arrangement.SpaceBetween

    ZoneSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = 5.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = rowArrangement
            ) {
                val deleteAll: @Composable () -> Unit = { BoldButton(onClick = onDeleteAccount) { Text("Delete all") } }
                if (oneHandedMode == OneHandedMode.START) deleteAll()
                Column {
                    Text("r/${group.handle}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        pluralStringResource(R.plurals.files, group.files, group.files.toString()) + ", " +
                            Formatter.formatShortFileSize(context, group.bytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (oneHandedMode == OneHandedMode.END) deleteAll()
            }

            group.posts.forEach { post ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = rowArrangement
                ) {
                    val deletePost: @Composable () -> Unit = {
                        BoldIconButton(onClick = { onDeletePost(post.postId) }) {
                            Icon(FrontrIcons.Delete, contentDescription = "Delete this post's media")
                        }
                    }
                    if (oneHandedMode == OneHandedMode.START) deletePost()
                    QuietButton(onClick = { onOpenPost(post.postId) }) {
                        Text(
                            "${post.files} file${if (post.files == 1) "" else "s"}, " +
                                Formatter.formatShortFileSize(context, post.bytes)
                        )
                    }
                    if (oneHandedMode == OneHandedMode.END) deletePost()
                }
            }
        }
    }
}
