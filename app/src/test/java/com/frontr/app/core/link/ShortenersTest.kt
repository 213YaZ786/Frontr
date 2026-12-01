package com.frontr.app.core.link

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shorteners over an inline list, in the shape of PeterDaveHello's file, and over the list shipped in the assets.
 * Ported from PublicSuffixTest (its inline list and its read of the shipped asset):
 * https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/test/java/com/frontr/app/core/link/PublicSuffixTest.kt#PublicSuffixTest
 */
class ShortenersTest {

    private val domains = Shorteners.parse("# a comment\n\nt.co\nBit.ly\n  goo.gl  \n")

    @Test
    fun `a listed domain and its subdomains are shorteners`() {
        assertTrue(Shorteners.isShortener("t.co", domains))
        assertTrue(Shorteners.isShortener("www.t.co", domains))
        assertTrue(Shorteners.isShortener("T.CO.", domains))
        assertTrue(Shorteners.isShortener("bit.ly", domains))
        assertTrue(Shorteners.isShortener("goo.gl", domains))
    }

    @Test
    fun `a look-alike or a longer name is not`() {
        assertFalse(Shorteners.isShortener("evil-t.co", domains))
        assertFalse(Shorteners.isShortener("t.co.example.com", domains))
        assertFalse(Shorteners.isShortener("co", domains))
        assertFalse(Shorteners.isShortener("", domains))
        assertFalse(Shorteners.isShortener("t.co", null))
    }

    @Test
    fun `the shipped list holds t co and bit ly, and no comment`() {
        val shipped = Shorteners.parse(
            listOf("src/main/assets/links/url_shorteners.txt", "app/src/main/assets/links/url_shorteners.txt")
                .map(::File).first { it.exists() }.readText()
        )
        assertTrue(Shorteners.isShortener("t.co", shipped))
        assertTrue(Shorteners.isShortener("bit.ly", shipped))
        assertFalse(Shorteners.isShortener("www.example.com", shipped))
        assertTrue(shipped.none { it.startsWith("#") })
    }
}
