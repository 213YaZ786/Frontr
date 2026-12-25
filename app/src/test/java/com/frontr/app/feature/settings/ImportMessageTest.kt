package com.frontr.app.feature.settings

import android.net.Uri
import android.os.Looper
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.core.media.OfflineMedia
import com.frontr.app.core.model.FeedSort
import com.frontr.app.core.model.FollowedAccount
import com.frontr.app.core.model.Post
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.accounts.SubscriptionCodec
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.marks.Marks
import com.frontr.app.data.marks.PostMarks
import com.frontr.app.data.mute.MutedWord
import com.frontr.app.data.mute.MutedWordStore
import com.frontr.app.data.settings.Settings
import com.frontr.app.data.settings.SettingsStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Point 102, one backup file: what an import adds and the line it leaves, its settings waiting for a yes.
 * The view model built from its parts over the app's own files, a file of the reader's picked by its address, the main
 * looper run until the message is set:
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/feature/settings/ImportMessageTest.kt#ImportMessageTest
 * The backup's cases follow QuaX's own test of its backup:
 * https://raw.githubusercontent.com/Teskann/QuaX/master/test/settings/settings_data_test.dart
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [36])
class ImportMessageTest {

    private val context get() = RuntimeEnvironment.getApplication()
    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var settings: SettingsStore
    private lateinit var marks: PostMarks
    private lateinit var mutedWords: MutedWordStore

    @Before
    fun setUp() {
        context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        settings = SettingsStore(context)
        marks = PostMarks(context)
        mutedWords = MutedWordStore(context.filesDir)
        settingsViewModel = SettingsViewModel(
            settings,
            FeedCache(context, RequestLog()),
            AccountStore(context),
            OfflineMedia(context),
            context,
            marks,
            mutedWords
        )
    }

    // The file is read on Dispatchers.IO and the message set back on the main thread: the looper runs until it is.
    private fun importText(text: String): String? {
        val file = File(context.cacheDir, "import.txt").apply { writeText(text) }
        settingsViewModel.messageShown()
        settingsViewModel.importAccounts(Uri.fromFile(file))
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            settingsViewModel.message.value?.let { return it }
            Thread.sleep(10)
        }
        return settingsViewModel.message.value
    }

    @Test
    fun `one subreddit is said in the singular`() {
        assertEquals("Followed 1 new subreddit", importText("r/Android"))
    }

    @Test
    fun `several in the plural, a folder in the singular`() {
        val export = SubscriptionCodec.export(
            listOf(FollowedAccount(handle = "android", folder = "Tech"), FollowedAccount(handle = "linux", folder = "Tech")),
            listOf(FollowedAccount.MAIN, "Tech")
        )
        assertEquals("Followed 2 new subreddits, in 1 folder", importText(export))
    }

    @Test
    fun `a subreddit already followed is counted apart`() {
        importText("android")
        assertEquals("Followed 1 new subreddit, 1 already followed", importText("android, linux"))
    }

    private fun post(id: String) = Post(
        id = "t3_$id", authorHandle = "android", authorName = "r/Android", text = "Post $id",
        publishedAtMillis = 1_750_000_000_000, permalink = "https://www.reddit.com/r/Android/comments/$id/"
    )

    private val backup = SubscriptionCodec.export(
        listOf(FollowedAccount(handle = "android", folder = "Tech", sort = FeedSort.NEW)),
        listOf(FollowedAccount.MAIN, "Empty", "Tech"),
        marks = Marks(liked = listOf(post("1aaaaa"), post("1bbbbb")), archived = listOf(post("1ccccc"))),
        mutedWords = listOf(MutedWord("election")),
        settings = Settings(pureBlack = true, glass = false)
    )

    @Test
    fun `a backup brings its posts and words, and its settings on a yes alone`() {
        assertEquals("Followed 1 new subreddit, in 2 folders, 3 posts, 1 word", importText(backup))
        assertEquals(listOf("t3_1aaaaa", "t3_1bbbbb"), marks.marks.value.liked.map { it.id })
        assertEquals(listOf("t3_1ccccc"), marks.marks.value.archived.map { it.id })
        assertEquals(listOf("election"), mutedWords.items.value.map { it.value })
        assertEquals(FeedSort.NEW, AccountStore(context).accounts.value.single().sort)
        assertTrue("Empty" in AccountStore(context).folders.value)
        // Asked, not used.
        assertEquals(Settings(), settings.current)
        assertNotNull(settingsViewModel.settingsToImport.value)
        settingsViewModel.importSettings()
        assertEquals(Settings(pureBlack = true, glass = false), settings.current)
        assertNull(settingsViewModel.settingsToImport.value)
    }

    @Test
    fun `Keep mine leaves the settings, and the same settings are not asked`() {
        importText(backup)
        settingsViewModel.keepSettings()
        assertEquals(Settings(), settings.current)
        assertNull(settingsViewModel.settingsToImport.value)
        settings.update { it.copy(pureBlack = true, glass = false) }
        assertEquals("Followed 0 new subreddits, 1 already followed, in 2 folders", importText(backup))
        assertNull(settingsViewModel.settingsToImport.value)
    }

    @Test
    fun `nothing of the phone is removed or replaced`() {
        marks.toggleLike(post("1zzzzz"))
        marks.toggleLike(post("1aaaaa").copy(text = "Kept here"))
        mutedWords.addMutedWord("spoiler")
        importText(backup)
        assertEquals(listOf("t3_1aaaaa", "t3_1zzzzz", "t3_1bbbbb"), marks.marks.value.liked.map { it.id })
        assertEquals("Kept here", marks.marks.value.liked.first().text)
        assertEquals(listOf("spoiler", "election"), mutedWords.items.value.map { it.value })
    }

    @Test
    fun `another app's file, a broken one and one too big are said plainly`() {
        assertEquals("That file is from another app", importText("""{"version":3,"tasks":[{"title":"Milk"}]}"""))
        assertEquals("That file is from another app", importText("""{"exported_by":"MTGA","subscriptions":[{"screen_name":"nasa"}]}"""))
        assertEquals("No subreddits found in that file", importText("""{"subscriptions":[{"screen_name":"NA"""))
        assertEquals("That file is too big", importText(" ".repeat(SubscriptionCodec.MAX_BYTES.toInt() + 1)))
        assertTrue(AccountStore(context).accounts.value.isEmpty())
    }
}
