package com.evemusic.app.glow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class ReactiveEdgeTest {

    private val outline = RoundedRectOutline(halfWidth = 100f, halfHeight = 100f, corner = 20f, pointsPerQuarter = 40)

    private fun roundedRectDistance(x: Float, y: Float): Float {
        val qx = abs(x) - 100f + 20f
        val qy = abs(y) - 100f + 20f
        return hypot(max(qx, 0f), max(qy, 0f)) + min(max(qx, qy), 0f) - 20f
    }

    @Test
    fun `outline points lie on the cover edge`() {
        for (i in 0 until outline.size) {
            assertEquals("point $i", 0f, roundedRectDistance(outline.x[i], outline.y[i]), 0.01f)
        }
    }

    @Test
    fun `outline normals point outward with unit length`() {
        for (i in 0 until outline.size) {
            assertEquals(1f, hypot(outline.nx[i], outline.ny[i]), 0.001f)
            assertTrue(outline.x[i] * outline.nx[i] + outline.y[i] * outline.ny[i] > 0f)
        }
    }

    @Test
    fun `outline is mirrored left-right and top-bottom`() {
        val points = (0 until outline.size).map { round(outline.x[it]) to round(outline.y[it]) }.toSet()
        points.forEach { (x, y) ->
            assertTrue("($x, $y)", (-x + 0f to y) in points)
            assertTrue("($x, $y)", (x to -y + 0f) in points)
        }
    }

    @Test
    fun `sides map to the lows and top and bottom to the highs`() {
        val side = (0 until outline.size).minBy { abs(outline.y[it]) + abs(outline.x[it] - 100f) }
        val top = (0 until outline.size).minBy { abs(outline.x[it]) + abs(outline.y[it] + 100f) }
        assertEquals(0f, outline.t[side], 0.001f)
        assertEquals(1f, outline.t[top], 0.001f)
    }

    @Test
    fun `band level is read along the edge, lows first`() {
        val bands = floatArrayOf(1f, 0.5f, 0f)
        assertEquals(1f, bandLevelAt(bands, 0f), 0.001f)
        assertEquals(0.75f, bandLevelAt(bands, 0.25f), 0.001f)
        assertEquals(0f, bandLevelAt(bands, 1f), 0.001f)
        assertEquals(0f, bandLevelAt(FloatArray(0), 0.5f), 0f)
    }

    @Test
    fun `needles grow with the band level and the intensity`() {
        val quiet = needleLength(level = 0.2f, intensity = 0.3f, index = 0, maxSpike = 100f)
        val loud = needleLength(level = 1f, intensity = 0.3f, index = 0, maxSpike = 100f)
        val drop = needleLength(level = 1f, intensity = 1f, index = 0, maxSpike = 100f)
        assertTrue("$quiet < $loud < $drop", quiet < loud && loud < drop)
        assertTrue(drop <= 100f)
    }

    @Test
    fun `a silent band leaves its needles almost flat on the edge`() {
        assertTrue(needleLength(level = 0f, intensity = 1f, index = 0, maxSpike = 100f) <= 5f)
    }

    @Test
    fun `neighbouring needles reach different heights`() {
        val heights = (0 until 6).map { needleLength(level = 1f, intensity = 1f, index = it, maxSpike = 100f) }
        assertTrue(heights.toString(), heights.distinct().size > 3)
    }

    @Test
    fun `eq bars grow with the band level and the intensity and stay within reach`() {
        val quiet = barLength(level = 0.2f, intensity = 0.3f, maxSpike = 100f)
        val loud = barLength(level = 1f, intensity = 0.3f, maxSpike = 100f)
        val drop = barLength(level = 1f, intensity = 1f, maxSpike = 100f)
        assertTrue("$quiet < $loud < $drop", quiet < loud && loud < drop)
        assertTrue(drop <= 100f)
        assertTrue(barLength(level = 0f, intensity = 0f, maxSpike = 100f) > 0f)
    }

    @Test
    fun `edge colors take two distinct hues from the cover`() {
        val pink = 0xFFE91E63.toInt()
        val lilac = 0xFF9C6ADE.toInt()
        val pinkish = 0xFFF0407A.toInt()
        val colors = pickEdgeColors(listOf(pink, pinkish, lilac))!!
        assertEquals(pink, colors.first)
        assertEquals(lilac, colors.second)
    }

    @Test
    fun `a single-color cover still gets a lighter second color`() {
        val pink = 0xFFE91E63.toInt()
        val colors = pickEdgeColors(listOf(pink))!!
        assertEquals(pink, colors.first)
        assertNotEquals(pink, colors.second)
    }

    @Test
    fun `no cover colors means no edge colors`() {
        assertEquals(null, pickEdgeColors(emptyList()))
    }

    private fun round(v: Float) = (v * 100).toInt() / 100f + 0f // folds -0 into 0
}
