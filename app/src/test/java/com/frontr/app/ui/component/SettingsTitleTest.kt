package com.frontr.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 50: Settings' title never moves. SettingsScreen has no scroll behaviour any more (no heightOffset to read), its
 * title is FloatingFrame's pinned top: a fling down and one up on a long page leave the title where it was.
 * Driven as androidx drives its scroll tests, through the test rule's touch input
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/foundation/foundation/integration-tests/foundation-demos/src/main/java/androidx/compose/foundation/demos/ScrollableDemo.kt
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SettingsTitleTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `a fling down and up leaves the title where it was`() {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                FrontrTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                        val scroll = rememberScrollState()
                        FloatingFrame(bottom = 0.dp, scroll = scroll, softEdge = true, top = { FloatingTop("Settings") }) { padding ->
                            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                                SettingsHeaderSpacer(padding)
                                Spacer(Modifier.height(4000.dp))
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val before = compose.onNodeWithText("Settings").fetchSemanticsNode().boundsInRoot
        compose.onRoot().performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertEquals(before, compose.onNodeWithText("Settings").fetchSemanticsNode().boundsInRoot)
        compose.onRoot().performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(before, compose.onNodeWithText("Settings").fetchSemanticsNode().boundsInRoot)
    }
}
