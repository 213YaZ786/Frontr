package com.frontr.app.feature.feed

import android.content.Intent
import android.content.pm.ShortcutManager
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.MainActivity
import com.frontr.app.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A community on the home screen (point 83), as Infinity's ShortcutManager builds and pins it through androidx's
 * ShortcutManagerCompat: the shortcut's intent (explicit, VIEW, the community's https address, Frontr's own activity),
 * its id and label, pinned where the launcher can and nothing asked where it cannot (Robolectric's ShadowShortcutManager).
 * https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/subreddit/shortcut/ShortcutManager.java#requestPinShortcut
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class CommunityShortcutTest {

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val icon get() = IconCompat.createWithResource(context, R.mipmap.ic_launcher)
    private val shortcutManager get() = context.getSystemService(ShortcutManager::class.java)

    @Test
    fun theIntentIsAnExplicitViewOfTheCommunitysAddress() {
        val intent = getInfo(context, "Android", icon).intent
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://www.reddit.com/r/Android/", intent.dataString)
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(context.packageName, intent.component?.packageName)
        assertEquals(context.packageName, intent.`package`)
        assertNull(intent.extras)
    }

    @Test
    fun itsIdAndLabelAreTheCommunitys() {
        val info = getInfo(context, "Android", icon)
        assertEquals(context.packageName + ".shortcut.Android", info.id)
        assertEquals("r/Android", info.shortLabel)
    }

    @Test
    fun pinnedWhereTheLauncherCan() {
        shadowOf(shortcutManager).setIsRequestPinShortcutSupported(true)
        assertTrue(requestPinShortcut(context, "Android", icon))
        val pinned = shortcutManager.pinnedShortcuts
        assertEquals(listOf(context.packageName + ".shortcut.Android"), pinned.map { it.id })
        assertEquals("https://www.reddit.com/r/Android/", pinned.single().intent?.dataString)
    }

    @Test
    fun nothingIsAskedWhereTheLauncherCannot() {
        shadowOf(shortcutManager).setIsRequestPinShortcutSupported(false)
        assertFalse(ShortcutManagerCompat.isRequestPinShortcutSupported(context))
        assertFalse(requestPinShortcut(context, "Android", icon))
        assertTrue(shortcutManager.pinnedShortcuts.isEmpty())
    }

    @Test
    fun aCommunityWithoutIconWearsTheAppsMark() = runBlocking {
        val shown = communityIcon(context, null)
        assertEquals(IconCompat.TYPE_RESOURCE, shown.type)
        assertEquals(R.mipmap.ic_launcher, shown.resId)
    }
}
