package com.evemusic.app.glow.domain

import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.Section
import com.evemusic.app.analysis.domain.SectionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DropLightTest {

    /** Calm 0-10 s, build-up 10-20 s, drop 20-30 s, breakdown 30-40 s. */
    private val map = EnergyMap(
        windowMs = 100,
        levels = FloatArray(400) { 0.5f },
        sections = listOf(
            Section(0, 10_000, SectionKind.CALM),
            Section(10_000, 20_000, SectionKind.BUILD_UP),
            Section(20_000, 30_000, SectionKind.DROP),
            Section(30_000, 40_000, SectionKind.BREAKDOWN),
        ),
    )

    @Test
    fun `no beams or flash before the drop, not even at the end of the build-up`() {
        for (ms in listOf(5_000L, 15_000L, 19_990L)) {
            assertEquals(DropLight.Off, dropLight(map, ms, pulse = 1f))
        }
    }

    @Test
    fun `beams are full the moment the drop starts`() {
        val light = dropLight(map, 20_000, pulse = 0f)
        assertEquals(1f, light.beams, 1e-3f)
        assertEquals(1f, light.flash, 1e-3f)
    }

    @Test
    fun `beams stay on through the drop and pulse with the beat`() {
        val offBeat = dropLight(map, 27_000, pulse = 0f).beams
        val onBeat = dropLight(map, 27_000, pulse = 1f).beams
        assertTrue("off beat $offBeat", offBeat >= 0.5f)
        assertTrue("on beat $onBeat vs $offBeat", onBeat > offBeat + 0.15f)
    }

    @Test
    fun `the screen stays at full brightness through the whole drop`() {
        assertEquals(1f, dropLight(map, 24_000, pulse = 0f).flash, 1e-6f)
        assertEquals(1f, dropLight(map, 29_900, pulse = 0f).flash, 1e-6f)
        assertEquals(1f, dropLight(longDrop, 60_000, pulse = 0f).flash, 1e-6f)
        assertEquals(0f, dropLight(map, 30_100, pulse = 0f).flash, 1e-6f)
    }

    @Test
    fun `kicks flash the screen through the whole drop, also after the beams are gone`() {
        assertEquals(0.9f, dropLight(longDrop, 50_000, pulse = 0.9f).peak, 1e-6f)
        assertEquals(0f, dropLight(longDrop, 50_000, pulse = 0.9f).beams, 1e-6f)
        assertEquals(0f, dropLight(map, 15_000, pulse = 0.9f).peak, 1e-6f)
    }

    @Test
    fun `everything is off after the drop and without an analysis`() {
        assertEquals(DropLight.Off, dropLight(map, 31_000, pulse = 1f))
        assertEquals(DropLight.Off, dropLight(null, 25_000, pulse = 1f))
    }

    /** A 60 s drop from 10 s, to check the beams' time limit. */
    private val longDrop = EnergyMap(
        windowMs = 100,
        levels = FloatArray(800) { 0.8f },
        sections = listOf(Section(0, 10_000, SectionKind.BUILD_UP), Section(10_000, 70_000, SectionKind.DROP), Section(70_000, 80_000, SectionKind.CALM)),
    )

    @Test
    fun `beams last at most 15 seconds after the drop starts`() {
        assertTrue(dropLight(longDrop, 23_000, pulse = 0f).beams >= 0.5f)
        assertEquals(0f, dropLight(longDrop, 25_500, pulse = 1f).beams, 1e-6f)
        assertEquals(0f, dropLight(longDrop, 50_000, pulse = 1f).beams, 1e-6f)
    }

    @Test
    fun `beams fade out over the last second instead of cutting off`() {
        val fading = dropLight(longDrop, 24_500, pulse = 0f).beams
        assertTrue("fading $fading", fading > 0.05f && fading < 0.5f)
    }

    @Test
    fun `the drop opens with a short strobe`() {
        val start = (0L..440L step 10).map { dropLight(map, 20_000 + it, pulse = 0f).strobe }
        assertTrue("on at some point", start.any { it })
        assertTrue("off at some point", start.any { !it })
        assertEquals(false, dropLight(map, 20_600, pulse = 0f).strobe)
        assertEquals(false, dropLight(map, 19_900, pulse = 0f).strobe)
    }
}
