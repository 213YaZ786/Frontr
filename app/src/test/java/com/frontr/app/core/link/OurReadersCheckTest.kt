package com.frontr.app.core.link

import android.content.Context
import android.content.Intent
import android.content.pm.Signature
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.frontr.app.core.link.SignedPackages.OTHER
import com.frontr.app.core.link.SignedPackages.OURS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * OurReaders' certificate check and the intents the link sheet sends, on Robolectric's package manager: a reader
 * signed with our certificate, with another, with two signers, missing, a debug sister in a release and in a debug
 * build; the reader's VIEW intent and Store's App details intent. The cases follow androidx's hasSignatures contract
 * (exact match, a missing package fails):
 * https://github.com/androidx/androidx/blob/androidx-main/core/core/src/main/java/androidx/core/content/pm/PackageInfoCompat.java#hasSignatures
 * and the packages are installed as Robolectric's own tests install them (SignedPackages).
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], shadows = [SigningPackageManager::class])
class OurReadersCheckTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    // Yiḍ as the table holds it, with the digest of the test's own signer in place of the real one.
    private val yid = OurReaders.Reader("Yiḍ", "com.yid.app", setOf("bsky.app"), SignedPackages.digest(OURS))

    @Test
    fun `a reader signed with our certificate is ours`() {
        SignedPackages.install("com.yid.app", OURS)
        assertEquals("com.yid.app", OurReaders.installedPackage(context, yid, debug = false))
    }

    @Test
    fun `a reader signed by another is not`() {
        SignedPackages.install("com.yid.app", OTHER)
        assertNull(OurReaders.installedPackage(context, yid, debug = false))
        assertNull(OurReaders.installedPackage(context, yid, debug = true))
    }

    @Test
    fun `a second signer beside ours is refused, the match is exact`() {
        SignedPackages.install("com.yid.app", OURS, OTHER)
        assertNull(OurReaders.installedPackage(context, yid, debug = false))
    }

    @Test
    fun `a reader not installed is nobody`() {
        assertNull(OurReaders.installedPackage(context, yid, debug = false))
        assertNull(OurReaders.installedPackage(context, yid, debug = true))
    }

    @Test
    fun `the real table refuses a package with the right name and another signer`() {
        SignedPackages.install("com.yid.app", OURS)
        val real = OurReaders.readers.first { it.packageName == "com.yid.app" }
        assertNull(OurReaders.installedPackage(context, real, debug = false))
    }

    @Test
    fun `a debug sister counts in a debug build only`() {
        SignedPackages.signThisApp(context, OTHER)
        SignedPackages.install("com.yid.app.debug", OTHER)
        assertNull(OurReaders.installedPackage(context, yid, debug = false))
        assertEquals("com.yid.app.debug", OurReaders.installedPackage(context, yid, debug = true))
    }

    @Test
    fun `a debug sister signed otherwise than this app is refused`() {
        SignedPackages.signThisApp(context, OTHER)
        SignedPackages.install("com.yid.app.debug", Signature(byteArrayOf(7, 7, 7)))
        assertNull(OurReaders.installedPackage(context, yid, debug = true))
    }

    @Test
    fun `the release package is preferred to the debug one`() {
        SignedPackages.signThisApp(context, OTHER)
        SignedPackages.install("com.yid.app", OURS)
        SignedPackages.install("com.yid.app.debug", OTHER)
        assertEquals("com.yid.app", OurReaders.installedPackage(context, yid, debug = true))
    }

    @Test
    fun `the app showing the sheet is never offered itself`() {
        val frontr = OurReaders.readers.first { it.packageName == "com.frontr.app" }
        assertTrue(OurReaders.isThisApp(context, frontr))
        assertFalse(OurReaders.isThisApp(context, yid))
    }

    @Test
    fun `the reader's intent is an explicit VIEW of the https link and nothing else`() {
        val intent = openUrl("https://bsky.app/profile/someone.bsky.social", "com.yid.app")
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("com.yid.app", intent.`package`)
        assertEquals(Uri.parse("https://bsky.app/profile/someone.bsky.social"), intent.data)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, intent.flags)
        assertNull(intent.extras)
        assertNull(intent.component)
        assertNull(intent.categories)
        assertNull(intent.type)
        assertNull(intent.clipData)
    }

    @Test
    fun `Store's page is App details sent to Store alone`() {
        SignedPackages.signThisApp(context, OTHER)
        SignedPackages.install("com.yaz.store.debug", OTHER)
        SignedPackages.grantDoor("com.yaz.store.debug")
        val intent = OurReaders.storePage(context, "com.yid.app")!!
        assertEquals(Intent.ACTION_SHOW_APP_INFO, intent.action)
        assertEquals("com.yaz.store.debug", intent.`package`)
        assertEquals("com.yid.app", intent.getStringExtra(Intent.EXTRA_PACKAGE_NAME))
        assertEquals(1, intent.extras!!.size())
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, intent.flags)
        assertNull(intent.data)
        assertNull(intent.component)
    }

    @Test
    fun `no Store, no page`() {
        assertNull(OurReaders.storePage(context, "com.yid.app"))
    }

    @Test
    fun `a Store signed by another is no Store`() {
        SignedPackages.signThisApp(context, OURS)
        SignedPackages.install("com.yaz.store", OTHER)
        SignedPackages.install("com.yaz.store.debug", OTHER)
        SignedPackages.grantDoor("com.yaz.store")
        SignedPackages.grantDoor("com.yaz.store.debug")
        assertNull(OurReaders.storePage(context, "com.yid.app"))
    }

    @Test
    fun `a Store without its door granted is no Store, as StoreLink rules`() {
        SignedPackages.signThisApp(context, OTHER)
        SignedPackages.install("com.yaz.store.debug", OTHER)
        assertNull(OurReaders.storePage(context, "com.yid.app"))
    }
}
