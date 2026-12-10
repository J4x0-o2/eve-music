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
        val stored = Settings(edgeStyle = EdgeStyle.EQ_RING)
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
}
