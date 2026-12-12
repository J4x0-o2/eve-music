package com.evemusic.app.settings.domain

import com.evemusic.app.glow.domain.EdgeStyle
import com.evemusic.app.glow.domain.GlowColorMode
import com.evemusic.app.seekbar.domain.SeekBarStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsTest {

    @Test
    fun `defaults are glow from cover art, energy bar and gradient background`() {
        val defaults = Settings()
        assertEquals(GlowColorMode.FROM_COVER_ART, defaults.glowColorMode)
        assertEquals(SeekBarStyle.ENERGY, defaults.seekBarStyle)
        assertEquals(PlayerBackground.GRADIENT, defaults.playerBackground)
    }

    @Test
    fun `the cover edge defaults to needles`() {
        assertEquals(EdgeStyle.NEEDLES, Settings().edgeStyle)
    }

    @Test
    fun `the chosen edge style is read back`() {
        val stored = Settings(edgeStyle = EdgeStyle.PULSE)
        val encoded = encodeSettings(stored)
        assertEquals(stored, decodeSettings(encoded.glow, encoded.seekBar, encoded.background, encoded.edge))
    }

    @Test
    fun `settings stored before edge styles existed keep the default edge`() {
        assertEquals(EdgeStyle.NEEDLES, decodeSettings(glow = "BY_INTENSITY", seekBar = "WAVE", background = "BLUR").edgeStyle)
    }

    @Test
    fun `nothing stored means defaults`() {
        assertEquals(Settings(), decodeSettings(glow = null, seekBar = null, background = null))
    }

    @Test
    fun `stored choices are read back`() {
        val stored = Settings(GlowColorMode.FROM_COVER_ART, SeekBarStyle.WAVE, PlayerBackground.GRADIENT_BLUR)
        val encoded = encodeSettings(stored)
        assertEquals(stored, decodeSettings(encoded.glow, encoded.seekBar, encoded.background))
    }

    @Test
    fun `unknown stored values fall back to the default for that setting only`() {
        val decoded = decodeSettings(glow = "RAINBOW", seekBar = "WAVE", background = "???")
        assertEquals(Settings(seekBarStyle = SeekBarStyle.WAVE), decoded)
    }

    @Test
    fun `the drop flash is on by default`() {
        assertEquals(true, Settings().dropFlash)
    }

    @Test
    fun `a disabled drop flash is read back`() {
        val stored = Settings(dropFlash = false)
        val encoded = encodeSettings(stored)
        assertEquals(stored, decodeSettings(encoded.glow, encoded.seekBar, encoded.background, encoded.edge, encoded.dropFlash))
    }

    @Test
    fun `settings stored before the drop flash existed keep it on`() {
        assertEquals(true, decodeSettings(glow = "BY_INTENSITY", seekBar = "WAVE", background = "BLUR", edge = "EQ_RING").dropFlash)
    }

    @Test
    fun `the removed EQ ring style falls back to needles`() {
        assertEquals(EdgeStyle.NEEDLES, decodeSettings(glow = null, seekBar = null, background = null, edge = "EQ_RING").edgeStyle)
    }

    @Test
    fun `cover glow and drop lights are on by default`() {
        assertEquals(true, Settings().coverGlow)
        assertEquals(true, Settings().dropLights)
    }

    @Test
    fun `disabled cover glow and drop lights are read back`() {
        val stored = Settings(coverGlow = false, dropLights = false)
        val e = encodeSettings(stored)
        assertEquals(stored, decodeSettings(e.glow, e.seekBar, e.background, e.edge, e.dropFlash, e.coverGlow, e.dropLights))
    }

    @Test
    fun `settings stored before the lights switches existed keep them on`() {
        val old = decodeSettings(glow = "BY_INTENSITY", seekBar = "WAVE", background = "BLUR", edge = "PULSE", dropFlash = "false")
        assertEquals(true, old.coverGlow)
        assertEquals(true, old.dropLights)
        assertEquals(false, old.dropFlash)
    }
}
