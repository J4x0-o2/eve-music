package com.evemusic.app.glow.domain

import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.Section
import com.evemusic.app.analysis.domain.SectionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlowTest {

    /** 40 s at 100 ms windows: calm 0-10 s, build-up 10-20 s, drop 20-30 s, breakdown 30-40 s. */
    private val map = EnergyMap(
        windowMs = 100,
        levels = FloatArray(400) { i ->
            when {
                i < 100 -> 0.3f
                i < 200 -> 0.3f + 0.3f * (i - 100) / 100f
                i < 300 -> 0.7f
                else -> 0.1f
            }
        },
        sections = listOf(
            Section(0, 10_000, SectionKind.CALM),
            Section(10_000, 20_000, SectionKind.BUILD_UP),
            Section(20_000, 30_000, SectionKind.DROP),
            Section(30_000, 40_000, SectionKind.BREAKDOWN),
        ),
    )

    @Test
    fun `glow builds up in anticipation of the drop`() {
        val start = glowTarget(map, 10_500, pulse = 0f)
        val end = glowTarget(map, 19_800, pulse = 0f)
        assertTrue("start $start, end $end", end > start + 0.3f)
    }

    @Test
    fun `glow bursts to full at the drop`() {
        assertTrue(glowTarget(map, 20_000, pulse = 0f) >= 0.98f)
    }

    @Test
    fun `the glow stays high through the whole drop`() {
        assertTrue(glowTarget(map, 24_000, pulse = 0f) >= 0.9f)
        assertTrue(glowTarget(map, 29_800, pulse = 0f) >= 0.9f)
        assertTrue(glowTarget(map, 31_000, pulse = 0f) < 0.5f)
    }

    @Test
    fun `breakdowns glow softer than their energy`() {
        assertTrue(glowTarget(map, 35_000, pulse = 0f) < 0.1f)
    }

    @Test
    fun `beat pulse adds to the glow without exceeding full`() {
        val calm = glowTarget(map, 5_000, pulse = 0f)
        val onBeat = glowTarget(map, 5_000, pulse = 1f)
        assertTrue(onBeat > calm + 0.05f)
        assertTrue(glowTarget(map, 20_000, pulse = 1f) <= 1f)
    }

    @Test
    fun `without an energy map the glow follows the live pulse only`() {
        val rest = glowTarget(null, 5_000, pulse = 0f)
        val hit = glowTarget(null, 5_000, pulse = 1f)
        assertTrue(hit > rest + 0.3f)
    }

    @Test
    fun `smoother rises faster than it falls`() {
        val up = GlowSmoother().apply { step(1f, 0.05f) }.value
        val down = GlowSmoother(initial = 1f).apply { step(0f, 0.05f) }.value
        assertTrue("rise $up vs fall ${1f - down}", up > 1f - down)
    }

    @Test
    fun `intensity color runs from cool blue through violet and pink to white-hot`() {
        assertEquals(0xFF2A4BFF.toInt(), heatColor(0f))
        assertEquals(0xFF8A3DFF.toInt(), heatColor(0.4f))
        assertEquals(0xFFFF3D6E.toInt(), heatColor(0.7f))
        assertEquals(0xFFFFB03A.toInt(), heatColor(0.88f))
        assertEquals(0xFFFFF4E0.toInt(), heatColor(1f))
    }

    @Test
    fun `intensity color blends between stops`() {
        val mid = heatColor(0.2f)
        val red = (mid shr 16) and 0xFF
        assertTrue("red was $red", kotlin.math.abs(red - (0x2A + 0x8A) / 2) <= 1)
    }
}
