package com.frontr.app.feature.settings

import com.frontr.app.core.update.UpdateMode
import com.frontr.app.R
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frontr.app.core.network.isTooLarge
import com.frontr.app.core.network.readAsBytes
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.marks.Marks
import com.frontr.app.data.marks.PostMarks
import com.frontr.app.data.mute.MutedWordStore
import kotlinx.serialization.json.JsonObject
import com.frontr.app.data.accounts.SubscriptionCodec
import com.frontr.app.data.cache.FeedCache
import com.frontr.app.data.settings.Settings
import coil3.SingletonImageLoader
import com.frontr.app.core.media.OfflineMedia
import com.frontr.app.data.settings.AutoDownload
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.data.settings.StartTab
import com.frontr.app.data.settings.ThemeMode
import com.frontr.app.sync.SyncWorker
import com.frontr.app.ui.component.SyncFrequency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val store: SettingsStore,
    private val cache: FeedCache,
    private val accounts: AccountStore,
    private val offline: OfflineMedia,
    private val context: Context,
    private val marks: PostMarks,
    private val muted: MutedWordStore
) : ViewModel() {

    /** One line to show after an import or export, then cleared. */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun messageShown() {
        _message.value = null
    }

    fun setKeepPostsDays(days: Int) {
        store.update { it.copy(keepPostsDays = days) }
        viewModelScope.launch {
            cache.applyRetention()
            offline.keepOnly(cache.storedPostIds())
            measureStorage()
        }
    }

    /** Writes the backup to a file the reader picked: subreddits, folders, likes, archives, muted words, settings. */
    fun exportAccounts(uri: Uri) {
        val list = accounts.accounts.value
        val folders = accounts.folders.value
        val settings = store.current
        viewModelScope.launch {
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    val text = SubscriptionCodec.export(list, folders, marks = marks.marks.value, mutedWords = muted.items.value, settings = settings)
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } != null
                }.getOrDefault(false)
            }
            _message.value = if (written) "Backup saved" else "Could not write that file"
        }
    }

    /**
     * Adds all a file the reader picked holds, nothing removed. Accepts
     * Frontr's files, or plain text with names; another app's is said so.
     */
    fun importAccounts(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream -> String(readAsBytes(stream, SubscriptionCodec.MAX_BYTES)) }
                }
            }
            val content = text.getOrNull()
            if (content == null) {
                _message.value = if (text.exceptionOrNull()?.isTooLarge() == true) "That file is too big" else "Could not read that file"
                return@launch
            }
            val data = withContext(Dispatchers.Default) {
                runCatching { SubscriptionCodec.importFromFile(content) }.getOrDefault(SubscriptionCodec.SettingsData())
            }
            _message.value = if (data.exportedByAnother) "That file is from another app" else importData(data)
        }
    }

    /**
     * Fritter's import, in its order: the settings, which here wait for a yes in [settingsToImport], then the
     * subscriptions, their groups and the posts, and ours, the muted words. What was added is said in one line, null when
     * the file has settings alone.
     * https://raw.githubusercontent.com/jonjomckay/fritter/master/lib/settings/_data.dart#L75-L122
     * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#importAccounts
     * not ported: _importFromFile's prefs.fromMap (in app/src/main/java/com/frontr/app/data/accounts/SubscriptionCodec.kt#fromMap)
     */
    private fun importData(data: SubscriptionCodec.SettingsData): String? {
        val settings = data.settings
        _settingsToImport.value = settings.takeIf { SubscriptionCodec.fromMap(store.current, it) != store.current }

        val userSubscriptions = data.userSubscriptions
        val added = accounts.addAll(userSubscriptions)
        val already = userSubscriptions.size - added

        val subscriptionGroups = data.subscriptionGroups
        subscriptionGroups.forEach { accounts.createFolder(it) }
        val folders = (userSubscriptions.mapNotNull { it.folder } + subscriptionGroups).distinctBy { it.lowercase() }.size

        val tweets = data.tweets
        val posts = marks.importData(tweets)
        val words = muted.addMutedWords(data.mutedWords)

        val text = listOfNotNull(
            if (folders > 0) context.resources.getQuantityString(R.plurals.folders_count, folders, folders.toString()) else null,
            if (posts > 0) context.resources.getQuantityString(R.plurals.posts_count, posts, posts) else null,
            if (words > 0) context.resources.getQuantityString(R.plurals.muted_words, words, words) else null
        ).joinToString(", ")
        return when {
            userSubscriptions.isNotEmpty() ->
                context.resources.getQuantityString(R.plurals.followed_new_subreddits, added, added.toString()) +
                    (if (already > 0) ", $already already followed" else "") +
                    (if (folders > 0) ", in $text" else if (text.isNotEmpty()) ", $text" else "")
            text.isNotEmpty() -> "Restored $text"
            tweets != Marks() || data.mutedWords.isNotEmpty() -> "Nothing new in that file"
            settings.isEmpty() -> "No subreddits found in that file"
            else -> null
        }
    }

    /** The settings of the file just read, when they differ from this phone's: the page asks before they are used. */
    private val _settingsToImport = MutableStateFlow<JsonObject?>(null)
    val settingsToImport: StateFlow<JsonObject?> = _settingsToImport.asStateFlow()

    fun keepSettings() {
        _settingsToImport.value = null
    }

    fun importSettings() {
        val settings = _settingsToImport.value ?: return
        store.update { SubscriptionCodec.fromMap(it, settings) }
        _settingsToImport.value = null
    }

    val settings: StateFlow<Settings> = store.settings

    private val _storageBytes = MutableStateFlow<Long?>(null)
    val storageBytes: StateFlow<Long?> = _storageBytes.asStateFlow()

    /**
     * Pictures Coil keeps on disk so a second look at a post costs nothing.
     *
     * Counted separately because it is what makes the number Android shows in
     * app info far larger than the saved posts. Those are text and weigh
     * kilobytes, the images weigh megabytes, and reading one number for the
     * other looks like the app is lying about its own size.
     */
    private val _imageCacheBytes = MutableStateFlow<Long?>(null)
    val imageCacheBytes: StateFlow<Long?> = _imageCacheBytes.asStateFlow()

    /** Media saved for offline reading, and how many files that is. */
    private val _offlineBytes = MutableStateFlow<Long?>(null)
    val offlineBytes: StateFlow<Long?> = _offlineBytes.asStateFlow()

    private val _offlineCount = MutableStateFlow(0)
    val offlineCount: StateFlow<Int> = _offlineCount.asStateFlow()

    init {
        measureStorage()
    }

    fun setTheme(mode: ThemeMode) = store.update { it.copy(themeMode = mode) }

    fun setPureBlack(enabled: Boolean) = store.update { it.copy(pureBlack = enabled) }

    fun setGlass(enabled: Boolean) = store.update { it.copy(glass = enabled) }

    fun setShowCounts(enabled: Boolean) = store.update { it.copy(showCounts = enabled) }

    // A switch setter like setShowCounts beside it
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#setShowCounts
    fun setKeepPlace(enabled: Boolean) = store.update { it.copy(keepPlace = enabled) }

    // Settings > Reading's "Sensitive communities" (point 88): Infinity's enableNsfw switch, whose change is written
    // to its preferences at once and posted to the screens (ChangeNSFWEvent); here the store's flow carries it.
    // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/settings/NsfwAndSpoilerFragment.java#onCreateView
    // not ported: onCreateView (the tile is SettingsScreen's), onApplyWindowInsets, applyCustomTheme, onAttach (a fragment's)
    fun setShowSensitive(enabled: Boolean) = store.update { it.copy(showSensitive = enabled) }

    fun setTextScale(scale: Float) = store.update { it.copy(textScale = scale) }

    fun setCompactPosts(enabled: Boolean) = store.update { it.copy(compactPosts = enabled) }

    fun setSquareAvatars(enabled: Boolean) = store.update { it.copy(squareAvatars = enabled) }

    // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/settings/SettingsViewModel.kt#setLeftHanded
    fun setLeftHanded(enabled: Boolean) = store.update { it.copy(leftHanded = enabled) }

    fun setMediaOnWifiOnly(enabled: Boolean) = store.update { it.copy(mediaOnWifiOnly = enabled) }

    fun setAutoplayVideos(enabled: Boolean) = store.update { it.copy(autoplayVideos = enabled) }

    fun setStartMuted(enabled: Boolean) = store.update { it.copy(startMuted = enabled) }


    fun setStartTab(tab: StartTab) = store.update { it.copy(startTab = tab) }

    // As Feeder's setSyncFrequency stores the choice (not ported: its schedulePeriodicRssSync, nothing runs in the background):
    // https://github.com/spacecowboy/Feeder/blob/master/app/src/main/java/com/nononsenseapps/feeder/archmodel/SettingsStore.kt#setSyncFrequency
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsViewModel.kt#setSyncFrequency
    fun setSyncFrequency(value: SyncFrequency) = store.update { it.copy(launchRefresh = value) }


    fun setBackgroundSync(enabled: Boolean) {
        store.update { it.copy(backgroundSync = enabled) }
        applySchedule()
    }

    /**
     * Turning notifications on starts the clock: only posts published after
     * this moment are ever announced. The permission is asked by the screen
     * before this is called.
     */
    /**
     * The watermark is cleared either way. Zero means "first pass", and the
     * first pass saves the newest posts already on screen rather than waiting
     * for the next one to be published.
     */
    fun setUpdates(mode: UpdateMode) = store.update { it.copy(updates = mode) }

    fun setAutoDownloadMedia(value: AutoDownload) = store.update {
        it.copy(autoDownloadMedia = value, autoDownloadedUntilMillis = 0)
    }

    fun setNotifyNewPosts(enabled: Boolean) = store.update {
        it.copy(
            notifyNewPosts = enabled,
            notifySinceMillis = if (enabled) System.currentTimeMillis() else it.notifySinceMillis
        )
    }

    fun setInterval(minutes: Int) {
        store.update { it.copy(syncIntervalMinutes = minutes) }
        applySchedule()
    }

    fun setWifiOnly(enabled: Boolean) {
        store.update { it.copy(syncOnWifiOnly = enabled) }
        applySchedule()
    }

    /** Deletes saved posts only. Followed accounts and settings stay. */
    fun clearSavedPosts() {
        viewModelScope.launch {
            cache.clear()
            measureStorage()
        }
    }

    fun measureStorage() {
        viewModelScope.launch {
            _storageBytes.value = cache.sizeBytes()
            _imageCacheBytes.value = withContext(Dispatchers.IO) {
                runCatching { SingletonImageLoader.get(context).diskCache?.size ?: 0L }
                    .getOrDefault(0L)
            }
            _offlineBytes.value = offline.sizeBytes()
            _offlineCount.value = offline.entries().size
        }
    }

    fun clearOfflineMedia() {
        viewModelScope.launch {
            offline.clear()
            _message.value = "Saved media cleared"
            measureStorage()
        }
    }

    /** Frees the pictures. They come back on their own the next time a post is read. */
    fun clearImageCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { SingletonImageLoader.get(context).diskCache?.clear() }
            }
            _message.value = "Cached images cleared"
            measureStorage()
        }
    }

    private fun applySchedule() {
        val current = store.current
        if (current.backgroundSync) {
            SyncWorker.schedule(context, current.syncIntervalMinutes, current.syncOnWifiOnly)
        } else {
            SyncWorker.cancel(context)
        }
    }
}
