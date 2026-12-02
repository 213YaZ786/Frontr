package com.frontr.app.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The blur two stacked dialogs share, tested as androidx tests the PoolingContainer holder it copies: each listener added
 * under its own key, one removed, the others still called (multipleListenersTest), a removed one no longer counted
 * (listenerRemoved_notCalled). Plain JVM: the holder holds no View.
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/customview/customview-poolingcontainer/src/androidTest/kotlin/androidx/customview/poolingcontainer/PoolingContainerTest.kt#PoolingContainerTest
 * not ported: complexHierarchy_listenersCalled_isWithinPoolingContainerWorks (no view tree: one decorView per activity), isPoolingContainerTest (no flag), isWithinPoolingContainerTest (no parent walk), listenerRemovedInCallback (nothing calls back)
 */
class BlurBehindHolderTest {
    private val outer = Any()
    private val inner = Any()

    @Test
    fun listenerIsCalledExactlyOnce() {
        val holder = BlurBehindHolder()
        holder.addRadius(outer, 16f)
        holder.addRadius(outer, 8f)
        assertEquals(8f, holder.radius(), 0f)
        holder.removeRadius(outer)
        assertTrue(holder.isEmpty())
    }

    @Test
    fun listenerRemoved_notCalled() {
        val holder = BlurBehindHolder()
        holder.addRadius(outer, 16f)
        holder.removeRadius(outer)
        assertEquals(0f, holder.radius(), 0f)
        assertTrue(holder.isEmpty())
    }

    @Test
    fun multipleListenersTest() {
        val holder = BlurBehindHolder()
        holder.addRadius(outer, 16f)
        holder.addRadius(inner, 24f)
        assertEquals(24f, holder.radius(), 0f)

        holder.addRadius(inner, 0f)
        assertEquals(16f, holder.radius(), 0f)

        holder.removeRadius(inner)
        assertEquals(16f, holder.radius(), 0f)

        holder.removeRadius(outer)
        assertEquals(0f, holder.radius(), 0f)
        assertTrue(holder.isEmpty())
    }
}
