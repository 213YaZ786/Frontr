package com.frontr.app.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.di.appModule
import com.frontr.app.navigation.LocalReadableInset
import com.frontr.app.navigation.TopDestination
import com.frontr.app.ui.component.DockItem
import com.frontr.app.ui.component.FloatingDock
import com.frontr.app.ui.component.PostCard
import com.frontr.app.ui.glass.GlassLook
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.LocalGlassBackdrop
import com.frontr.app.ui.glass.glassSource
import com.frontr.app.ui.glass.rememberGlassBackdrop
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.material3.ShapeDefaults

/**
 * DRAFT (requests.md), nothing of app/src/main changes: the dock's glass over a busy feed. The dock is FloatingDock placed
 * as FrontrApp places it (bottom centre, above the navigation bar, 16 dp), over pages recorded as its backdrop, here posts
 * and colourful stand-ins for their pictures so the glass has something to blur. Light and dark come with the variants.
 * dock_glass_draft_now: today's glass (quiet, surfaceContainer at alpha 0.6 by day), _a: the fill at alpha 0.35 by day,
 * _b: the fill at alpha 0.25 by day. Night is today's in every picture. The fill is set on a copy of the GlassLook in the
 * test; Glass.kt's blur (16 dp by day) is not a field of GlassLook, so _b keeps it: the 24 dp blur cannot be drawn without
 * editing Glass.kt.
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/component/FloatingDock.kt#FloatingDock
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/glass/Glass.kt#rememberGlassLook
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#FrontrApp
 * not ported: FrontrApp's pager, the side dock, the guide and the reveal; rememberGlassLook's other branches (the copy changes
 * the day fill only)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class DockGlassDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    @Test
    fun now() = capture("dock_glass_draft_now") { Feed(alpha = null) }

    @Test
    fun a() = capture("dock_glass_draft_a") { Feed(alpha = 0.35f) }

    @Test
    fun b() = capture("dock_glass_draft_b") { Feed(alpha = 0.25f) }

    // Glass effects off: the dock as Material's floating toolbar (its container, shape and elevation), on the phone.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingToolbar.kt#FloatingToolbarDefaults
    @Test
    fun nowPlain() = capture("dock_glass_draft_now", plain = true) { Feed(alpha = null) }

    @Test
    fun nowEdge() = captureEdge("dock_glass_draft_now") { Feed(alpha = null) }

    @Test
    fun aEdge() = captureEdge("dock_glass_draft_a") { Feed(alpha = 0.35f) }

    @Test
    fun bEdge() = captureEdge("dock_glass_draft_b") { Feed(alpha = 0.25f) }

    // The look with the day fill changed: a GlassLook copy (the class has no copy of its own), night untouched.
    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/ui/glass/Glass.kt#rememberGlassLook
    @Composable
    private fun dockLook(base: GlassLook?, alpha: Float?): GlassLook? {
        if (base == null || alpha == null || base.dark) return base
        val fill = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
        return GlassLook(
            dark = base.dark,
            ground = base.ground,
            halos = base.halos,
            zoneTint = base.zoneTint,
            floatTint = fill,
            accentTint = base.accentTint,
            quiet = base.quiet
        )
    }

    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#FrontrApp
    @Composable
    private fun Feed(alpha: Float?) {
        val look = LocalGlass.current
        val tabsBackdrop = rememberGlassBackdrop()
        val tabsSource = if (look != null) Modifier.glassSource(tabsBackdrop, look) else Modifier
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().clipToBounds().then(tabsSource).padding(horizontal = LocalReadableInset.current),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Picture(Color(0xFFE91E63), Color(0xFFFFC107))
                PostCard(post = DraftPosts[0], onClick = {}, onOpenLink = {}, onDownload = {})
                Picture(Color(0xFF00BCD4), Color(0xFF3F51B5))
                PostCard(post = DraftPosts[1], onClick = {}, onOpenLink = {}, onDownload = {})
                Picture(Color(0xFFFF5722), Color(0xFF8BC34A))
                Picture(Color(0xFF9C27B0), Color(0xFF03A9F4))
                Picture(Color(0xFFFFEB3B), Color(0xFFE91E63))
            }
            CompositionLocalProvider(
                LocalGlassBackdrop provides tabsBackdrop.takeIf { look != null },
                LocalGlass provides dockLook(look, alpha)
            ) {
                FloatingDock(
                    items = TopDestination.entries.map { DockItem(it.icon, it.label) },
                    position = 0f,
                    onSelect = {},
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
                )
            }
        }
    }

    // A colourful stand-in for a post's picture (no Coil picture here), as the cards carry theirs: full card width.
    @Composable
    private fun Picture(from: Color, to: Color) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).height(220.dp)
                .clip(ShapeDefaults.ExtraLarge)
                .background(Brush.linearGradient(listOf(from, to)))
        )
    }
}
