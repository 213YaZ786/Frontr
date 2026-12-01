package com.frontr.app.screenshot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import androidx.compose.ui.test.onAllNodesWithText
import com.frontr.app.feature.accounts.AccountsScreen
import com.frontr.app.feature.media.SavedMediaScreen
import com.frontr.app.feature.search.SearchScreen
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.AppBarWithSearch
import com.frontr.app.ui.component.BarTitle
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.FloatingTopBar
import com.frontr.app.ui.component.FolderSwitch
import com.frontr.app.ui.component.GlassSearchField
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.component.ScreenBanner
import com.frontr.app.ui.component.SearchCapsuleField
import com.frontr.app.ui.icon.FrontrIcons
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
 * DRAFT for the user's yes (requests.md point 42), nothing of app/src/main changes: every view's empty page says that
 * view's own words and nothing else, each state alone under its screen's top with no list footer. Drawn with the real
 * EmptyZone, A2Capsule (Home's capsule, HomeTopDraftScreenshotTest's), PostCard, FloatingTopBar, GlassSearchField and
 * ScreenBanner; only the words are the proposal.
 * Pictures: empty_views_liked_draft, _archived_, _folder_no_subs_, _folder_no_posts_, _all_none_, _older_failed_ (Home),
 * _subs_none_, _subs_folder_ (Subreddits), _search_none_, _search_ready_, _search_nomatch_ (Search), _saved_media_,
 * _activity_log_, _sub_page_; each with its _edge_font200 and _edge_narrow.
 * Ported from HideReadDraftScreenshotTest (its Koin start, its capsule over EmptyZone, its capture and captureEdge
 * pairs):
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/HideReadDraftScreenshotTest.kt#HideReadDraftScreenshotTest
 * not ported: FeedMenu and its MenuOverScreen (no menu opens in these pictures), the "now" picture (today's words are
 * told by requests.md point 42). A sub's header is stood for by ScreenBanner (SubHeaderDraftScreenshotTest's
 * DraftHeader is private).
 */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class EmptyViewsDraftScreenshotTest : ScreenshotBase() {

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
    fun liked() = capture("empty_views_liked_draft") { HomeEmpty("Liked", "No liked posts", "Hold a post, then tap Like.") }

    @Test
    fun likedEdge() = captureEdge("empty_views_liked_draft") { HomeEmpty("Liked", "No liked posts", "Hold a post, then tap Like.") }

    @Test
    fun archived() = capture("empty_views_archived_draft") { HomeEmpty("Archived", "No archived posts", "Hold a post, then tap Archive.") }

    @Test
    fun archivedEdge() = captureEdge("empty_views_archived_draft") { HomeEmpty("Archived", "No archived posts", "Hold a post, then tap Archive.") }

    @Test
    fun folderNoSubs() = capture("empty_views_folder_no_subs_draft") { HomeEmpty("News", "Nothing in News", "File subreddits here in Folders.", "Open Folders") }

    @Test
    fun folderNoSubsEdge() = captureEdge("empty_views_folder_no_subs_draft") { HomeEmpty("News", "Nothing in News", "File subreddits here in Folders.", "Open Folders") }

    @Test
    fun folderNoPosts() = capture("empty_views_folder_no_posts_draft") { HomeEmpty("News", "No posts in News", "Pull down to refresh.") }

    @Test
    fun folderNoPostsEdge() = captureEdge("empty_views_folder_no_posts_draft") { HomeEmpty("News", "No posts in News", "Pull down to refresh.") }

    @Test
    fun allNone() = capture("empty_views_all_none_draft") { HomeEmpty("All", "No posts yet", "Pull down to refresh.") }

    @Test
    fun allNoneEdge() = captureEdge("empty_views_all_none_draft") { HomeEmpty("All", "No posts yet", "Pull down to refresh.") }

    @Test
    fun olderFailed() = capture("empty_views_older_failed_draft") { OlderFailed() }

    @Test
    fun olderFailedEdge() = captureEdge("empty_views_older_failed_draft") { OlderFailed() }

    // The real screens, with the app's Koin module and empty stores: Subreddits with nobody followed, Search with nothing
    // saved, Saved media with nothing saved. The state is read from disk off the main thread: the picture waits for its
    // words, as the Compose testing guide's waitUntil does
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/ComposeUiTest.kt#waitUntil
    private fun awaiting(text: String): () -> Unit = {
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    @Test
    fun subsNone() = capture("empty_views_subs_none_draft", interact = awaiting("No subreddits yet")) {
        AccountsScreen(onOpenFeed = {}, onOpenFolders = {})
    }

    @Test
    fun subsNoneEdge() = captureEdge("empty_views_subs_none_draft", interact = awaiting("No subreddits yet")) {
        AccountsScreen(onOpenFeed = {}, onOpenFolders = {})
    }

    @Test
    fun subsFolder() = capture("empty_views_subs_folder_draft") { SubsEmpty("News", "Nothing in News", "File subreddits here in Folders.", "Open Folders") }

    @Test
    fun subsFolderEdge() = captureEdge("empty_views_subs_folder_draft") { SubsEmpty("News", "Nothing in News", "File subreddits here in Folders.", "Open Folders") }

    @Test
    fun searchNone() = capture("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
        SearchScreen(onBack = {}, onOpenPost = {}, onOpenFeed = {})
    }

    @Test
    fun searchNoneEdge() = captureEdge("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
        SearchScreen(onBack = {}, onOpenPost = {}, onOpenFeed = {})
    }

    @Test
    fun searchReady() = capture("empty_views_search_ready_draft") { SearchEmpty(typed = "", placeholder = "Search 1,204 saved posts", line = null) }

    @Test
    fun searchReadyEdge() = captureEdge("empty_views_search_ready_draft") { SearchEmpty(typed = "", placeholder = "Search 1,204 saved posts", line = null) }

    @Test
    fun searchNoMatch() = capture("empty_views_search_nomatch_draft") { SearchEmpty(typed = "zzzq", placeholder = "Search 1,204 saved posts", line = "No saved post matches") }

    @Test
    fun searchNoMatchEdge() = captureEdge("empty_views_search_nomatch_draft") { SearchEmpty(typed = "zzzq", placeholder = "Search 1,204 saved posts", line = "No saved post matches") }

    @Test
    fun savedMedia() = capture("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
        SavedMediaScreen(onBack = {}, onOpenPost = {})
    }

    @Test
    fun savedMediaEdge() = captureEdge("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
        SavedMediaScreen(onBack = {}, onOpenPost = {})
    }

    // The Activity log's empty page is drawn by ActivityLogGutterDraftScreenshotTest with the real screen.

    @Test
    fun subPage() = capture("empty_views_sub_page_draft") { SubPage() }

    @Test
    fun subPageEdge() = captureEdge("empty_views_sub_page_draft") { SubPage() }

    // Home on a feed with nothing to show: the capsule with the feed's name, then the state alone.
    @Composable
    private fun HomeEmpty(feed: String, title: String, message: String, action: String? = null) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(Modifier.padding(horizontal = LocalReadableInset.current)) {
                Column { A2Capsule(feed, HomeHints, alert = false, onSwitch = {}) }
            }
            EmptyZone(title = title, message = message, actionLabel = action, onAction = action?.let { {} }, modifier = Modifier.weight(1f))
        }
    }

    // The last card, then the one line and its button, centred, in place of the footer.
    @Composable
    private fun OlderFailed() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(Modifier.padding(horizontal = LocalReadableInset.current)) {
                Column { A2Capsule("All", HomeHints, alert = false, onSwitch = {}) }
            }
            Column(Modifier.padding(horizontal = LocalReadableInset.current)) {
                PostCard(post = DraftPosts.last(), onClick = {}, onOpenLink = {}, onDownload = {})
            }
            Column(
                Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Older posts did not load",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                BoldButton(onClick = {}) { Text("Try again") }
            }
        }
    }

    // Subreddits: the capsule's search field (and the folder switch when a folder is chosen), then the state.
    @Composable
    private fun SubsEmpty(folder: String?, title: String, message: String, action: String? = null) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(Modifier.padding(horizontal = LocalReadableInset.current)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AppBarWithSearch(
                        inputField = {
                            SearchCapsuleField(
                                searchIcon = FrontrIcons.Search,
                                value = "",
                                onValueChange = {},
                                hints = listOf("Subreddit name or link", "Subreddit name"),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions()
                            )
                        },
                        navigationIcon = folder?.let {
                            { FolderSwitch(icon = FrontrIcons.Folder, trailingIcon = ExpandMore, label = it, expanded = false, onClick = {}) }
                        },
                        actions = null
                    )
                }
            }
            EmptyZone(title = title, message = message, actionLabel = action, onAction = action?.let { {} }, modifier = Modifier.weight(1f))
        }
    }

    // Search: the capsule with Back, the glass field, and under it one centred line when there is one.
    @Composable
    private fun SearchEmpty(typed: String, placeholder: String, line: String?) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            FloatingTopBar(title = { BarTitle("Search") }, navigationIcon = { BackBox() })
            Column(Modifier.padding(horizontal = 16.dp + LocalReadableInset.current), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                GlassSearchField(
                    value = typed,
                    onValueChange = {},
                    placeholder = placeholder,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                )
                if (line != null) {
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Saved media and Activity log: the floating capsule with Back, then the state.
    @Composable
    private fun BarPage(bar: String, title: String, message: String) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            FloatingTopBar(title = { BarTitle(bar) }, navigationIcon = { BackBox() })
            EmptyZone(title = title, message = message, modifier = Modifier.weight(1f))
        }
    }

    // A sub's page: its header, then the state under it.
    @Composable
    private fun SubPage() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            ScreenBanner(title = "r/Android", subtitle = "Android news, reviews and help")
            EmptyZone(title = "No posts yet", message = "Pull down to refresh.", modifier = Modifier.weight(1f))
        }
    }

    // The 48 dp target of the other drafts' bars.
    @Composable
    private fun BackBox() {
        Box(Modifier.size(48.dp).clickable(onClick = {}), contentAlignment = Alignment.Center) {
            Icon(FrontrIcons.ArrowBack, contentDescription = "Back")
        }
    }
}
