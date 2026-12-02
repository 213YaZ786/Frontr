package com.frontr.app.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Search's marks (point 55): the ranges that carry the style, read from the AnnotatedString's spanStyles as androidx's
 * AnnotatedStringTest reads them
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-text/src/androidInstrumentedTest/kotlin/androidx/compose/ui/text/AnnotatedStringTest.kt
 */
class MarkedTextTest {

    private val style = SpanStyle(color = Color.Red)

    private fun marks(text: String, typed: String) =
        annotatedStringWithStyle(text, typed, style).spanStyles.map { it.start to it.end }

    @Test
    fun `several words are each marked`() {
        assertEquals(listOf(0 to 7, 15 to 18), marks("Android is the new OS", "new android"))
    }

    @Test
    fun `case never matters`() {
        assertEquals(listOf(0 to 7), marks("ANDROID is here", "aNdRoId"))
    }

    @Test
    fun `a word inside another is marked inside it`() {
        assertEquals(listOf(5 to 8), marks("Open droid", "dro"))
        assertEquals(listOf(0 to 7), marks("Android", "android droid"))
    }

    @Test
    fun `two words that overlap make one mark`() {
        assertEquals(listOf(0 to 7), marks("Android", "andr roid"))
    }

    @Test
    fun `nothing typed marks nothing`() {
        assertEquals(emptyList<Pair<Int, Int>>(), marks("Android", ""))
        assertEquals(emptyList<Pair<Int, Int>>(), marks("Android", "   "))
    }

    @Test
    fun `a word that is not there marks nothing and the text is whole`() {
        val text = "Android"
        val marked = annotatedStringWithStyle(text, "zzz", style)
        assertEquals(emptyList<Pair<Int, Int>>(), marked.spanStyles.map { it.start to it.end })
        assertEquals(text, marked.text)
    }
}
