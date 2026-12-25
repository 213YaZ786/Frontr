package com.frontr.app.feature.settings

import android.Manifest
import com.frontr.app.R
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import com.frontr.app.ui.component.pageCanScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.frontr.app.BuildConfig
import com.frontr.app.core.system.BatteryExemption
import com.frontr.app.core.update.StoreLink
import com.frontr.app.core.update.UpdateMode
import com.frontr.app.core.update.Updates
import com.frontr.app.data.settings.AutoDownload
import com.frontr.app.data.settings.StartTab
import com.frontr.app.data.settings.ThemeMode
import com.frontr.app.feature.welcome.rememberSetupTiles
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.WidthClass
import com.frontr.app.sync.NewPostNotifier
import com.frontr.app.ui.component.BoldButton
import com.frontr.app.ui.component.ChoiceDialog
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.FloatingTop
import com.frontr.app.ui.component.GlassSlider
import com.frontr.app.ui.component.LocalDockPadding
import com.frontr.app.ui.component.QuietButton
import com.frontr.app.ui.component.SettingsActionTile
import com.frontr.app.ui.component.SettingsFoldedSections
import com.frontr.app.ui.component.SettingsHeaderSpacer
import com.frontr.app.ui.component.SettingsListDetail
import com.frontr.app.ui.component.SettingsSection
import com.frontr.app.ui.component.SettingsSectionTitle
import com.frontr.app.ui.component.SettingsSwitchTile
import com.frontr.app.ui.component.SettingsTile
import com.frontr.app.ui.component.SettingsTileGrid
import com.frontr.app.ui.component.SideDockClearance
import com.frontr.app.ui.component.SyncFrequency
import com.frontr.app.ui.component.ZoneAlertDialog
import com.frontr.app.ui.component.leftText
import com.frontr.app.ui.component.rememberHaptics
import com.frontr.app.ui.icon.FrontrIcons
import com.frontr.app.ui.theme.TEXT_SCALES
import com.frontr.app.ui.theme.textScaleLabel
import kotlin.math.roundToInt
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import androidx.compose.ui.res.pluralStringResource
import com.frontr.app.data.mute.MutedWordStore
import com.frontr.app.ui.component.MutedWordsDialog

private enum class OpenDialog { NONE, THEME, TEXT_SIZE, KEEP, FREQUENCY, CLEAR, START_TAB, AUTO_DOWNLOAD, UPDATES, LAUNCH_REFRESH, MUTED_WORDS }

/**
 * The groups of settings: one page after another on a phone, a list and the chosen one's page on a wide window.
 * Ported from MTGA's SECTIONS (LinkedOut's commit 6f8bbce took them from there), with Frontr's own groups: "Your list"
 * is Backup here, and Privacy (LinkedOut's browsing data) has no counterpart.
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsScreen.kt#SECTIONS
 */
private val APPEARANCE = SettingsSection("appearance", "Appearance", SettingsIcons.Palette)
private val MEDIA = SettingsSection("media", "Media", SettingsIcons.Image)
private val READING = SettingsSection("reading", "Reading", FrontrIcons.Comment)
private val BACKGROUND = SettingsSection("background", "Background updates", FrontrIcons.Refresh)
private val STORAGE = SettingsSection("storage", "Storage", FrontrIcons.Folder)
private val BACKUP = SettingsSection("list", "Backup", FrontrIcons.Person)
private val SUPPORT = SettingsSection("support", "Support", SettingsIcons.Warning)
private val ABOUT = SettingsSection("about", "About", FrontrIcons.Info)
private val SECTIONS = listOf(APPEARANCE, MEDIA, READING, BACKGROUND, STORAGE, BACKUP, SUPPORT, ABOUT)

// Reading's switch, a function of its own: SettingsScreen is already at the limit of what Robolectric's
// instrumentation can rewrite. Its tile is built as the switches in SettingsScreen's own map.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#SettingsScreen
private fun keepPlaceTile(checked: Boolean, onChange: (Boolean) -> Unit) = SettingsSwitchTile(
    id = "keepPlace", name = "Keep my place", title = "Keep my place", icon = FrontrIcons.Bookmark,
    summary = "Home opens where you left it",
    checked = checked, onChange = onChange
)

// Reading's "Sensitive communities" (point 88), Infinity's NSFW switch: off by default, its change saved at once
// (SettingsViewModel.setShowSensitive), its section a page of the settings
// https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/settings/NsfwAndSpoilerFragment.java#onCreateView
// built as Reading's other switch, a function of its own for the same reason
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#keepPlaceTile
// not ported: keepPlaceTile (Reading's other switch, kept as it is)
// not ported: onCreateView's blurNsfw, doNotBlurNsfwInNsfwSubreddits and blurSpoiler switches (a marked post and a
// spoiler are always covered: one switch), disableNsfwForever (no lock), the warning dialog over the page (no pane of
// text), the per-account keys (no accounts), EventBus (the settings flow), setVisibility of the switches under it
// not ported: onApplyWindowInsets, applyCustomTheme, onAttach (a fragment's insets, colours and activity)
private fun sensitiveTile(checked: Boolean, onChange: (Boolean) -> Unit) = SettingsSwitchTile(
    id = "sensitive", name = "Sensitive communities", title = "Sensitive communities", icon = FrontrIcons.Shield,
    summary = if (checked) "Shown behind a pane" else "Hidden",
    checked = checked, onChange = onChange
)

// Appearance's switches, moved out of SettingsScreen unchanged for the same reason.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#SettingsScreen
// not ported: askForDownloadNotifications, onNotifyChange, SettingsScreen (stay in SettingsScreen below, not Appearance's switches)
private fun appearanceTiles(settings: com.frontr.app.data.settings.Settings, viewModel: SettingsViewModel) = listOf(
    SettingsSwitchTile(
        id = "black", name = "Pure black", title = "Pure black", icon = SettingsIcons.Night,
        summary = "Deeper blacks at night",
        checked = settings.pureBlack, enabled = settings.themeMode != ThemeMode.LIGHT,
        onChange = viewModel::setPureBlack
    ),
    SettingsSwitchTile(
        id = "glass", name = "Glass effects", title = "Glass effects", icon = SettingsIcons.AutoAwesome,
        summary = "Liquid glass over your wallpaper's colours",
        checked = settings.glass, onChange = viewModel::setGlass
    ),
    SettingsSwitchTile(
        id = "counts", name = "Counts", title = "Show counts", icon = FrontrIcons.Heart,
        summary = "Comments and votes under each post",
        checked = settings.showCounts, onChange = viewModel::setShowCounts
    ),
    SettingsSwitchTile(
        id = "compact", name = "Compact posts", title = "Compact posts", icon = SettingsIcons.GridView,
        summary = "More posts on screen",
        checked = settings.compactPosts, onChange = viewModel::setCompactPosts
    ),
    SettingsSwitchTile(
        id = "square", name = "Square avatars", title = "Square avatars", icon = FrontrIcons.Person,
        summary = "Rounded squares instead of circles",
        checked = settings.squareAvatars, onChange = viewModel::setSquareAvatars
    ),
    SettingsSwitchTile(
        id = "lefthanded", name = "Left-handed", title = "Left-handed", icon = SettingsIcons.SwipeLeft,
        summary = "",
        checked = settings.leftHanded, onChange = viewModel::setLeftHanded
    )
)
// not ported: PRIVACY (LinkedOut's browsing data section: Frontr has no cookie clearing to offer)
// not ported: SOURCES (MTGA's sources section: Frontr reads reddit.com alone, there is nothing to choose)

/**
 * A section's tiles: the switches first, then what opens something, as MTGA's page lambda joins them
 * (https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsScreen.kt#SettingsScreen).
 * About alone starts with what opens something, so that Guide stays its first tile as Dialer's About
 * (https://github.com/213YaZ786/Dialer/blob/main/app/src/main/java/com/yaz/dialer/feature/settings/SettingsScreen.kt#SettingsScreen)
 * ahead of the update source switch. LinkedOut's commit 6f8bbce names this join sectionTiles.
 */
private fun sectionTiles(
    which: SettingsSection,
    tiles: Map<SettingsSection, List<SettingsSwitchTile>>,
    actions: Map<SettingsSection, List<SettingsActionTile>>
): List<SettingsTile> =
    if (which == ABOUT) actions[which].orEmpty() + tiles[which].orEmpty()
    else tiles[which].orEmpty() + actions[which].orEmpty()

private fun updatesLabel(mode: UpdateMode): String = when (mode) {
    UpdateMode.OFF -> "Off"
    UpdateMode.NOTIFY -> "Notify me"
    UpdateMode.INSTALL -> "Install"
}

private fun autoDownloadLabel(value: AutoDownload): String = when (value) {
    AutoDownload.OFF -> "Never"
    AutoDownload.UNMETERED -> "On Wi-Fi only"
    AutoDownload.ANY -> "On Wi-Fi or mobile data"
}

private val KEEP_DAYS = listOf(7, 30, 90, 365, 0)

private fun keepLabel(days: Int): String = when (days) {
    0 -> "Forever"
    7 -> "One week"
    30 -> "One month"
    90 -> "Three months"
    365 -> "One year"
    else -> "$days days"
}

/**
 * Settings as tiles, ported from MTGA's SettingsScreen (itself from SMS's, which follows Android's Quick Settings
 * tile): https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsScreen.kt#SettingsScreen
 * and from LinkedOut's, which took it from there in its commit 6f8bbce
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/settings/SettingsScreen.kt#SettingsScreen
 * Sections, switches, actions and the page are laid out as there; Frontr's Settings is a tab of the dock too,
 * so the header has no back button. The guide tile reads "N left" as Language's does:
 * https://github.com/213YaZ786/Language/blob/main/app/src/main/java/com/yaz/language/feature/settings/SettingsScreen.kt#SettingsScreen
 * The "Update by itself" tile is the logic of Launcher's UpdateSourceRow
 * (https://github.com/213YaZ786/Launcher/blob/main/app/src/main/java/com/yaz/launcher/ui/component/UpdateSourceRow.kt#UpdateSourceRow).
 * The kit's UpdateSourceRow is a ListItem row, which does not fit a grid of tiles, so its logic is ported into the tile here.
 * Every setting the former list of rows offered is a tile: appearance, media (Wi-Fi only, saving, playback), start tab,
 * Reddit links, background checks, notifications, keeping posts, saved posts, saved media, cached images, the
 * backup file, the activity log, updates and the about lines.
 * The top row folds away going down and returns going up (the user, 2026-11-21), Material 3's enterAlwaysScrollBehavior
 * (https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/AppBar.kt),
 * called as MTGA's SettingsScreen does: its nestedScrollConnection on a Box around the frame, its state.heightOffset
 * read in the row's offset lambda, so no frame recomposes. The content's padding stays the header's resting height.
 * not ported: xLinksOn, xLinksEnabled and the X dialogs of MTGA's SettingsScreen (X only; Frontr has Reddit links).
 */
// not ported: UpdateSourceRow (the kit's ListItem row, its logic lives in the "self" tile below)
// not ported: onOpenConnection and the "connection" tile (Frontr has no connection check screen to reach)
// not ported: OpenDialog.COOKIES and the "cookies" tile (LinkedOut's browsing data, Frontr keeps no cookies to clear)
// not ported: the "reads" tile (LinkedOut's one-host line, Frontr's About already says what it reads)
// not ported: Section, SettingRow, SwitchRow (Frontr's former rows, the tiles replace them)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenDebugLog: () -> Unit,
    onOpenWelcome: () -> Unit,
    onOpenSavedMedia: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val storageBytes by viewModel.storageBytes.collectAsState()
    val imageCacheBytes by viewModel.imageCacheBytes.collectAsState()
    val offlineBytes by viewModel.offlineBytes.collectAsState()
    val offlineCount by viewModel.offlineCount.collectAsState()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val haptics = rememberHaptics()
    // The guide's tile says how many steps are left, read from the system as the guide reads them.
    val setup = rememberSetupTiles()
    val mutedStore: MutedWordStore = koinInject()
    val mutedWords by mutedStore.items.collectAsState()
    val mutedCount = if (mutedWords.isEmpty()) "None" else pluralStringResource(R.plurals.muted_words, mutedWords.size, mutedWords.size)

    // Changed in system settings, so read again each time the screen returns.
    var redditLinksOn by remember { mutableStateOf(redditLinksEnabled(context)) }
    LifecycleResumeEffect(Unit) {
        redditLinksOn = redditLinksEnabled(context)
        onPauseOrDispose { }
    }
    // Store can be installed while the app is away, so both are read again when the app comes back.
    var present by remember { mutableStateOf(StoreLink.present(context)) }
    var own by remember { mutableStateOf(StoreLink.selfUpdates(context)) }
    DisposableEffect(Unit) {
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                present = StoreLink.present(context)
                own = StoreLink.selfUpdates(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var dialog by rememberSaveable { mutableStateOf(OpenDialog.NONE) }
    var sectionId by rememberSaveable { mutableStateOf(APPEARANCE.id) }
    val section = SECTIONS.first { it.id == sectionId }
    // On a phone every section starts folded; the one open stays open across a turn of the screen.
    var openId by rememberSaveable { mutableStateOf("") }
    val openSection = SECTIONS.firstOrNull { it.id == openId }
    // The page's scroll, held here so a drag on the header drives it (FloatingFrame's `scroll`): the folded
    // list on a phone, the chosen section's page on a wide window (it starts at the top again for each section).
    val compactScroll = rememberScrollState()
    val detailScroll = rememberSaveable(sectionId, saver = ScrollState.Saver) { ScrollState(0) }
    // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#SettingsScreen
    // not ported: topBarScroll (exitUntilCollapsedScrollBehavior, point 50: the title stays)

    LaunchedEffect(Unit) { viewModel.measureStorage() }

    // The system file picker, so no storage permission is ever needed.
    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportAccounts) }
    val importer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::importAccounts) }

    // Notifications can be blocked in Android at any time, so this is read
    // again whenever the screen comes back, like the Reddit links state.
    val notifier = remember { NewPostNotifier(context) }
    var notificationsAllowed by remember { mutableStateOf(notifier.canNotify()) }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = notifier.canNotify()
        onPauseOrDispose { }
    }
    /*
     * The progress line of automatic saving is a notification like any
     * other, so Android 13 and later want the same permission. Asked at the
     * moment automatic saving is turned on, and a refusal changes nothing to
     * the saving itself, only to seeing how far it is.
     */
    val downloadNotificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notificationsAllowed = notifier.canNotify() }
    val askForDownloadNotifications: () -> Unit = {
        if (!notifier.canNotify() &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            downloadNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Asked at the moment the reader turns notifications on, never before.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = notifier.canNotify()
        if (granted && notificationsAllowed) {
            viewModel.setNotifyNewPosts(true)
        } else {
            // Refused now or earlier. Android will not ask twice, so its own
            // screen is the only way left, and the reader decides there.
            Toast.makeText(context, "Notifications are off for Frontr in Android", Toast.LENGTH_SHORT).show()
            openNotificationSettings(context)
        }
    }
    val onNotifyChange: (Boolean) -> Unit = { enabled ->
        when {
            !enabled -> viewModel.setNotifyNewPosts(false)
            notifier.canNotify() -> viewModel.setNotifyNewPosts(true)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED ->
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> {
                // Permission granted or not needed, but switched off in Android.
                Toast.makeText(context, "Notifications are off for Frontr in Android", Toast.LENGTH_SHORT).show()
                openNotificationSettings(context)
            }
        }
    }

    val message by viewModel.message.collectAsState()
    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.messageShown()
        }
    }

    val measuring = "Measuring"
    val storageSize = storageBytes?.let { Formatter.formatShortFileSize(context, it) }
    val imageCacheSize = imageCacheBytes?.let { Formatter.formatShortFileSize(context, it) }
    val mediaSize = offlineBytes?.let { bytes ->
        if (offlineCount == 0) "Nothing saved yet" else "${context.resources.getQuantityString(R.plurals.files, offlineCount, offlineCount.toString())}, ${Formatter.formatShortFileSize(context, bytes)}"
    }

    val tiles: Map<SettingsSection, List<SettingsSwitchTile>> = mapOf(
        APPEARANCE to appearanceTiles(settings, viewModel),
        MEDIA to listOf(
            SettingsSwitchTile(
                id = "mediaWifi", name = "Media on Wi-Fi", title = "Media on Wi-Fi only", icon = SettingsIcons.Wifi,
                summary = "On mobile data, media waits for a tap",
                checked = settings.mediaOnWifiOnly, onChange = viewModel::setMediaOnWifiOnly
            ),
            SettingsSwitchTile(
                id = "autoplay", name = "Autoplay", title = "Play videos automatically", icon = FrontrIcons.Play,
                summary = "Silently, as you scroll",
                checked = settings.autoplayVideos, onChange = viewModel::setAutoplayVideos
            ),
            SettingsSwitchTile(
                id = "muted", name = "Start muted", title = "Start videos muted", icon = FrontrIcons.VolumeOff,
                summary = "Sound off until you tap the speaker",
                checked = settings.startMuted, onChange = viewModel::setStartMuted
            )
        ),
        READING to listOf(
            keepPlaceTile(settings.keepPlace, viewModel::setKeepPlace),
            sensitiveTile(settings.showSensitive, viewModel::setShowSensitive)
        ),
        BACKGROUND to listOf(
            SettingsSwitchTile(
                id = "sync", name = "New posts", title = "Check for new posts", icon = FrontrIcons.Refresh,
                summary = "Even when the app is closed",
                checked = settings.backgroundSync,
                onChange = { enabled ->
                    viewModel.setBackgroundSync(enabled)
                    // Asked here and nowhere else: the reader just asked for
                    // work that runs with the app closed. See BatteryExemption.
                    if (enabled) BatteryExemption.request(context)
                }
            ),
            SettingsSwitchTile(
                id = "syncWifi", name = "Wi-Fi only", title = "Wi-Fi only", icon = SettingsIcons.Wifi,
                // Not drawn with Check for new posts off (the kit's isVisible), as Notify and Frequency.
                summary = if (!settings.backgroundSync) "Needs Check for new posts" else "No mobile data for background checks",
                checked = settings.syncOnWifiOnly, enabled = settings.backgroundSync,
                onChange = viewModel::setWifiOnly
            ),
            SettingsSwitchTile(
                id = "notify", name = "Notify", title = "Notify about new posts", icon = FrontrIcons.Bell,
                summary = when {
                    !settings.backgroundSync -> "Needs Check for new posts"
                    settings.notifyNewPosts && !notificationsAllowed -> "Blocked by Android"
                    else -> "Grouped, one sound per check"
                },
                // Shown off while Android blocks it, so a tap then means
                // "make it work" and leads to the permission or Android's page.
                checked = settings.notifyNewPosts && notificationsAllowed, enabled = settings.backgroundSync,
                onChange = onNotifyChange
            )
        ),
        ABOUT to listOf(
            // Without Store the app always updates itself: the switch says so and is locked.
            SettingsSwitchTile(
                id = "self", name = "Update by itself", title = "Update by itself", icon = SettingsIcons.Update,
                summary = when {
                    !present -> "Store is not installed"
                    !own -> "Store updates this app"
                    else -> "Off lets Store update Frontr"
                },
                checked = !present || own, enabled = present,
                onChange = { on ->
                    haptics.toggle(on)
                    StoreLink.setSelfUpdates(context, on)
                    own = on
                }
            )
        )
    )

    // What opens a choice, a page or a link: tiles of the same grid, the value as the second line.
    val actions: Map<SettingsSection, List<SettingsActionTile>> = mapOf(
        APPEARANCE to listOf(
            SettingsActionTile(
                id = "theme", name = "Theme", title = "Theme", icon = SettingsIcons.Brightness,
                value = themeLabel(settings.themeMode), summary = themeLabel(settings.themeMode),
                onClick = { dialog = OpenDialog.THEME }
            ),
            SettingsActionTile(
                id = "textSize", name = "Text size", title = "Text size", icon = SettingsIcons.FormatSize,
                value = textScaleLabel(settings.textScale),
                summary = textScaleLabel(settings.textScale),
                onClick = { dialog = OpenDialog.TEXT_SIZE }
            )
        ),
        MEDIA to listOf(
            SettingsActionTile(
                id = "autoSave", name = "Save media", title = "Save media automatically", icon = FrontrIcons.Download,
                value = autoDownloadLabel(settings.autoDownloadMedia), summary = autoDownloadLabel(settings.autoDownloadMedia),
                onClick = { dialog = OpenDialog.AUTO_DOWNLOAD }
            )
        ),
        READING to listOf(
            SettingsActionTile(
                id = "startTab", name = "Start on", title = "Start on", icon = FrontrIcons.Home,
                value = startTabLabel(settings.startTab), summary = startTabLabel(settings.startTab),
                onClick = { dialog = OpenDialog.START_TAB }
            ),
            // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsScreen.kt#SettingsScreen
            SettingsActionTile(
                id = "refreshLaunch", name = "Refresh at launch", title = "Refresh at launch", icon = SettingsIcons.Timer,
                value = settings.launchRefresh.tile, summary = settings.launchRefresh.line,
                onClick = { dialog = OpenDialog.LAUNCH_REFRESH }
            ),
            SettingsActionTile(
                id = "redditLinks", name = "Reddit links", title = "Open Reddit links in Frontr", icon = SettingsIcons.Link,
                value = if (redditLinksOn) "On" else "Off",
                summary = if (redditLinksOn) "reddit.com links open here" else "Turn on Open supported links",
                onClick = { openLinkSettings(context) }
            ),
            // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#SettingsScreen
            // not ported: SettingsScreen (the screen is this file; only Reading's tile and its dialog are added)
            SettingsActionTile(
                id = "mutedWords", name = "Muted words", title = "Muted words", icon = FrontrIcons.VisibilityOff,
                value = mutedCount, summary = mutedCount,
                onClick = { dialog = OpenDialog.MUTED_WORDS }
            )
        ),
        // Shown only while Check for new posts is on, as the kit hides the switch tiles that depend on it (androidx
        // Preference's setVisible, iOS's Settings):
        // https://github.com/androidx/androidx/blob/androidx-main/preference/preference/src/main/java/androidx/preference/Preference.java#setVisible
        BACKGROUND to listOfNotNull(
            SettingsActionTile(
                id = "frequency", name = "Frequency", title = "Frequency", icon = SettingsIcons.Timer,
                value = intervalLabel(settings.syncIntervalMinutes),
                summary = "Checks run " + intervalLabel(settings.syncIntervalMinutes).replaceFirstChar { it.lowercase() },
                onClick = { dialog = OpenDialog.FREQUENCY }
            ).takeIf { settings.backgroundSync }
        ),
        STORAGE to listOf(
            SettingsActionTile(
                id = "keep", name = "Keep posts", title = "Keep posts", icon = SettingsIcons.Timer,
                value = keepLabel(settings.keepPostsDays),
                summary = keepLabel(settings.keepPostsDays),
                onClick = { dialog = OpenDialog.KEEP }
            ),
            SettingsActionTile(
                id = "savedPosts", name = "Saved posts", title = "Saved posts", icon = FrontrIcons.Delete,
                value = storageSize ?: measuring, summary = storageSize ?: measuring,
                onClick = { dialog = OpenDialog.CLEAR }
            ),
            SettingsActionTile(
                id = "savedMedia", name = "Saved media", title = "Saved media", icon = FrontrIcons.Download,
                value = mediaSize ?: measuring, summary = mediaSize ?: measuring,
                onClick = onOpenSavedMedia
            ),
            SettingsActionTile(
                id = "cachedImages", name = "Cached images", title = "Cached images", icon = FrontrIcons.Delete,
                value = imageCacheSize ?: measuring, summary = imageCacheSize ?: measuring,
                onClick = viewModel::clearImageCache
            )
        ),
        BACKUP to listOf(
            SettingsActionTile(
                id = "export", name = "Back up", title = "Back up", icon = SettingsIcons.Upload,
                value = "To a file", summary = "Subreddits, likes, muted words and settings",
                onClick = { exporter.launch("frontr-backup.json") }
            ),
            SettingsActionTile(
                id = "import", name = "Restore", title = "Restore", icon = FrontrIcons.Download,
                value = "From a file",
                summary = "A Frontr file, names or reddit.com links",
                onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
            )
        ),
        SUPPORT to listOf(
            SettingsActionTile(
                id = "log", name = "Activity log", title = "Activity log", icon = SettingsIcons.Code,
                value = "Open", summary = "What Frontr did lately",
                onClick = onOpenDebugLog
            )
        ),
        ABOUT to listOf(
            // Dialer's About "Guide" tile (YAZ/Dialer feature/settings/SettingsScreen.kt, id "guide"):
            // the same first tile in every app. The guide opens over Settings and shows the current choices,
            // so welcomeSeen is kept instead of reset as Dialer does.
            SettingsActionTile(
                id = "guide", name = "Guide", title = "Guide", icon = FrontrIcons.Play,
                value = setup.leftText(), summary = "See the welcome pages again",
                onClick = onOpenWelcome
            ),
            SettingsActionTile(
                id = "updates", name = "Updates", title = "Updates", icon = SettingsIcons.Update,
                value = updatesLabel(settings.updates), summary = updatesLabel(settings.updates),
                onClick = { dialog = OpenDialog.UPDATES }
            ),
            SettingsActionTile(
                id = "version", name = "Frontr", title = "Frontr ${BuildConfig.VERSION_NAME}", icon = FrontrIcons.Info,
                value = BuildConfig.VERSION_NAME, summary = "No account, no tracking, no ads"
            ),
            SettingsActionTile(
                id = "source", name = "Source code", title = "Source code", icon = SettingsIcons.Code,
                value = "github.com/213YaZ786/Frontr", summary = "github.com/213YaZ786/Frontr",
                onClick = { uriHandler.openUri("https://github.com/213YaZ786/Frontr") }
            ),
            SettingsActionTile(
                id = "thanks", name = "Thanks", title = "Thanks", icon = FrontrIcons.Heart,
                value = "Reddit", summary = "To the communities that make Reddit worth reading"
            )
        )
    )

    // One section's page: its name, then its tiles: the switches first, then what opens something.
    val page: @Composable ColumnScope.(SettingsSection) -> Unit = { which ->
        SettingsSectionTitle(which.title)
        val list: List<SettingsTile> = sectionTiles(which, tiles, actions)
        if (list.isNotEmpty()) SettingsTileGrid(list)
    }

    // The window decides: a list and a page side by side from Medium up, as a phone held upright
    // keeps one page. The panes take the whole width, so the readable inset is dropped; the side dock
    // still needs its room when the readable column no longer clears it (see FrontrApp's clearsPill).
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = WidthClass.of(maxWidth) != WidthClass.COMPACT
        val inset = LocalReadableInset.current
        val dockRoom = if (wide && inset >= SideDockClearance) SideDockClearance else 0.dp
        val dockPadding = LocalDockPadding.current
        CompositionLocalProvider(LocalReadableInset provides if (wide) 0.dp else inset) {
            Box(Modifier.fillMaxSize().padding(start = dockRoom)) {
                // Point 50: the title never moves (no scroll behaviour), the sections fade under it (softEdge).
                // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/FloatingPane.kt#FloatingFrame
                FloatingFrame(
                    bottom = 0.dp,
                    scroll = if (wide) detailScroll else compactScroll,
                    softEdge = true,
                    // "Settings" small and centred on the top line, no large title: the sections start 16 dp under it.
                    top = { FloatingTop("Settings") }
                ) { padding ->
                    if (wide) {
                        SettingsListDetail(
                            // SettingsListDetail adds its own 24 dp: 8 dp less in the header gives the 16.
                            padding = PaddingValues(top = (padding.calculateTopPadding() - 8.dp).coerceAtLeast(0.dp)),
                            sections = SECTIONS,
                            section = section,
                            onSection = { sectionId = it.id },
                            detailScroll = detailScroll,
                            detail = { page(section) }
                        )
                    } else {
                        // Scrolls at full width, rows pushed in by the readable inset, so the
                        // margins of a tablet scroll like the rest. See ReadableScroll.
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(compactScroll)
                                .padding(horizontal = LocalReadableInset.current)
                        ) {
                            SettingsHeaderSpacer(padding)
                            Spacer(Modifier.height(16.dp))
                            SettingsFoldedSections(SECTIONS, open = openSection, onOpen = { openId = it?.id.orEmpty() }) { which ->
                                val list: List<SettingsTile> = sectionTiles(which, tiles, actions)
                                if (list.isNotEmpty()) SettingsTileGrid(list)
                            }
                            Spacer(Modifier.height(24.dp))
                            // The floating dock covers the bottom: the last section stays above it.
                            Spacer(Modifier.height(dockPadding))
                        }
                    }
                }
            }
        }
    }

    when (dialog) {
        OpenDialog.MUTED_WORDS -> MutedWordsDialog(
            store = mutedStore,
            timerIcon = SettingsIcons.Timer,
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.LAUNCH_REFRESH -> RefreshDialog(
            selected = settings.launchRefresh,
            onPick = viewModel::setSyncFrequency,
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.START_TAB -> ChoiceDialog(
            title = "Start on",
            options = StartTab.entries.map { it to startTabLabel(it) },
            selected = settings.startTab,
            onPick = viewModel::setStartTab,
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.THEME -> ChoiceDialog(
            title = "Theme",
            options = ThemeMode.entries.map { it to themeLabel(it) },
            selected = settings.themeMode,
            onPick = viewModel::setTheme,
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.TEXT_SIZE -> ChoiceDialog(
            title = "Text size",
            options = TEXT_SCALES.map { it to textScaleLabel(it) },
            selected = settings.textScale,
            onPick = viewModel::setTextScale,
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.UPDATES -> ChoiceDialog(
            title = "Updates",
            options = UpdateMode.entries.map { it to updatesLabel(it) },
            selected = settings.updates,
            onPick = { mode ->
                viewModel.setUpdates(mode)
                // Installing needs Android's leave, asked when chosen.
                if (mode == UpdateMode.INSTALL && !Updates.canInstall(context)) Updates.allowInstalls(context)
            },
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.AUTO_DOWNLOAD -> ChoiceDialog(
            title = "Save media automatically",
            options = AutoDownload.entries.map { it to autoDownloadLabel(it) },
            selected = settings.autoDownloadMedia,
            onPick = { choice ->
                viewModel.setAutoDownloadMedia(choice)
                if (choice != AutoDownload.OFF) askForDownloadNotifications()
            },
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.KEEP -> ChoiceDialog(
            title = "Keep posts",
            options = KEEP_DAYS.map { it to keepLabel(it) },
            selected = settings.keepPostsDays,
            onPick = viewModel::setKeepPostsDays,
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.FREQUENCY -> ChoiceDialog(
            title = "Check for new posts",
            options = INTERVALS.map { it to intervalLabel(it) },
            selected = settings.syncIntervalMinutes,
            onPick = viewModel::setInterval,
            onDismiss = { dialog = OpenDialog.NONE }
        )
        OpenDialog.CLEAR -> ZoneAlertDialog(
            onDismissRequest = { dialog = OpenDialog.NONE },
            // Drops touches while another app's window covers the dialog, as ZoneDialog's WebViewBlockActivity port.
            refuseObscuredTaps = true,
            title = { Text("Clear saved posts?") },
            confirmButton = {
                BoldButton(filled = true, onClick = {
                    viewModel.clearSavedPosts()
                    dialog = OpenDialog.NONE
                }) { Text("Clear") }
            },
            dismissButton = {
                QuietButton(onClick = { dialog = OpenDialog.NONE }) { Text("Cancel") }
            }
        )
        OpenDialog.NONE -> Unit
    }
    RestoreDialog(viewModel)
}

/**
 * A file's settings are used on a yes alone, everything else of it is already in. "Clear saved posts?"'s dialog, in a
 * function of its own for the reason keepPlaceTile gives.
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#L718-L732
 */
@Composable
private fun RestoreDialog(viewModel: SettingsViewModel) {
    val settingsToImport by viewModel.settingsToImport.collectAsState()
    if (settingsToImport == null) return
    ZoneAlertDialog(
        onDismissRequest = viewModel::keepSettings,
        // Drops touches while another app's window covers the dialog, as ZoneDialog's WebViewBlockActivity port.
        refuseObscuredTaps = true,
        title = { Text("Use this file's settings?") },
        confirmButton = {
            BoldButton(filled = true, onClick = viewModel::importSettings) { Text("Use them") }
        },
        dismissButton = {
            QuietButton(onClick = viewModel::keepSettings) { Text("Keep mine") }
        }
    )
}

/**
 * The choice dialog of Refresh at launch, as ChoiceDialog draws its frame (ZoneAlertDialog, title, a centred line, one
 * button): the line says the stop, the glass slider moves over the nine stops and the value is saved as it moves.
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsScreen.kt#RefreshDialog
 * not ported: ChoiceDialog's option capsules, Tick, danger and icon (a slider takes their place), its Cancel button
 * (nothing is pending, Done closes)
 */
@Composable
internal fun RefreshDialog(selected: SyncFrequency, onPick: (SyncFrequency) -> Unit, onDismiss: () -> Unit) {
    val options = SyncFrequency.entries
    ZoneAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Refresh at launch") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    selected.line,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassSlider(
                    value = selected.ordinal.toFloat(),
                    onValueChange = { onPick(options[it.toInt().coerceIn(0, options.lastIndex)]) },
                    valueRange = 0f..options.lastIndex.toFloat(),
                    steps = options.size - 2,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                )
            }
        },
        confirmButton = { QuietButton(onClick = onDismiss) { Text("Done") } }
    )
}

private fun startTabLabel(tab: StartTab): String = when (tab) {
    StartTab.HOME -> "Home"
    StartTab.ACCOUNTS -> "Subreddits"
    StartTab.LAST -> "Last tab used"
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Same as the system"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

private val INTERVALS = listOf(15, 30, 60, 180, 360)

private fun intervalLabel(minutes: Int): String = when {
    minutes < 60 -> "Every $minutes minutes"
    minutes == 60 -> "Every hour"
    else -> "Every ${minutes / 60} hours"
}

/**
 * True when the reader has allowed Frontr to open Reddit links. The keys of hostToStateMap are the hosts the
 * manifest declares, so this asks for the exact strings written there. Only the reader can switch them on, since
 * only Reddit could verify the domains, so this reads the reader's choice rather than a verification.
 * Ported from MTGA's xLinksEnabled
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsScreen.kt#xLinksEnabled
 * and LinkedOut's linkedInLinksEnabled, which tries every declared host
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/settings/SettingsScreen.kt#linkedInLinksEnabled
 */
private fun redditLinksEnabled(context: Context): Boolean {
    val manager = context.getSystemService(DomainVerificationManager::class.java) ?: return false
    val state = runCatching { manager.getDomainVerificationUserState(context.packageName) }
        .getOrNull() ?: return false
    if (!state.isLinkHandlingAllowed) return false
    return listOf("reddit.com", "*.reddit.com", "redd.it").any { host ->
        val hostState = state.hostToStateMap[host]
        hostState == DomainVerificationUserState.DOMAIN_STATE_SELECTED ||
            hostState == DomainVerificationUserState.DOMAIN_STATE_VERIFIED
    }
}

/** Frontr's own notification page in Android settings. */
internal fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/** The system screen where supported links are switched on for this app. */
private fun openLinkSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
        Uri.parse("package:${context.packageName}")
    )
    runCatching { context.startActivity(intent) }
}
