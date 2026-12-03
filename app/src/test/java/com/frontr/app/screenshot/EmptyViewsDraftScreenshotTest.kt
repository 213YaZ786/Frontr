package com.frontr.app.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import androidx.compose.ui.test.onAllNodesWithText
import com.frontr.app.feature.accounts.AccountsScreen
import com.frontr.app.feature.feed.ProfileHeader
import com.frontr.app.feature.media.SavedMediaScreen
import com.frontr.app.feature.search.SearchScreen
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.EmptyZone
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
 * Every view's empty page (requests.md points 42 and 67), drawn by the app's own composables: the real AccountsScreen,
 * SearchScreen and SavedMediaScreen with the app's Koin module and empty stores, and elsewhere the real EmptyZone with
 * the very words its screen passes, laid as that screen's list lays it: Home's views (TimelineScreen's view-empty item,
 * fillParentMaxHeight(0.7f)), a folder of Subreddits with nothing filed (AccountsScreen, 0.7f) and a sub's page with no
 * post (FeedScreen: the real ProfileHeader, then 0.5f).
 * Pictures: empty_views_liked_draft, _archived_, _folder_no_subs_, _folder_no_posts_, _all_none_ (Home), _subs_none_,
 * _subs_folder_ (Subreddits), _search_none_ (Search), _saved_media_, _sub_page_; each with its _edge_font200 and
 * _edge_narrow. Beside them saved_media_draft, the same real SavedMediaScreen with files on disk (point 74).
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/EmptyViewsDraftScreenshotTest.kt#EmptyViewsDraftScreenshotTest
 * not ported: HomeEmpty (its A2Capsule was HomeTopDraftScreenshotTest's copy of Home's top; Home's banner is private to
 * TimelineScreen, so the state is drawn alone where the list puts it)
 * not ported: OlderFailed (a copy of TimelineScreen's private TimelineFooter: empty_views_older_failed_draft is no longer
 * drawn)
 * not ported: SubsEmpty (a copy of Subreddits' capsule: the state is drawn alone where AccountsScreen's list puts it)
 * not ported: SearchEmpty (a copy of Search's top and field: empty_views_search_ready_draft and
 * empty_views_search_nomatch_draft are no longer drawn, SearchScreenshotTest draws the real SearchScreen with saved posts)
 * not ported: BarPage (unused: the Activity log's empty page is ActivityLogGutterDraftScreenshotTest's real screen)
 * not ported: SubPage's ScreenBanner (a stand-in for the sub's header: the real ProfileHeader is drawn)
 * not ported: BackBox (the drafts' back button, with the copies above)
 */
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

    // Home, TimelineScreen's view-empty item: Liked, Archived, a folder with no subreddit (Open Folders), a folder with
    // no post, All with no post.
    @Test
    fun liked() = capture("empty_views_liked_draft") { HomeState("No liked posts", "Hold a post, then tap Like") }

    @Test
    fun likedEdge() = captureEdge("empty_views_liked_draft") { HomeState("No liked posts", "Hold a post, then tap Like") }

    @Test
    fun archived() = capture("empty_views_archived_draft") { HomeState("No archived posts", "Hold a post, then tap Archive") }

    @Test
    fun archivedEdge() = captureEdge("empty_views_archived_draft") { HomeState("No archived posts", "Hold a post, then tap Archive") }

    @Test
    fun folderNoSubs() = capture("empty_views_folder_no_subs_draft") { HomeState("Nothing in News", "File subreddits here", "Open Folders") }

    @Test
    fun folderNoSubsEdge() = captureEdge("empty_views_folder_no_subs_draft") { HomeState("Nothing in News", "File subreddits here", "Open Folders") }

    @Test
    fun folderNoPosts() = capture("empty_views_folder_no_posts_draft") { HomeState("No posts in News", "Pull down to refresh") }

    @Test
    fun folderNoPostsEdge() = captureEdge("empty_views_folder_no_posts_draft") { HomeState("No posts in News", "Pull down to refresh") }

    @Test
    fun allNone() = capture("empty_views_all_none_draft") { HomeState("No posts yet", "Pull down to refresh") }

    @Test
    fun allNoneEdge() = captureEdge("empty_views_all_none_draft") { HomeState("No posts yet", "Pull down to refresh") }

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

    // Subreddits on a folder with nothing filed, AccountsScreen's own EmptyZone.
    @Test
    fun subsFolder() = capture("empty_views_subs_folder_draft") { ListState(0.7f, "Nothing in News", "File subreddits here", "Open Folders") }

    @Test
    fun subsFolderEdge() = captureEdge("empty_views_subs_folder_draft") { ListState(0.7f, "Nothing in News", "File subreddits here", "Open Folders") }

    @Test
    fun searchNone() = capture("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
        SearchScreen(onBack = {}, onOpenPost = {}, onOpenFeed = {})
    }

    @Test
    fun searchNoneEdge() = captureEdge("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
        SearchScreen(onBack = {}, onOpenPost = {}, onOpenFeed = {})
    }

    @Test
    fun savedMedia() = capture("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
        SavedMediaScreen(onBack = {}, onOpenPost = {})
    }

    @Test
    fun savedMediaEdge() = captureEdge("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
        SavedMediaScreen(onBack = {}, onOpenPost = {})
    }

    // Saved media with files on disk (requests.md point 74: the title bare and pinned, the subs under it), the real
    // screen reading the folder OfflineMedia lists, named as OfflineMedia.name writes them: handle__postId__index.ext.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/core/media/OfflineMedia.kt#name
    private fun seedSavedMedia() {
        val context = compose.activity.applicationContext
        val folder = java.io.File(context.getExternalFilesDir(null) ?: context.filesDir, "media").apply { mkdirs() }
        listOf(
            "android__1pq7aa__0.jpg" to 2_400_000L,
            "android__1pq7aa__1.jpg" to 1_850_000L,
            "android__1pn2bb__0.mp4" to 14_200_000L,
            "grapheneos__1pr0cc__0.jpg" to 640_000L,
            "astronomy__1pk9dd__0.jpg" to 5_300_000L
        ).forEach { (name, bytes) ->
            // A sparse file of that length: the screen reads only its size.
            java.io.RandomAccessFile(java.io.File(folder, name), "rw").use { it.setLength(bytes) }
        }
    }

    @Test
    fun savedMediaFull() {
        seedSavedMedia()
        capture("saved_media_draft", interact = awaiting("r/android")) { SavedMediaScreen(onBack = {}, onOpenPost = {}) }
    }

    @Test
    fun savedMediaFullEdge() {
        seedSavedMedia()
        captureEdge("saved_media_draft", interact = awaiting("r/android")) { SavedMediaScreen(onBack = {}, onOpenPost = {}) }
    }

    // The Activity log's empty page is drawn by ActivityLogGutterDraftScreenshotTest with the real screen.

    @Test
    fun subPage() = capture("empty_views_sub_page_draft") { SubPage() }

    @Test
    fun subPageEdge() = captureEdge("empty_views_sub_page_draft") { SubPage() }

    // A Home view with nothing to show, where TimelineScreen's list puts it.
    @Composable
    private fun HomeState(title: String, message: String, action: String? = null) = ListState(0.7f, title, message, action)

    // The state as a lazy list's item takes it: [fraction] of the list's height, the words centred in it.
    @Composable
    private fun ListState(fraction: Float, title: String, message: String, action: String? = null) {
        val readable = LocalReadableInset.current
        LazyColumn(Modifier.fillMaxSize().systemBarsPadding()) {
            item(key = "empty") {
                EmptyZone(
                    title = title, message = message, actionLabel = action, onAction = action?.let { {} },
                    modifier = Modifier.fillParentMaxHeight(fraction).padding(horizontal = readable)
                )
            }
        }
    }

    // A sub's page with no post, as FeedScreen lists it: the real ProfileHeader, then its EmptyZone.
    @Composable
    private fun SubPage() {
        val readable = LocalReadableInset.current
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "header") {
                ProfileHeader(
                    handle = "Android", name = null, feed = null, isFollowing = false,
                    onToggleFollow = {}, onOpenAvatar = {}, onOpenBanner = {}
                )
            }
            item(key = "empty") {
                EmptyZone(
                    title = "No posts yet", message = "Pull down to refresh",
                    modifier = Modifier.fillParentMaxHeight(0.5f).padding(horizontal = readable)
                )
            }
        }
    }
}
