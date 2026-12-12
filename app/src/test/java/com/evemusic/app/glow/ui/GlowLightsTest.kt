package com.evemusic.app.glow.ui

import androidx.compose.ui.graphics.Color
import com.evemusic.app.glow.domain.PulseWaves
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GlowLightsTest {

    private val drop = GlowFrame(
        intensity = 0.9f,
        color = Color.Red,
        bands = floatArrayOf(0.5f, 0.8f),
        beams = 1f,
        pulse = 0.7f,
        waves = listOf(PulseWaves.Wave(ageSeconds = 0.2f, strength = 1f)),
        strobe = true,
        peak = 0.6f,
    )

    @Test
    fun `with both switches on the frame is untouched`() {
        assertSame(drop, drop.withLights(coverGlow = true, dropLights = true))
    }

    @Test
    fun `without cover glow there is no halo, edge or pulse, but the beams stay`() {
        val f = drop.withLights(coverGlow = false, dropLights = true)
        assertEquals(0f, f.intensity)
        assertTrue(f.bands.isEmpty())
        assertEquals(0f, f.pulse)
        assertTrue(f.waves.isEmpty())
        assertEquals(1f, f.beams)
    }

    @Test
    fun `without drop lights there are no beams, but the glow stays`() {
        val f = drop.withLights(coverGlow = true, dropLights = false)
        assertEquals(0f, f.beams)
        assertEquals(0.9f, f.intensity)
        assertEquals(2, f.bands.size)
    }

    @Test
    fun `the screen flash is left to its own setting`() {
        val f = drop.withLights(coverGlow = false, dropLights = false)
        assertEquals(true, f.strobe)
        assertEquals(0.6f, f.peak)
    }
}
