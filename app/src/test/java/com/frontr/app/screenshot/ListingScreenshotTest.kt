package com.frontr.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasAnyDescendant
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.data.accounts.AccountStore
import com.frontr.app.data.settings.SettingsStore
import com.frontr.app.data.settings.ThemeMode
import com.frontr.app.di.appModule
import com.frontr.app.navigation.FrontrApp
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.glassGround
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.DisplayPrefs
import com.frontr.app.ui.theme.FrontrTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoboVideoOptions
import com.github.takahirom.roborazzi.RoboVideoRecorderScope
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.recordScreenRoboVideo
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * The app's page in a store: six phone pictures and a demo, drawn on the JVM from the real app (FrontrApp, its
 * navigation, view models and stores) over fixed subreddits. Nothing is compared: the files are outputs, written only
 * when asked, so build.sh's verify run skips this class. To write them:
 *
 *     Modules/tools/gradle.sh Frontr recordRoborazziDebug --tests '*ListingScreenshotTest*' -Proborazzi.listing=true
 *
 * On a Roborazzi task, its Gradle plugin hands every `roborazzi.`-prefixed Gradle property to the tests as a system
 * property (a plain testDebugUnitTest does not), so no build file changes. Into fastlane/metadata/android/en-US/images: phoneScreenshots/1.png to 6.png (1080 x 2400)
 * and demo.gif (360 x 800, 10 fps). To copy into another app: its own frame (MainActivity's setContent), its own fake
 * network answers, its own taps.
 *
 * Reddit is never reached: Koin's HttpClient is replaced by one whose OkHttp interceptor answers each address with a
 * page in Reddit's own markup (RedditParserTest's golden pages), so the app reads, parses and caches as it does live.
 *
 * Ports:
 * https://github.com/takahirom/roborazzi/blob/main/sample-android/src/test/java/com/github/takahirom/roborazzi/sample/ComposeVideoRecordingTest.kt#ComposeVideoRecordingTest
 * https://github.com/takahirom/roborazzi/blob/main/roborazzi/src/main/java/com/github/takahirom/roborazzi/RoboVideoRecording.kt#recordScreenRoboVideo
 * https://github.com/android/nowinandroid/blob/main/core/screenshot-testing/src/main/kotlin/com/google/samples/apps/nowinandroid/core/testing/util/ScreenshotHelper.kt#captureForDevice
 * not ported from ComposeVideoRecordingTest: recordVideoWithDelay, recordVideoAsApng and recordVideoSettlesWithoutDelay
 * (the node-scoped and APNG variants; a screen recording in GIF is what the page shows), AnimatedBoxContent (the app
 * is the content)
 * not ported from RoboVideoRecording.kt: recordRoboVideo, recordVideo, recordUntilSettled, saveAnimatedImage,
 * scaledDimension, idleMainLooperFor, RoboVideoRecorderScope, RoboVideoOptions (Roborazzi 1.79.0's own, called from
 * its jar)
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ListingScreenshotTest : ScreenshotBase() {

    // Only when asked (-Proborazzi.listing=true): skipped, never compared, in every other run. Koin starts after the
    // check, with the app's module and the fake Reddit over its HttpClient.
    @Before
    fun startKoinOnce() {
        assumeTrue(System.getProperty("roborazzi.listing") == "true")
        // Installs allowed, as on a phone where Updates was set up: the guide's Updates tile is done.
        shadowOf(compose.activity.packageManager).setCanRequestPackageInstalls(true)
        startKoin {
            allowOverride(true)
            androidContext(compose.activity.applicationContext)
            modules(appModule, module { single<HttpClient> { fakeRedditClient() } })
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The listing's six pictures, in the order the store shows them, each at the phone's full size.
    @Test
    @Config(qualifiers = PHONE)
    fun listing() {
        showApp()
        setTheme(ThemeMode.LIGHT)
        captureForDevice("6")
        follow()

        shown(hasContentDescription("Start")).performClick()
        settle(2_500)
        captureForDevice("1")

        shown(hasText(HOME_FIRST.title)).performClick()
        waitFor(hasText(COMMENTS.getValue(HOME_FIRST.id).first().text, substring = true))
        settle(1_500)
        captureForDevice("2")

        back(gone = hasText(COMMENTS.getValue(HOME_FIRST.id).first().text, substring = true))
        tab("Subreddits")
        settle(1_500)
        captureForDevice("4")

        val log = GlobalContext.get().get<com.frontr.app.core.debug.RequestLog>()
        val readsBefore = log.entries.value.count { "/r/Android/" in it.url }
        shown(hasText("r/Android")).performClick()
        setTheme(ThemeMode.DARK)
        waitUntil("r/Android read again") { log.entries.value.count { "/r/Android/" in it.url } > readsBefore }
        waitFor(hasText(SUBS.first().description))
        settle(1_500)
        captureForDevice("3")

        back(gone = hasText(SUBS.first().description))
        tab("Settings")
        settle(1_500)
        shown(hasText("Appearance")).performClick()
        settle(1_500)
        captureForDevice("5")
    }

    // The demo, as ComposeVideoRecordingTest#recordVideoScreen records a screen: the clock paused and stepped by
    // recordScreenRoboVideo, each interaction through the rule's semantics, delay() between them. 360 x 800 (the same
    // phone at mdpi) at 10 fps keeps every frame small in memory and the GIF under 10 MB.
    // https://github.com/takahirom/roborazzi/blob/main/sample-android/src/test/java/com/github/takahirom/roborazzi/sample/ComposeVideoRecordingTest.kt#recordVideoScreen
    // https://github.com/takahirom/roborazzi/blob/main/roborazzi/src/main/java/com/github/takahirom/roborazzi/RoboVideoRecording.kt#recordScreenRoboVideo
    @Test
    @Config(qualifiers = DEMO_PHONE)
    fun demo() {
        showApp()
        setTheme(ThemeMode.LIGHT)
        follow()
        recordScreenRoboVideo(
            composeRule = compose,
            file = File("$IMAGES/demo.gif"),
            videoOptions = RoboVideoOptions(fps = DEMO_FPS),
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record)
        ) {
            delay(1_500)
            shown(hasContentDescription("Start")).performClick()
            delay(2_000)
            val list = shown(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            list.performTouchInput { swipeUp(startY = height * 0.75f, endY = height * 0.4f, durationMillis = 300) }
            delay(1_500)
            val opened = postInView()
            shown(hasText(opened.title)).performClick()
            COMMENTS[opened.id]?.first()?.let { first -> waitFrames(hasText(first.text, substring = true)) }
            delay(2_000)
            back()
            delay(1_200)
            shown(hasText(postInView().title)).performTouchInput { longClick() }
            delay(1_800)
            // The veil around the menu closes it, as HoldMenu's full-size clickable Box does.
            compose.onAllNodes(isRoot()).onLastRoot().performTouchInput { click(Offset(centerX, height * 0.04f)) }
            delay(1_000)
        }
    }

    // MainActivity's frame, as it sets its content: the theme from the settings, the quiet glass look, the page's
    // ground, then FrontrApp. dynamicColor off so the pictures do not depend on the machine's palette; inspection mode on
    // as captureForDevice sets it.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/MainActivity.kt#onCreate
    // not ported: enableEdgeToEdge and its bar styles (Robolectric draws no system bar), receive (no link intent)
    private fun showApp() {
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                val store: SettingsStore = GlobalContext.get().get()
                val settings by store.settings.collectAsState()
                val dark = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
                FrontrTheme(
                    darkTheme = dark,
                    dynamicColor = false,
                    pureBlack = settings.pureBlack,
                    textScale = settings.textScale,
                    display = DisplayPrefs(compact = settings.compactPosts, squareAvatars = settings.squareAvatars)
                ) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, settings.glass, quiet = true)
                    CompositionLocalProvider(LocalGlass provides look) {
                        Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                            FrontrApp()
                        }
                    }
                }
            }
        }
        // The clock held from the start, as recordVideo holds it (autoAdvance off): a running mark never keeps the
        // rule from idling; time moves only through settle.
        // https://github.com/takahirom/roborazzi/blob/main/roborazzi/src/main/java/com/github/takahirom/roborazzi/RoboVideoRecording.kt#recordVideo
        compose.mainClock.autoAdvance = false
        settle(1_000)
    }

    // RoboVideoRecorderScope.delay without its captureFrame: the Compose clock and the main looper stepped together.
    // https://github.com/takahirom/roborazzi/blob/main/roborazzi/src/main/java/com/github/takahirom/roborazzi/RoboVideoRecording.kt#delay
    private fun settle(durationMillis: Long) {
        var remainingMillis = durationMillis
        while (remainingMillis > 0) {
            val stepMillis = minOf(STEP_MILLIS, remainingMillis)
            compose.mainClock.advanceTimeBy(stepMillis)
            ShadowLooper.idleMainLooper(stepMillis, TimeUnit.MILLISECONDS)
            compose.waitForIdle()
            remainingMillis -= stepMillis
        }
    }

    // A wait on the fake network's answers (read on IO threads, in real time): the clock stepped, a pause, the check,
    // and a failure rather than a hang after READ_TIMEOUT.
    private fun waitUntil(what: String, condition: () -> Boolean) {
        val until = System.nanoTime() + READ_TIMEOUT * 1_000_000
        while (!condition()) {
            check(System.nanoTime() < until) { "Timed out waiting for $what" }
            settle(STEP_MILLIS)
            Thread.sleep(STEP_MILLIS)
        }
    }

    // The app's own setting, as Settings > Appearance writes it.
    private fun setTheme(mode: ThemeMode) {
        GlobalContext.get().get<SettingsStore>().update { it.copy(themeMode = mode) }
        settle(500)
    }

    // The subreddits followed while the guide is open, filed in their folders through the app's own store; Home reads
    // each once through the fake network. The main looper's clock then moves 10 s on, so HostThrottle's next turn is due.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/accounts/AccountStore.kt#add
    private fun follow() {
        val accounts = GlobalContext.get().get<AccountStore>()
        SUBS.forEach { accounts.add(it.name) }
        SUBS.forEach { sub -> sub.folder?.let { accounts.setFolder(sub.name, it) } }
        val feeds = File(compose.activity.filesDir, "feeds")
        waitUntil("every subreddit read") { feeds.listFiles().orEmpty().count { it.name.endsWith(".json") } >= SUBS.size }
        waitFor(hasText(HOME_FIRST.title))
        settle(10_000)
    }

    // As captureForDevice takes its picture, the device already set (the test's qualifiers) and the content shown; the
    // whole screen, every window, at full size, recorded whatever the Roborazzi task.
    // https://github.com/android/nowinandroid/blob/main/core/screenshot-testing/src/main/kotlin/com/google/samples/apps/nowinandroid/core/testing/util/ScreenshotHelper.kt#captureForDevice
    // not ported: extractSpecs and setQualifiers (the @Config qualifiers do it), DeviceConfigurationOverride's DarkMode
    // (the app's own theme setting), the accessibility check (no roborazzi-accessibility-check dependency here; the
    // screens' own tests run it where they are compared)
    private fun captureForDevice(screenshotName: String) {
        settle(STEP_MILLIS)
        captureScreenRoboImage("$IMAGES/phoneScreenshots/$screenshotName.png", roborazziOptions = listingOptions)
    }

    private val listingOptions = RoborazziOptions(
        taskType = RoborazziTaskType.Record,
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 1.0)
    )

    // The first node matching that lies whole on the screen: the pager keeps its other tabs composed beside it.
    private fun shown(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        val node = onScreen(matcher).firstOrNull() ?: error("Nothing on screen matches ${matcher.description}")
        return compose.onNode(SemanticsMatcher("node ${node.id}") { it.id == node.id }, useUnmergedTree = true)
    }

    private fun onScreen(matcher: SemanticsMatcher, top: Float = 0f, bottom: Float = 1f): List<SemanticsNode> {
        val view = compose.activity.window.decorView
        return compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().filter {
            val at = it.boundsInWindow
            at.width > 0 && at.left >= 0 && at.right <= view.width && at.top >= view.height * top && at.bottom <= view.height * bottom
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        waitUntil(matcher.description) { compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    // Inside the recording: frames go on while the page is read (capped, so a slow read never runs the GIF long).
    private fun RoboVideoRecorderScope.waitFrames(matcher: SemanticsMatcher) {
        var frames = 0
        while (compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isEmpty() && frames++ < 60) delay(1_000L / DEMO_FPS)
    }

    // A post of Home in the middle of the screen, one with comments when there is one.
    private fun postInView(): FixturePost {
        val inMiddle = ALL_POSTS.filter { onScreen(hasText(it.title), top = 0.2f, bottom = 0.8f).isNotEmpty() }
        return inMiddle.firstOrNull { it.id in COMMENTS } ?: inMiddle.first()
    }

    // A dock tab by a touch on it (FloatingDock's clickable Box, role Tab, its Icon labelled), as a finger opens it:
    // performClick is a tap at the node's centre, so whatever lies over the dock would take it instead.
    // Ported from https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/Actions.kt#performClick
    private fun tab(label: String) {
        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasAnyDescendant(hasContentDescription(label)),
            useUnmergedTree = true
        ).performClick()
        settle(STEP_MILLIS)
    }

    // Back, then the clock stepped until the page left is gone from the tree ([gone], one of its texts): its pop
    // transition covers the dock while it runs. Capped at BACK_MILLIS; null steps once, as the demo's frames run on.
    private fun back(gone: SemanticsMatcher? = null) {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        var waitedMillis = 0L
        do {
            settle(STEP_MILLIS)
            waitedMillis += STEP_MILLIS
        } while (gone != null && waitedMillis < BACK_MILLIS &&
            compose.onAllNodes(gone, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.onLastRoot(): SemanticsNodeInteraction =
        get(fetchSemanticsNodes().size - 1)

    // Koin's HttpClient as HttpClientFactory.create builds it, its interceptor answering instead of the network.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/network/HttpClientFactory.kt#create
    // not ported: the cookie jar, the user agent, ResponseLimit, HttpTrace, HttpTimeout and defaultRequest (nothing leaves)
    private fun fakeRedditClient(): HttpClient = HttpClient(OkHttp) {
        expectSuccess = false
        followRedirects = true
        engine { addInterceptor(FakeReddit) }
    }

    /**
     * Reddit's pages for the fixed subreddits: a sub's address gets its listing, a post's its page with the comments.
     * The markup is RedditParserTest's golden pages' (shreddit-subreddit-header, shreddit-post, shreddit-comment and
     * the rich text blocks), so RedditParser reads them as it reads Reddit.
     * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/data/reddit/RedditParserTest.kt#POST_PAGE
     */
    private object FakeReddit : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val path = request.url.encodedPath
            val page = Regex("/comments/([a-z0-9]+)").find(path)?.let { postPage("t3_" + it.groupValues[1]) }
                ?: Regex("^/r/([A-Za-z0-9_]+)").find(path)?.let { listingPage(it.groupValues[1]) }
            return Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(if (page != null) 200 else 404)
                .message(if (page != null) "OK" else "Not Found")
                .body(page.orEmpty().toResponseBody("text/html; charset=utf-8".toMediaType()))
                .build()
        }

        private fun listingPage(name: String): String? {
            val sub = SUBS.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: return null
            return "<shreddit-subreddit-header name=\"${sub.name}\" prefixed-name=\"r/${sub.name}\" " +
                "description=\"${escape(sub.description)}\"></shreddit-subreddit-header>\n" +
                sub.posts.joinToString("\n") { "${postTag(sub, it)}</shreddit-post>" }
        }

        private fun postPage(id: String): String? {
            val sub = SUBS.firstOrNull { s -> s.posts.any { it.id == id } } ?: return null
            val post = sub.posts.first { it.id == id }
            val body = post.body?.let { "<div slot=\"text-body\"><div id=\"$id-post-rtjson-content\" class=\"md\"><p>${escape(it)}</p></div></div>" }.orEmpty()
            val comments = COMMENTS[id].orEmpty().joinToString("\n") { c ->
                "<shreddit-comment created=\"${iso(c.hoursAgo)}\" author=\"${c.author}\" depth=\"${c.depth}\" " +
                    "permalink=\"/r/${sub.name}/comments/${id.removePrefix("t3_")}/comment/${c.id}/\" score=\"${c.score}\">" +
                    "<div id=\"t1_${c.id}-comment-rtjson-content\" slot=\"comment\"><div><p>${escape(c.text)}</p></div></div>" +
                    "</shreddit-comment>"
            }
            return "${postTag(sub, post)}$body</shreddit-post>\n$comments"
        }

        private fun postTag(sub: FixtureSub, post: FixturePost): String {
            val slug = post.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
            val link = post.link?.let { "content-href=\"$it\" domain=\"${it.substringAfter("://").substringBefore('/')}\" " }.orEmpty()
            return "<shreddit-post permalink=\"/r/${sub.name}/comments/${post.id.removePrefix("t3_")}/$slug/\" $link" +
                "comment-count=\"${post.comments}\" created-timestamp=\"${iso(post.hoursAgo)}\" id=\"${post.id}\" " +
                "post-title=\"${escape(post.title)}\" post-type=\"${if (post.link != null) "link" else "text"}\" score=\"${post.score}\" " +
                "subreddit-prefixed-name=\"r/${sub.name}\" author=\"${post.author}\" subreddit-name=\"${sub.name}\">"
        }

        private fun iso(hoursAgo: Double) = Instant.ofEpochMilli(FIXED_NOW - (hoursAgo * 3_600_000).toLong()).toString()

        private fun escape(text: String) =
            text.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;")
    }

    class FixtureSub(val name: String, val folder: String?, val description: String, val posts: List<FixturePost>)

    class FixturePost(
        val id: String, val title: String, val hoursAgo: Double, val score: Int, val comments: Int, val author: String,
        val body: String? = null, val link: String? = null
    )

    class FixtureComment(val id: String, val author: String, val depth: Int, val hoursAgo: Double, val score: Int, val text: String)

    private companion object {
        // 1080 x 2400 for the listing; the same phone at mdpi, 360 x 800, for the demo (540 x 1200 at 20 fps gave 32 MB,
        // its glass gradients costing ~145 KB a frame in GIF).
        const val PHONE = "w360dp-h800dp-xxhdpi"
        const val DEMO_PHONE = "w360dp-h800dp-mdpi"
        const val DEMO_FPS = 10
        const val IMAGES = "../fastlane/metadata/android/en-US/images"
        const val READ_TIMEOUT = 60_000L
        const val STEP_MILLIS = 50L
        const val BACK_MILLIS = 3_000L

        val SUBS = listOf(
            FixtureSub(
                "Android", "Tech", "News, apps and help for Android phones and tablets.", listOf(
                    FixturePost(
                        "t3_1q7ka2", "Android 17 QPR1 beta 2 is rolling out to Pixel phones", 1.5, 2_140, 312, "pixel_notes",
                        body = "The update brings the new lock screen clock styles and fixes the battery drain some of you " +
                            "reported on beta 1. Look in Settings, System, Software updates."
                    ),
                    FixturePost(
                        "t3_1q6zx9", "Material 3 Expressive comes to more Google apps", 7.0, 980, 141, "uxwatch",
                        link = "https://android-developers.googleblog.com/2026/11/material-3-expressive.html"
                    ),
                    FixturePost(
                        "t3_1q5mw3", "What is the first app you install on a new phone?", 20.0, 1_530, 864, "tamsin_r",
                        body = "Mine is a file manager. Curious what everyone else reaches for."
                    )
                )
            ),
            FixtureSub(
                "space", "Science", "Space news and the night sky, shared and discussed.", listOf(
                    FixturePost(
                        "t3_1q7d4m", "The Moon passes in front of Saturn tonight, visible across Europe", 2.5, 5_300, 210, "orbit_watch",
                        body = "Clear skies wanted. The occultation starts around 21:40 UTC and lasts about an hour."
                    ),
                    FixturePost(
                        "t3_1q6a2b", "Europa Clipper sends its first images from the cruise to Jupiter", 14.0, 7_900, 380, "deep_field",
                        link = "https://www.nasa.gov/missions/europa-clipper/"
                    )
                )
            ),
            FixtureSub(
                "linux", "Tech", "All things Linux and the people who build it.", listOf(
                    FixturePost(
                        "t3_1q7f01", "Linux 6.18 released with faster suspend on laptops", 3.0, 3_210, 402, "kernel_reader",
                        link = "https://www.kernel.org/"
                    ),
                    FixturePost(
                        "t3_1q6c77", "Moved my parents to Linux, one year later", 11.0, 4_120, 655, "ruthb",
                        body = "No calls about pop-ups since. The printer worked out of the box and updates run on their own every Sunday."
                    ),
                    FixturePost(
                        "t3_1q4r2e", "Which file system for a home server in 2026?", 30.0, 410, 233, "homelab_ines",
                        body = "Two disks, mostly photos and backups. Leaning towards btrfs for the snapshots."
                    )
                )
            ),
            FixtureSub(
                "GrapheneOS", "Tech", "The privacy and security focused mobile OS.", listOf(
                    FixturePost(
                        "t3_1q7b5c", "New release with the November security patch", 5.0, 860, 97, "release_bot",
                        body = "Full changelog on the releases page. Updates arrive over the air within the day."
                    ),
                    FixturePost(
                        "t3_1q5hh8", "Moving from stock Android without losing your data", 26.0, 640, 118, "mo_ait",
                        body = "A short checklist that worked for me: export the authenticator codes first, then the messages."
                    )
                )
            ),
            FixtureSub(
                "science", "Science", "Peer reviewed research, read and discussed.", listOf(
                    FixturePost(
                        "t3_1q6t8n", "Long-term study finds a daily walk cuts heart disease risk by a fifth", 6.0, 9_100, 1_203, "sci_digest",
                        link = "https://www.nature.com/"
                    ),
                    FixturePost(
                        "t3_1q4e5f", "How do tides work on the side of the Earth away from the Moon?", 33.0, 2_300, 188, "curious_quentin",
                        body = "I get the near side. Why is there a second bulge on the far side?"
                    )
                )
            ),
            FixtureSub(
                "fdroid", null, "The catalogue of free and open source Android apps.", listOf(
                    FixturePost(
                        "t3_1q6x3a", "F-Droid client 1.24 brings faster repository updates", 9.0, 520, 64, "fdroid_news",
                        link = "https://f-droid.org/en/news/"
                    ),
                    FixturePost(
                        "t3_1q3k1p", "Open source apps that deserve more users", 38.0, 1_190, 402, "lena_w",
                        body = "Share the ones you use every day and why."
                    )
                )
            )
        )

        val ALL_POSTS = SUBS.flatMap { it.posts }.sortedBy { it.hoursAgo }
        val HOME_FIRST = ALL_POSTS.first()

        val COMMENTS = mapOf(
            "t3_1q7ka2" to listOf(
                FixtureComment("o1a2b3", "jmoreau", 0, 1.2, 412, "Battery is much better on my Pixel 9. I lost 4% overnight instead of 15%."),
                FixtureComment("o1a2b4", "pixel_tinkerer", 1, 1.0, 96, "Same here. The new clock is nice too, I went with the thin one."),
                FixtureComment("o1a2b5", "jmoreau", 2, 0.8, 31, "The thin one looks great on the always on display."),
                FixtureComment("o1a2b6", "nadia_k", 0, 1.1, 188, "Did anyone else get the gesture bar back after updating? It was hidden on beta 1."),
                FixtureComment("o1a2b7", "al_builds", 1, 0.9, 54, "It came back for me too. Turn it off and on again in Settings, Display."),
                FixtureComment("o1a2b8", "samir_h", 0, 0.7, 77, "1.2 GB on a Pixel 8, the install took about twenty minutes.")
            ),
            "t3_1q7d4m" to listOf(
                FixtureComment("o2a2b3", "stargazer_lyon", 0, 2.0, 140, "Clouds over Lyon so far, fingers crossed."),
                FixtureComment("o2a2b4", "kaito_obs", 1, 1.8, 61, "Binoculars are enough to watch the rings slip behind the edge."),
                FixtureComment("o2a2b5", "maren_s", 0, 1.5, 38, "Set an alarm, thanks for the heads up.")
            ),
            "t3_1q7f01" to listOf(
                FixtureComment("o3a2b3", "kernel_reader", 0, 2.6, 220, "Suspend on my ThinkPad finally takes under a second."),
                FixtureComment("o3a2b4", "ruthb", 0, 2.2, 75, "Any news on the new scheduler defaults?"),
                FixtureComment("o3a2b5", "kernel_reader", 1, 2.0, 49, "They are in, but off by default for now.")
            ),
            "t3_1q7b5c" to listOf(
                FixtureComment("o4a2b3", "lena_w", 0, 4.5, 66, "Updated overnight, everything works on my 9a."),
                FixtureComment("o4a2b4", "mo_ait", 0, 4.0, 41, "Thank you to the team for the quick patch.")
            ),
            "t3_1q6t8n" to listOf(
                FixtureComment("o5a2b3", "dr_hassan", 0, 5.5, 530, "The effect held after adjusting for diet and smoking, which is the interesting part."),
                FixtureComment("o5a2b4", "quentin_m", 1, 5.0, 120, "How long was the walk in the study?"),
                FixtureComment("o5a2b5", "dr_hassan", 2, 4.8, 98, "Around thirty minutes a day, at an easy pace.")
            )
        )
    }
}
