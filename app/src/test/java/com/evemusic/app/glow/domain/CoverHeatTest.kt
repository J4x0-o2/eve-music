package com.evemusic.app.glow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class CoverHeatTest {

    private val teal = 0xFF1E7F86.toInt()
    private val coral = 0xFFE0705A.toInt()
    private val grey = 0xFF6E6E6E.toInt()
    private val lightGrey = 0xFFB4B4B4.toInt()

    @Test
    fun `calm parts stay very close to the cover`() {
        assertTrue(distance(coverHeatColor(0f, teal, coral), teal) < 10f)
        assertTrue(distance(coverHeatColor(0.2f, teal, coral), teal) < 40f)
    }

    @Test
    fun `the color moves further from the cover as intensity rises`() {
        val steps = listOf(0f, 0.3f, 0.6f, 0.9f).map { distance(coverHeatColor(it, teal, coral), teal) }
        assertEquals(steps.sorted(), steps)
        assertTrue("change at the peak ${steps.last()}", steps.last() > 120f)
    }

    @Test
    fun `build-ups lean toward the cover's contrasting color`() {
        val mid = coverHeatColor(0.7f, teal, coral)
        assertTrue(distance(mid, coral) < distance(teal, coral))
    }

    @Test
    fun `the peak of a drop is near white`() {
        val peak = coverHeatColor(1f, teal, coral)
        assertTrue(channels(peak).all { it > 170 })
    }

    @Test
    fun `grey covers stay grey instead of getting invented colors`() {
        for (x in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
            val c = channels(coverHeatColor(x, grey, lightGrey))
            assertTrue("at $x: $c", c.max() - c.min() <= 6)
        }
    }

    private fun channels(argb: Int) = listOf((argb shr 16) and 0xFF, (argb shr 8) and 0xFF, argb and 0xFF)

    private fun distance(a: Int, b: Int): Float {
        val (ar, ag, ab) = channels(a)
        val (br, bg, bb) = channels(b)
        return sqrt(((ar - br) * (ar - br) + (ag - bg) * (ag - bg) + (ab - bb) * (ab - bb)).toFloat())
    }
}
