package com.frontr.app.screenshot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostStats
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.ui.component.Avatar
import com.frontr.app.ui.component.FloatingFrame
import com.frontr.app.ui.component.FloatingTop
import com.frontr.app.ui.component.GlassSearchField
import com.frontr.app.ui.component.PageGutter
import com.frontr.app.ui.component.StatsRow
import com.frontr.app.ui.component.ZoneSurface
import com.frontr.app.ui.component.relativeTime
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
 * DRAFT (requests.md), nothing of app/src/main changes: the Search page. "Search" bare at the top, drawn as Settings'
 * title (FloatingTop, pinned, no capsule, no back arrow), the glass field under it, pinned with it; the results scroll
 * under the pair and fade out (FloatingFrame's soft edge).
 * Pictures: search_page_draft_empty (the placeholder "Search 1,204 saved posts"), search_page_draft_typed ("android" in
 * the field, three cards directly under it with no count line; each match of the typed words, any case, is set on the
 * theme's primaryContainer with onPrimaryContainer text), search_page_draft_nomatch ("No saved post matches" centred under
 * the field); each with its _edge_ pictures.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/SearchTopDraftScreenshotTest.kt#SearchTopDraftScreenshotTest
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-text/samples/src/main/java/androidx/compose/ui/text/samples/AnnotatedStringBuilderSamples.kt#AnnotatedStringBuilderWithStyleSample
 * https://raw.githubusercontent.com/android/nowinandroid/main/feature/search/impl/src/main/kotlin/com/google/samples/apps/nowinandroid/feature/search/impl/SearchScreen.kt#SearchScreen
 * PostCard has no way to mark words in its title and text, so the cards are a copy of its layout (ZoneSurface, Avatar,
 * name, "u/author, time", title, text, StatsRow: the app's own pieces) with the marked text.
 * not ported: the view model, focus request and keyboard action (no keyboard on the JVM), the media viewer, the settings'
 * counts switch, NiA's recent searches and its clear-recent action
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SearchPageDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The bar's height is measured after the first frame: frames are given before the picture.
    private fun settle() {
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // Saved posts that carry the word, Reddit's way: the title, a blank line, the body.
    private val results = listOf(
        Post(
            id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", relatedHandle = "pixelfan",
            text = "Android 17 beta 2 is out\n\nThe second beta brings the new lock screen clock. Android users reported " +
                "battery drain on the first one and it is fixed.",
            publishedAtMillis = FIXED_NOW - 2 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/Android/comments/1abcde/android_17_beta_2_is_out/",
            stats = PostStats(replies = 128, likes = 9_300)
        ),
        Post(
            id = "t3_1fghij", authorHandle = "grapheneos", authorName = "r/GrapheneOS", relatedHandle = "strcat",
            text = "Release notes for the latest build\n\nBuilt on the Android Open Source Project, with the same fixes.",
            publishedAtMillis = FIXED_NOW - 26 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/GrapheneOS/comments/1fghij/release_notes_for_the_latest_build/",
            stats = PostStats(replies = 41, likes = 2_100)
        ),
        Post(
            id = "t3_1pqrst", authorHandle = "linux", authorName = "r/linux", relatedHandle = "maintainer",
            text = "A good week for Android and the people building in the open\n\nThank you to every maintainer.",
            publishedAtMillis = FIXED_NOW - 3 * 24 * 60 * 60 * 1000,
            permalink = "https://www.reddit.com/r/linux/comments/1pqrst/a_good_week_for_android_and_the_people_building_in_the_open/",
            stats = PostStats(replies = 20, likes = 1_450)
        )
    )

    @Test
    fun empty() = capture("search_page_draft_empty", interact = ::settle) { Search(typed = "", matches = false) }

    @Test
    fun typed() = capture("search_page_draft_typed", interact = ::settle) { Search(typed = "android", matches = true) }

    @Test
    fun nomatch() = capture("search_page_draft_nomatch", interact = ::settle) { Search(typed = "zzzz", matches = false) }

    @Test
    fun emptyEdge() = captureEdge("search_page_draft_empty", interact = ::settle) { Search(typed = "", matches = false) }

    @Test
    fun typedEdge() = captureEdge("search_page_draft_typed", interact = ::settle) { Search(typed = "android", matches = true) }

    @Test
    fun nomatchEdge() = captureEdge("search_page_draft_nomatch", interact = ::settle) { Search(typed = "zzzz", matches = false) }

    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
    @Composable
    private fun Search(typed: String, matches: Boolean) {
        val listState = rememberLazyListState()
        FloatingFrame(
            bottom = 24.dp,
            scroll = listState,
            softEdge = true,
            top = {
                // Settings' title, then the field under it, both pinned.
                FloatingTop("Search")
                GlassSearchField(
                    value = typed,
                    onValueChange = {},
                    placeholder = "Search 1,204 saved posts",
                    onCard = false,
                    trailingIcon = {
                        if (typed.isNotEmpty()) {
                            // A tap target of 48 dp in the field's glass, without a Material icon button.
                            Icon(
                                FrontrIcons.Close,
                                contentDescription = "Clear",
                                modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { }.padding(12.dp)
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { }),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = PageGutter)
                )
            }
        ) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = LocalReadableInset.current,
                    end = LocalReadableInset.current,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding()
                )
            ) {
                if (matches) {
                    items(results.size, key = { results[it].id }) { MarkedCard(results[it], typed) }
                } else if (typed.isNotBlank()) {
                    item(key = "nomatch") {
                        Text(
                            "No saved post matches",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp)
                        )
                    }
                }
            }
        }
    }

    // PostCard's layout (ZoneSurface, header, title, text, stats) with the typed words marked in title and text.
    @Composable
    private fun MarkedCard(post: Post, typed: String) {
        val title = post.text.substringBefore("\n\n").trim()
        val body = post.text.substringAfter("\n\n", "").trim()
        val mark = SpanStyle(
            background = MaterialTheme.colorScheme.primaryContainer,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        ZoneSurface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
            shape = ShapeDefaults.ExtraLarge
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(post.avatarUrl, post.authorName, size = 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            post.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "u/${post.relatedHandle}, ${relativeTime(post.publishedAtMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    remember(title, typed, mark) { marked(title, typed, mark) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(remember(body, typed, mark) { marked(body, typed, mark) }, style = MaterialTheme.typography.bodyLarge)
                post.stats?.let { StatsRow(it) }
            }
        }
    }

    // Every match of every typed word, case-insensitive, with [mark] behind it: buildAnnotatedString and withStyle as
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-text/samples/src/main/java/androidx/compose/ui/text/samples/AnnotatedStringBuilderSamples.kt#AnnotatedStringBuilderWithStyleSample
    private fun marked(text: String, typed: String, mark: SpanStyle): AnnotatedString {
        val words = typed.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        // The ranges of the matches, joined where they touch or overlap.
        val ranges = words.flatMap { word ->
            Regex(Regex.escape(word), RegexOption.IGNORE_CASE).findAll(text).map { it.range.first to it.range.last + 1 }.toList()
        }.sortedBy { it.first }.fold(mutableListOf<Pair<Int, Int>>()) { joined, next ->
            val last = joined.lastOrNull()
            if (last != null && next.first <= last.second) joined[joined.lastIndex] = last.first to maxOf(last.second, next.second)
            else joined.add(next)
            joined
        }
        return buildAnnotatedString {
            var at = 0
            ranges.forEach { (from, to) ->
                append(text.substring(at, from))
                withStyle(mark) { append(text.substring(from, to)) }
                at = to
            }
            append(text.substring(at))
        }
    }
}
