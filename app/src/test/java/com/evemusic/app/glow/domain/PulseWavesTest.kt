package com.evemusic.app.glow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PulseWavesTest {

    private val frame = 1f / 60f

    private fun PulseWaves.run(vararg pulses: Float): List<PulseWaves.Wave> {
        var waves = emptyList<PulseWaves.Wave>()
        for (p in pulses) waves = step(p, frame)
        return waves
    }

    @Test
    fun `a kick sends out a wave`() {
        val waves = PulseWaves().run(0f, 0f, 0.9f)
        assertEquals(1, waves.size)
        assertEquals(0.9f, waves.single().strength, 1e-6f)
    }

    @Test
    fun `a pulse that only fades sends nothing`() {
        assertTrue(PulseWaves().run(0.9f, 0.8f, 0.7f, 0.6f).size <= 1)
        assertTrue(PulseWaves().run(0.3f, 0.3f, 0.3f).isEmpty())
    }

    @Test
    fun `two hits closer than the minimum gap make one wave`() {
        assertEquals(1, PulseWaves().run(0f, 0.9f, 0.2f, 0.9f).size)
    }

    @Test
    fun `separate kicks make separate waves`() {
        val waves = PulseWaves()
        val quiet = FloatArray(20) { 0f }
        waves.run(0.9f, *quiet)
        assertEquals(2, waves.run(0.9f).size)
    }

    @Test
    fun `waves grow older and disappear`() {
        val waves = PulseWaves(lifeSeconds = 0.5f)
        val first = waves.run(0.9f).single()
        assertEquals(0f, first.ageSeconds, 1e-6f)
        val later = waves.run(*FloatArray(10) { 0f }).single()
        assertEquals(10 * frame, later.ageSeconds, 1e-4f)
        assertTrue(waves.run(*FloatArray(30) { 0f }).isEmpty())
    }
}
