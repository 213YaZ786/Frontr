package com.frontr.app.navigation

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.graphics.drawable.IconCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.MainActivity
import com.frontr.app.R
import com.frontr.app.core.link.openUrl
import com.frontr.app.core.model.Post
import com.frontr.app.feature.feed.getInfo
import com.frontr.app.sync.NewPostNotifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Point 96: every intent sent to MainActivity by name, by Frontr (a pinned community, the two notifications, the launch
 * intent of the saving notice and of the update's) and by a sister reader (openUrl), matches one of its filters, which
 * enforceIntentFilter asks of an intent coming from another app. Matched by Android's own IntentFilter.match over the
 * filters Robolectric reads from the merged manifest. The intents are built by the app's code, as CommunityShortcutTest does:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/feature/feed/CommunityShortcutTest.kt#CommunityShortcutTest
 * not ported: theIntentIsAnExplicitViewOfTheCommunitysAddress, itsIdAndLabelAreTheCommunitys, pinnedWhereTheLauncherCan,
 * nothingIsAskedWhereTheLauncherCannot, aCommunityWithoutIconWearsTheAppsMark
 * (in app/src/test/java/com/frontr/app/feature/feed/CommunityShortcutTest.kt#CommunityShortcutTest)
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [36])
class IntentFiltersTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val icon get() = IconCompat.createWithResource(context, R.mipmap.ic_launcher)

    // Safer Intents matches no filter for an intent with no action, where IntentFilter.match alone lets one through:
    // https://developer.android.com/about/versions/16/features#safer-intents
    private fun matches(intent: Intent): Boolean = intent.action != null &&
        shadowOf(context.packageManager).getIntentFiltersForActivity(ComponentName(context, MainActivity::class.java))
            .any { it.match(context.contentResolver, intent, true, "IntentFiltersTest") >= 0 }

    private val post = Post(
        id = "t3_1abcde", authorHandle = "android", authorName = "r/Android", text = "Android 17 beta 2 is out",
        publishedAtMillis = 1, permalink = "https://www.reddit.com/r/Android/comments/1abcde/x/"
    )

    // The intents behind the notifications in the shade, the post's (tagged) then the summary's.
    private fun notified(summary: Boolean): Intent {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NewPostNotifier(context).show(listOf(post))
        val shown = context.getSystemService(NotificationManager::class.java).activeNotifications
        val notification = shown.single { (it.tag == null) == summary }.notification
        return shadowOf(notification.contentIntent).savedIntent
    }

    @Test
    fun aPinnedCommunity() = assertTrue(matches(getInfo(context, "Android", icon).intent))

    @Test
    fun aNewPostsNotification() {
        val intent = notified(summary = false)
        assertEquals(post.permalink, intent.dataString)
        assertTrue(matches(intent))
    }

    @Test
    fun theSummaryNotification() {
        val intent = notified(summary = true)
        assertEquals(Intent.ACTION_MAIN, intent.action)
        assertTrue(matches(intent))
    }

    // MediaSavingNotice and UpdatedReceiver open the app with it.
    @Test
    fun theLaunchIntent() =
        assertTrue(matches(context.packageManager.getLaunchIntentForPackage(context.packageName)!!))

    @Test
    fun aSisterReadersLink() = listOf(
        "https://www.reddit.com/r/Android/", "https://reddit.com/r/Android/comments/1abcde/x/",
        "https://old.reddit.com/r/Android/", "https://redd.it/1abcde"
    ).forEach { assertTrue(it, matches(openUrl(it, context.packageName))) }

    // The activities Android's package manager gives for a link sent to Frontr, as a sister reader sends it.
    private fun resolved(url: String): List<String> =
        context.packageManager.queryIntentActivities(openUrl(url, context.packageName), PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.name }

    // Any subdomain, as OurReaders hands them over: a leading * in the filter's host.
    // https://developer.android.com/guide/topics/manifest/data-element#host
    @Test
    fun everyRedditSubdomainResolvesToFrontrAndNoLookalike() {
        listOf(
            "https://np.reddit.com/r/Android/comments/x/", "https://fr.reddit.com/r/Android",
            "https://www.reddit.com/r/Android/", "https://reddit.com/r/Android/", "https://redd.it/1abcde"
        ).forEach { assertEquals(it, listOf(MainActivity::class.java.name), resolved(it)) }
        listOf("https://reddit.com.example.org/", "https://notreddit.com/r/Android/")
            .forEach { assertEquals(it, emptyList<String>(), resolved(it)) }
    }

    @Test
    fun aSharedLink() = assertTrue(
        matches(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, post.permalink))
    )

    // The control: what the flag refuses is refused here too.
    @Test
    fun anIntentNoFilterDeclaresDoesNotMatch() {
        assertFalse(matches(Intent(context, MainActivity::class.java)))
        assertFalse(matches(openUrl("https://example.com/", context.packageName)))
    }
}
