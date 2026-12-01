package com.frontr.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.model.Post
import com.frontr.app.core.model.PostKind
import com.frontr.app.di.appModule
import com.frontr.app.ui.glass.LocalGlass
import com.frontr.app.ui.glass.rememberGlassLook
import com.frontr.app.ui.theme.FrontrTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A tap on a post card's header opens its sub, the rest of the card opens the post. Set up as PostCardScreenshotTest
 * (Koin with the app's module, the theme and glass look around the card), then one click on the name or the text,
 * what was called counted. Behaviour of
 * https://github.com/tuskyapp/Tusky/blob/develop/app/src/main/java/com/keylesspalace/tusky/adapter/StatusBaseViewHolder.java#setupWithStatus
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostCardHeaderTapTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val post = Post(
        id = "t3_1abcde",
        authorHandle = "examples",
        authorName = "r/Examples",
        relatedHandle = "someone",
        text = "A title to read\n\nThe body of the post.",
        publishedAtMillis = 0L,
        permalink = "https://www.reddit.com/r/Examples/comments/1abcde/a_title_to_read/"
    )

    private val comment = Post(
        id = "t1_kl1mno",
        authorHandle = "examples",
        authorName = "someone",
        text = "A comment to read.",
        publishedAtMillis = 0L,
        permalink = "https://www.reddit.com/r/Examples/comments/1abcde/a_title_to_read/kl1mno/",
        kind = PostKind.REPLY
    )

    private val opened = mutableListOf<String>()
    private var clicks = 0

    private fun show(card: Post, withProfile: Boolean) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                FrontrTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                        PostCard(
                            post = card,
                            onClick = { clicks++ },
                            onOpenLink = {},
                            onDownload = {},
                            onOpenProfile = if (withProfile) { handle -> opened += handle } else null
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text, useUnmergedTree = true).performClick()
        compose.waitForIdle()
    }

    @Test
    fun headerTapOpensTheSubAndNotThePost() {
        show(post, withProfile = true)
        tap("r/Examples")
        assertEquals(listOf("examples"), opened)
        assertEquals(0, clicks)
    }

    @Test
    fun textTapOpensThePost() {
        show(post, withProfile = true)
        tap("The body of the post.")
        assertEquals(emptyList<String>(), opened)
        assertEquals(1, clicks)
    }

    @Test
    fun withoutProfileTheHeaderOpensThePost() {
        show(post, withProfile = false)
        tap("r/Examples")
        assertEquals(emptyList<String>(), opened)
        assertEquals(1, clicks)
    }

    @Test
    fun aCommentsHeaderOpensThePost() {
        show(comment, withProfile = true)
        tap("someone")
        assertEquals(emptyList<String>(), opened)
        assertEquals(1, clicks)
    }
}
