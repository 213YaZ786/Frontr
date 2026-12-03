package com.frontr.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.ColorUtils
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.ui.glass.glassLookOf
import com.frontr.app.ui.theme.FrontrTheme
import com.frontr.app.ui.theme.zone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The letter of an avatar is the name's own, past its "r/" or "u/", as Contacts' LetterTileDrawable takes a display
 * name's first letter
 * (https://android.googlesource.com/platform/packages/apps/Contacts/+/refs/heads/main/src/com/android/contacts/lettertiles/LetterTileDrawable.java#setLetterAndColorFromContactDetails),
 * and its disc stands out on a card in Material's avatar roles
 * (https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/ListTokens.kt#ItemLeadingAvatarColor),
 * the contrast measured with WCAG's ratio as androidx.core's ColorUtils.calculateContrast gives it.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class AvatarLetterTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the letter is the name's first letter or digit past its kind`() {
        assertEquals('A', avatarLetter("r/Android"))
        assertEquals('P', avatarLetter("u/pixel_notes"))
        assertEquals('3', avatarLetter("r/3Dprinting"))
        assertEquals('T', avatarLetter("r/_test"))
        assertEquals('E', avatarLetter("examples"))
        assertNull(avatarLetter(""))
        assertNull(avatarLetter(null))
        assertNull(avatarLetter("r/"))
        assertNull(avatarLetter("u/__"))
        assertNull(avatarLetter("?!"))
    }

    @Test
    fun `the letter disc stands out on its card and its letter on the disc, by day and by night`() {
        val schemes = arrayOfNulls<ColorScheme>(2)
        compose.setContent {
            Column {
                FrontrTheme(darkTheme = false, dynamicColor = false) { schemes[0] = MaterialTheme.colorScheme }
                FrontrTheme(darkTheme = true, dynamicColor = false) { schemes[1] = MaterialTheme.colorScheme }
            }
        }
        compose.waitForIdle()
        for ((night, scheme) in schemes.map { it!! }.withIndex()) {
            val plainCard = scheme.zone.toArgb()
            val glassCard = ColorUtils.compositeColors(glassLookOf(scheme, quiet = true).zoneTint.toArgb(), scheme.background.toArgb())
            val disc = scheme.primaryContainer.toArgb()
            val oldDisc = scheme.surfaceContainerHigh.toArgb()
            val letterOnDisc = ColorUtils.calculateContrast(scheme.onPrimaryContainer.toArgb(), disc)
            val oldLetterOnDisc = ColorUtils.calculateContrast(scheme.onSurfaceVariant.toArgb(), oldDisc)
            val discOnPlain = ColorUtils.calculateContrast(disc, plainCard)
            val discOnGlass = ColorUtils.calculateContrast(disc, glassCard)
            val oldOnPlain = ColorUtils.calculateContrast(oldDisc, plainCard)
            val oldOnGlass = ColorUtils.calculateContrast(oldDisc, glassCard)
            println(
                "avatar contrast ${if (night == 1) "night" else "day"}: letter on disc %.2f (was %.2f), disc on plain card %.2f (was %.2f), disc on glass card %.2f (was %.2f)"
                    .format(letterOnDisc, oldLetterOnDisc, discOnPlain, oldOnPlain, discOnGlass, oldOnGlass)
            )
            // WCAG AA for text: the letter is read on its disc.
            assertTrue("letter on disc $letterOnDisc", letterOnDisc >= 4.5)
            // The new disc stands out on the glass card more than the old one did.
            assertTrue("disc on glass card $discOnGlass against $oldOnGlass", discOnGlass > oldOnGlass)
        }
    }
}
