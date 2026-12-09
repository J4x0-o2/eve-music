package com.evemusic.app.analysis.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class EnergyAnalysisTest {

    private val windowMs = 50

    /** RMS amplitudes shaped like the test tracks: intro, build-up, drop, breakdown, outro. */
    private fun electronicTrack(): FloatArray {
        val seconds = 64
        return FloatArray(seconds * 1000 / windowMs) { i ->
            val t = i * windowMs / 1000f
            when {
                t < 8 -> 0.15f
                t < 24 -> 0.15f + 0.5f * ((t - 8) / 16f).let { it * it }
                t < 40 -> 1f
                t < 48 -> 0.1f
                else -> 0.6f
            }
        }
    }

    private fun List<Section>.single(kind: SectionKind): Section {
        val matches = filter { it.kind == kind }
        assertEquals("expected exactly one $kind in $this", 1, matches.size)
        return matches.first()
    }

    private fun assertNear(expectedMs: Long, actualMs: Long, toleranceMs: Long) =
        assertTrue("expected ${expectedMs}ms ± $toleranceMs, was ${actualMs}ms", abs(expectedMs - actualMs) <= toleranceMs)

    @Test
    fun `detects the drop where the energy bursts`() {
        val drop = buildEnergyMap(electronicTrack(), windowMs).sections.single(SectionKind.DROP)
        assertNear(24_000, drop.startMs, 1_000)
        assertNear(40_000, drop.endMs, 1_500)
    }

    @Test
    fun `detects the build-up that leads into the drop`() {
        val buildUp = buildEnergyMap(electronicTrack(), windowMs).sections.single(SectionKind.BUILD_UP)
        assertNear(8_000, buildUp.startMs, 2_500)
        assertNear(24_000, buildUp.endMs, 1_000)
    }

    @Test
    fun `detects the breakdown after the drop`() {
        val breakdown = buildEnergyMap(electronicTrack(), windowMs).sections.single(SectionKind.BREAKDOWN)
        assertNear(40_000, breakdown.startMs, 1_500)
        assertNear(48_000, breakdown.endMs, 1_500)
    }

    @Test
    fun `sections cover the whole song in order without gaps`() {
        val map = buildEnergyMap(electronicTrack(), windowMs)
        assertEquals(0L, map.sections.first().startMs)
        assertEquals(map.durationMs, map.sections.last().endMs)
        map.sections.zipWithNext().forEach { (a, b) -> assertEquals(a.endMs, b.startMs) }
    }

    /** Same structure, but every beat is a decaying kick, like real dance music. */
    private fun electronicTrackWithKicks(): FloatArray {
        val beatSeconds = 60f / 128f
        return electronicTrack().mapIndexed { i, level ->
            val t = i * windowMs / 1000f
            val phase = (t % beatSeconds)
            level * (0.25f + 0.75f * kotlin.math.exp(-12f * phase))
        }.toFloatArray()
    }

    @Test
    fun `finds build-up, drop and breakdown when every beat is a kick`() {
        val sections = buildEnergyMap(electronicTrackWithKicks(), windowMs).sections
        val drop = sections.single(SectionKind.DROP)
        assertNear(24_000, drop.startMs, 1_000)
        assertNear(40_000, drop.endMs, 1_500)
        assertNear(24_000, sections.single(SectionKind.BUILD_UP).endMs, 1_000)
        assertNear(40_000, sections.single(SectionKind.BREAKDOWN).startMs, 1_500)
    }

    @Test
    fun `the drop of a kick-driven song reaches the top of the scale`() {
        val map = buildEnergyMap(electronicTrackWithKicks(), windowMs)
        assertTrue("drop level was ${map.levelAt(32_000)}", map.levelAt(32_000) > 0.85f)
    }

    @Test
    fun `a song with constant loudness has no drop`() {
        val map = buildEnergyMap(FloatArray(1200) { 0.8f }, windowMs)
        assertTrue(map.sections.none { it.kind == SectionKind.DROP })
    }

    @Test
    fun `silence produces zero energy and no drop`() {
        val map = buildEnergyMap(FloatArray(400), windowMs)
        assertTrue(map.levels.all { it == 0f })
        assertTrue(map.sections.none { it.kind == SectionKind.DROP })
    }

    @Test
    fun `levels are normalized to 0 to 1 with the drop near the top`() {
        val map = buildEnergyMap(electronicTrack(), windowMs)
        assertTrue(map.levels.all { it in 0f..1f })
        assertTrue(map.levelAt(32_000) > 0.9f)
        assertTrue(map.levelAt(44_000) < 0.2f)
    }

    @Test
    fun `levelAt interpolates between windows and clamps outside the song`() {
        val map = EnergyMap(windowMs = 100, levels = floatArrayOf(0f, 1f))
        assertEquals(0.5f, map.levelAt(50), 0.001f)
        assertEquals(0f, map.levelAt(-10), 0.001f)
        assertEquals(1f, map.levelAt(10_000), 0.001f)
    }

    @Test
    fun `rms accumulator measures each window of samples`() {
        val sampleRate = 1000
        val acc = RmsAccumulator(sampleRate = sampleRate, windowMs = 100)
        val sine = FloatArray(1000) { 0.5f * sin(2 * PI * 50 * it / sampleRate).toFloat() }
        acc.add(sine, sine.size)
        val rms = acc.finish()
        assertEquals(10, rms.size)
        rms.forEach { assertEquals(0.5f / sqrt(2f), it, 0.01f) }
    }

    @Test
    fun `energy map survives a serialization round trip`() {
        val map = buildEnergyMap(electronicTrack(), windowMs)
        val restored = EnergyMap.decode(map.encode())
        assertEquals(map.windowMs, restored.windowMs)
        assertTrue(map.levels.contentEquals(restored.levels))
        assertEquals(map.sections, restored.sections)
    }
}
