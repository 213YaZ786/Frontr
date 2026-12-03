package com.frontr.app.screenshot

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.link.LinkSheet
import com.frontr.app.core.link.PublicSuffix
import com.frontr.app.core.link.SignedPackages
import com.frontr.app.core.link.SigningPackageManager
import com.frontr.app.navigation.ReadableScroll
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.glassGround
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The link sheet (core/link/LinkSheet.kt, the links kit) on a bsky.app link, drawn as FrontrApp opens it, in its three
 * states: Yiḍ installed and ours ("Open in Yiḍ" first and filled, Open unfilled), Yiḍ missing and Store there ("Yiḍ
 * reads this" with Install), neither (the sheet as before). The real table holds the readers' real certificates, which
 * no test can sign with, so Yiḍ and Store are their debug packages signed as this debug build is (OurReaders and
 * StoreLink accept those in a debug build only); Store's door is granted as Android grants it.
 * Pictures: link_sheet_reader_open, link_sheet_reader_install, link_sheet_reader_none; phone and tablet, light and dark,
 * with _edge_font200 and _edge_narrow. A last test taps "Open in Yiḍ" and reads the intent the activity started.
 * The dialog's window takes the size it asks for (robolectric.windowManager.useRequestedSize), as a phone gives it, and
 * as Yiḍ's DialogRestTest sets it for a real dialog at 200 %:
 * https://github.com/robolectric/robolectric/blob/master/shadows/framework/src/main/java/org/robolectric/shadows/ShadowWindowManagerGlobal.java#configureWindowFrames
 * The edge pictures are LinkSheetExpandDraftScreenshotTest's captureEdgeWindow:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/LinkSheetExpandDraftScreenshotTest.kt#captureEdgeWindow
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36], shadows = [SigningPackageManager::class])
class LinkSheetReaderScreenshotTest : ScreenshotBase() {

    @Before
    fun inPlace() {
        System.setProperty(USE_REQUESTED_SIZE, "true")
        // The suffixes the app reads from its assets, as LinkWarningsTest puts them in place.
        PublicSuffix.install(PublicSuffix.parse(
            listOf("src/main/assets/links/public_suffix_list.txt", "app/src/main/assets/links/public_suffix_list.txt")
                .map(::File).first { it.exists() }.readText()
        ))
        SignedPackages.signThisApp(RuntimeEnvironment.getApplication(), SignedPackages.OTHER)
    }

    @After
    fun out() {
        System.clearProperty(USE_REQUESTED_SIZE)
        PublicSuffix.install(null)
    }

    private fun yidInstalled() = SignedPackages.install("com.yid.app.debug", SignedPackages.OTHER)

    private fun storeInstalled() {
        SignedPackages.install("com.yaz.store.debug", SignedPackages.OTHER)
        SignedPackages.grantDoor("com.yaz.store.debug")
    }

    @Test
    fun open() {
        yidInstalled()
        storeInstalled()
        capture("link_sheet_reader_open", window = true) { Sheet() }
        captureEdgeWindow("link_sheet_reader_open") { Sheet() }
    }

    @Test
    fun install() {
        storeInstalled()
        capture("link_sheet_reader_install", window = true) { Sheet() }
        captureEdgeWindow("link_sheet_reader_install") { Sheet() }
    }

    @Test
    fun none() {
        capture("link_sheet_reader_none", window = true) { Sheet() }
        captureEdgeWindow("link_sheet_reader_none") { Sheet() }
    }

    @Test
    fun openInYidStartsTheReader() {
        yidInstalled()
        var opened: String? = null
        compose.activity.setContent {
            FrontrTheme(darkTheme = false, dynamicColor = false) {
                LinkSheet(url = LINK, onDismiss = {}, onOpen = { opened = it })
            }
        }
        compose.waitForIdle()
        compose.onNode(hasText("Open in Yiḍ") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        val started = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("com.yid.app.debug", started.`package`)
        assertEquals(Uri.parse(LINK), started.data)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, started.flags)
        assertNull(started.extras)
        assertNull(started.component)
        // The browser's way out is not taken.
        assertNull(opened)
    }

    @Composable
    private fun Sheet() {
        LinkSheet(url = LINK, onDismiss = {}, onOpen = {})
    }

    // ScreenshotBase's captureEdge with the window's capture, since the sheet is a window of its own: the screen at
    // 200 % text and on a 360 dp phone, by day, the font scale and the qualifiers put back after.
    private fun captureEdgeWindow(name: String, body: @Composable () -> Unit) {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            listOf(
                Triple("font200", "w411dp-h914dp-420dpi", 2f),
                Triple("narrow", "w360dp-h760dp-xhdpi", 1f)
            ).forEach { (edge, qualifiers, fontScale) ->
                RuntimeEnvironment.setQualifiers(qualifiers)
                RuntimeEnvironment.setFontScale(fontScale)
                val picture = edgePictures++
                compose.activity.setContent {
                    CompositionLocalProvider(LocalInspectionMode provides true) {
                        FrontrTheme(darkTheme = false, dynamicColor = false) {
                            val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                            CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                                key(picture) {
                                    Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                                        ReadableScroll { body() }
                                    }
                                }
                            }
                        }
                    }
                }
                compose.waitForIdle()
                captureScreenRoboImage("src/test/screenshots/${name}_edge_${edge}.png", roborazziOptions = edgeOptions)
            }
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }

    // ScreenshotBase's pictures counter, for the edge pictures: a key per picture gives each its own saved state.
    private var edgePictures = 1000

    // ScreenshotBase's options: pixel-perfect, recorded at half size.
    private val edgeOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
    )

    private companion object {
        const val LINK = "https://bsky.app/profile/someone.bsky.social/post/3k4duaz5vfs2b"

        // ShadowWindowManagerGlobal's switch: a window gets the size it asks for, as on a phone.
        const val USE_REQUESTED_SIZE = "robolectric.windowManager.useRequestedSize"
    }
}
