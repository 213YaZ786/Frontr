package com.frontr.app.core.link

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

/**
 * Point 99: the manifests' queries name Language, whose activity translates a post (Android 11's package visibility
 * hides a package the app does not declare, so Translate would never show), every other reader of OurReaders' table and
 * Store, each debug build in the debug manifest, and nothing else. The source manifests are read from disk.
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/core/link/OurReadersQueriesTest.kt#OurReadersQueriesTest
 * not ported: permissions (in app/src/test/java/com/frontr/app/navigation/MergedManifestTest.kt#MergedManifestTest)
 */
class OurReadersQueriesTest {

    private fun manifest(sourceSet: String): File =
        listOf("src/$sourceSet/AndroidManifest.xml", "app/src/$sourceSet/AndroidManifest.xml").map(::File).first { it.exists() }

    private fun queriedPackages(sourceSet: String): Set<String> {
        val manifestDocument = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(manifest(sourceSet))
        val queryNodes = manifestDocument.getElementsByTagName("queries")
        return buildSet {
            for (q in 0 until queryNodes.length) {
                val packages = (queryNodes.item(q) as Element).getElementsByTagName("package")
                for (p in 0 until packages.length) add((packages.item(p) as Element).getAttributeNS(ANDROID, "name"))
            }
        }
    }

    // Translate, in a post's and a comment's long press.
    private val language = ProcessTextIntentActionsHandler.language.packageName

    private val others = OurReaders.readers.map { it.packageName }.filter { it != "com.frontr.app" }

    @Test
    fun `the release manifest sees Store, Language and the three other readers`() {
        assertEquals(setOf("com.yid.app", "com.linkedout.app", "com.mtga.app"), others.toSet())
        assertEquals((others + "com.yaz.store" + language).toSet(), queriedPackages("main"))
    }

    @Test
    fun `the debug manifest sees their debug builds`() {
        assertEquals((others.map { "$it.debug" } + "com.yaz.store.debug" + "$language.debug").toSet(), queriedPackages("debug"))
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
    }
}
