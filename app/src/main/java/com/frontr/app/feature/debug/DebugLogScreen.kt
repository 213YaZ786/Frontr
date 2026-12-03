package com.frontr.app.feature.debug

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Alignment
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.component.rememberHaptics
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.FloatingTop
import com.frontr.app.ui.component.navigationBarBottom
import com.frontr.app.ui.component.EmptyZone
import com.frontr.app.ui.component.PageGutter
import android.os.Build
import com.frontr.app.BuildConfig

import com.frontr.app.ui.component.BoldButton
import com.frontr.app.navigation.LocalReadableInset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.frontr.app.core.debug.LogExporter
import com.frontr.app.core.debug.RequestLog
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Every request and its result, exportable as a text file.
 *
 * The point is that a bug report can carry evidence rather than a description.
 * Nothing here leaves the device unless you export it and send it yourself.
 *
 * Port: https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/debug/DebugLogScreen.kt#DebugLogScreen
 * LinkedOut's ScreenBanner row is Frontr's bare pinned title here, as its Search page (requests.md point 74);
 * not ported: BarAction (LinkedOut's own round action at the top: Clear is in the page's first row);
 * not ported: lastBody, "lastpage" and Save page (Frontr's RequestLog keeps no last body, its pages go into Save to Downloads).
 * [onBack] stays for FrontrApp's route: the system back leaves the page, nothing on screen calls it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebugLogScreen(@Suppress("UNUSED_PARAMETER") onBack: () -> Unit) {
    val log: RequestLog = koinInject()
    val exporter: LogExporter = koinInject()
    val entries by log.entries.collectAsState()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    val stamp = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    // A stable key per entry: an entry carries no id, so equal entries are told apart by
    // their order of arrival (counted from the oldest), newest shown first.
    val keyed = remember(entries) {
        val seen = HashMap<RequestLog.Entry, Int>()
        entries.map { entry ->
            val n = (seen[entry] ?: 0) + 1
            seen[entry] = n
            "${entry.atMillis}-${entry.kind}-$n-${entry.url.hashCode()}" to entry
        }.asReversed()
    }

    // "Activity log" bare and pinned in FloatingFrame's top, as Search's title; the entries scroll under it and fade
    // out (requests.md point 74). No bar, no back arrow: the system back leaves the page.
    // Ported from https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
    // not ported: Search's GlassSearchField, its focusRequester and MediaViewer (the log has no field and no media).
    val listState = rememberLazyListState()
    FloatingFrame(
        bottom = navigationBarBottom(),
        scroll = listState,
        softEdge = true,
        top = { FloatingTop("Activity log") },
        // The snackbar floats over the page's foot, as Scaffold placed it.
        overlay = {
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    ) { padding ->
        // Nothing recorded: the state alone under the title, one title and one instruction (requests.md point 42).
        if (entries.isEmpty()) {
            EmptyZone(
                title = "Nothing recorded yet",
                message = "Open a subreddit",
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = LocalReadableInset.current)
            )
            return@FloatingFrame
        }
        // The whole page is one list, the actions its first row. One side gutter, PageGutter, set once here: the
        // title, the row and the entries start on the same line (requests.md point 45).
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PageGutter + LocalReadableInset.current,
                end = PageGutter + LocalReadableInset.current,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "actions") {
                // The three actions wrap onto a second line rather than cut a word at 200 % text or on a narrow phone.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BoldButton(onClick = {
                        clipboard.setText(AnnotatedString(log.render()))
                        haptics.done()
                        scope.launch { snackbar.showSnackbar("Log copied") }
                    }) { Text("Copy all") }

                    BoldButton(onClick = {
                        scope.launch {
                            val name = "frontr-log-${System.currentTimeMillis()}.txt"
                            val heading = "Frontr ${BuildConfig.VERSION_NAME}, Android ${Build.VERSION.RELEASE}, " +
                                "language ${java.util.Locale.getDefault().toLanguageTag()}"
                            exporter.exportText(name, log.render(withPages = true, heading = heading))
                                .onSuccess { snackbar.showSnackbar("Saved to $it") }
                                .onFailure { snackbar.showSnackbar("Could not save the file") }
                        }
                    }) { Text("Save to Downloads") }

                    // Clear empties the log, so it reads in the error colour, last of the row.
                    BoldButton(onClick = log::clear) { Text("Clear", color = MaterialTheme.colorScheme.error) }
                }
            }

                items(keyed, key = { it.first }) { (_, entry) ->
                    ZoneSurface(
                        modifier = Modifier.fillMaxWidth().animateItem(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                "${stamp.format(Date(entry.atMillis))}  ${entry.kind}  ${entry.outcome}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                entry.url,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val meta = buildList {
                                entry.httpStatus?.let { add("http $it") }
                                entry.durationMillis?.let { add("${it}ms") }
                                entry.bodyBytes?.let { add("$it bytes") }
                            }
                            if (meta.isNotEmpty()) {
                                // Joined with a comma, as AOSP Dialer's CallLogEntryText.java joinSecondaryTextComponents.
                                // not ported: buildPrimaryText, buildSecondaryTextForBottomSheet, buildSecondaryTextForEntries,
                                // buildSecondaryTextListForEntries, numberTypeLabel (call log texts, a request log has no calls).
                                Text(
                                    meta.joinToString(", "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            entry.detail?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
        }
    }
}
