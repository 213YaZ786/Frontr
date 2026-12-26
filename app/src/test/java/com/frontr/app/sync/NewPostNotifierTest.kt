package com.frontr.app.sync

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.frontr.app.core.model.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The summary names the community of a post an earlier check left in the shade, as it names the new ones. The shade is
 * Robolectric's, its notifications read back by tag and id:
 * https://raw.githubusercontent.com/robolectric/robolectric/master/robolectric/src/test/java/org/robolectric/shadows/ShadowNotificationManagerTest.java#testGetActiveNotifications
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class NewPostNotifierTest {

    private lateinit var notificationManager: NotificationManager
    private lateinit var notifier: NewPostNotifier

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notifier = NewPostNotifier(context)
    }

    private fun post(id: String, where: String, title: String, minutes: Int, author: String? = "pixelfan") = Post(
        id = "t3_$id",
        authorHandle = where.lowercase().removePrefix("r/"),
        authorName = where,
        relatedHandle = author,
        text = title,
        publishedAtMillis = 1_700_000_000_000L + minutes * 60_000L,
        permalink = "https://www.reddit.com/$where/comments/$id/"
    )

    private fun summary(): Notification = shadowOf(notificationManager).getNotification(null, 1)

    private fun from(): String = summary().extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private fun lines(): List<String> = summary().extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)!!.map { it.toString() }

    // https://raw.githubusercontent.com/robolectric/robolectric/master/robolectric/src/test/java/org/robolectric/shadows/ShadowNotificationManagerTest.java#testGetActiveNotifications
    @Test
    fun testActiveNotificationsKeepTheirCommunity() {
        notifier.show(listOf(post("a", "r/Android", "Android 17 beta 2 is out", 0)))
        assertEquals("From r/Android", from())

        notifier.show(listOf(post("b", "r/books", "Week 50: what are you reading?", 1)))
        assertTrue(notificationManager.activeNotifications.any { it.tag == "t3_a" })
        assertEquals("From r/books and r/Android", from())
        assertEquals(listOf("r/books  Week 50: what are you reading?", "r/Android  Android 17 beta 2 is out"), lines())

        // The same community again is said once; a user's own page is u/name, with or without an author.
        notifier.show(listOf(post("c", "r/Android", "Pixel update", 2)))
        assertEquals("From r/Android and r/books", from())
        notifier.show(listOf(post("d", "u/noura_writes", "Notes", 3, author = null)))
        notifier.show(listOf(post("e", "u/noura_writes", "More notes", 4, author = "noura_writes")))
        assertEquals("From u/noura_writes, r/Android and 1 more", from())
    }
}
