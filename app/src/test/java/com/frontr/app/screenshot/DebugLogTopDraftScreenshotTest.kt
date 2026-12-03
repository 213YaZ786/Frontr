package com.frontr.app.screenshot

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.debug.RequestLog
import com.frontr.app.di.appModule
import com.frontr.app.feature.debug.DebugLogScreen
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Locks requests.md point 74: the Activity log without chrome, "Activity log" bare and pinned at the top as Search's
 * title, no bar and no back arrow, the page's actions (Copy all, Save to Downloads, Clear in the error colour) its first
 * row, the entries fading under the title. Draws the real DebugLogScreen, its RequestLog (Koin's, the app's module)
 * filled with four entries, and the empty log.
 * Pictures: debug_log_top_draft (entries), debug_log_empty_draft (nothing recorded), phone and tablet, light and dark;
 * the _edge_ pictures are both at 200 % text and on a 360 dp phone.
 * Koin started with the app's own module for a screen that reads its stores, as the app's SettingsScreenshotTest does:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
 * not ported: the earlier draft's copy of the screen, its FloatingTopBar, BarTitle and back arrow (the real screen is
 * drawn now)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class DebugLogTopDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The title's height is measured after the first frame: frames are given before the picture.
    private fun settle() {
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // What the log holds after a launch: Reddit's browser check passed, a sub read, a thread, a failure.
    private val entries = listOf(
        RequestLog.Entry(
            FIXED_NOW - 95_000, RequestLog.Kind.PAGE, "https://www.reddit.com/r/Android/",
            httpStatus = 200, bodyBytes = 412_880, durationMillis = 2_140, outcome = "ok", detail = "25 posts read"
        ),
        RequestLog.Entry(
            FIXED_NOW - 62_000, RequestLog.Kind.PROFILE, "https://www.reddit.com/r/GrapheneOS/",
            httpStatus = 200, bodyBytes = 388_015, durationMillis = 1_870, outcome = "ok", detail = "sub header: icon found, banner found"
        ),
        RequestLog.Entry(
            FIXED_NOW - 41_000, RequestLog.Kind.THREAD, "https://www.reddit.com/r/linux/comments/1pqrst/a_good_week_for_the_people_building_in_the_open/",
            httpStatus = 200, bodyBytes = 96_402, durationMillis = 940, outcome = "ok", detail = "20 comments, 3 more to load"
        ),
        RequestLog.Entry(
            FIXED_NOW - 12_000, RequestLog.Kind.LIST, "https://www.reddit.com/svc/shreddit/community-more-posts/best/?name=privacy",
            httpStatus = 429, durationMillis = 310, outcome = "failed", detail = "Reddit asked to slow down"
        )
    )

    private fun record() {
        val log = GlobalContext.get().get<RequestLog>()
        entries.forEach(log::record)
    }

    @Test
    fun entriesPage() {
        record()
        capture("debug_log_top_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }
    }

    @Test
    fun emptyPage() = capture("debug_log_empty_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }

    @Test
    fun entriesEdge() {
        record()
        captureEdge("debug_log_top_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }
    }

    @Test
    fun emptyEdge() = captureEdge("debug_log_empty_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }
}
