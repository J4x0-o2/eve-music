package com.evemusic.app.seekbar.domain

import com.evemusic.app.analysis.domain.EnergyMap
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class SeekBarLevelsTest {

    @Test
    fun `each bar is the average energy of its slice of the song`() {
        val map = EnergyMap(windowMs = 100, levels = floatArrayOf(0f, 0.2f, 0.6f, 1f))
        assertArrayEquals(floatArrayOf(0.1f, 0.8f), seekBarLevels(map, barCount = 2), 0.0001f)
    }

    @Test
    fun `peak mode keeps the loudest moment of each slice`() {
        val map = EnergyMap(windowMs = 100, levels = floatArrayOf(0f, 0.2f, 0.6f, 1f))
        assertArrayEquals(floatArrayOf(0.2f, 1f), seekBarLevels(map, barCount = 2, mode = BarAggregate.PEAK), 0.0001f)
    }

    @Test
    fun `more bars than windows repeats the nearest window`() {
        val map = EnergyMap(windowMs = 100, levels = floatArrayOf(0.2f, 0.8f))
        assertArrayEquals(floatArrayOf(0.2f, 0.2f, 0.8f, 0.8f), seekBarLevels(map, barCount = 4), 0.0001f)
    }

    @Test
    fun `before the song is analyzed the bars are low and flat`() {
        val bars = seekBarLevels(null, barCount = 5)
        assertEquals(5, bars.size)
        bars.forEach { assertEquals(PENDING_BAR_LEVEL, it, 0.0001f) }
    }

    @Test
    fun `a bar counts as played once the playhead reaches its middle`() {
        assertEquals(0, playedBarCount(progress = 0f, barCount = 10))
        assertEquals(1, playedBarCount(progress = 0.05f, barCount = 10))
        assertEquals(5, playedBarCount(progress = 0.5f, barCount = 10))
        assertEquals(10, playedBarCount(progress = 1f, barCount = 10))
    }
}
