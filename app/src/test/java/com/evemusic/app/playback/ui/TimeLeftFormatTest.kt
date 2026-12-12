package com.evemusic.app.playback.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeLeftFormatTest {

    @Test
    fun `under an hour shows minutes and seconds`() {
        assertEquals("44:12", formatTimeLeft((44 * 60 + 12) * 1_000L))
    }

    @Test
    fun `past an hour shows hours too`() {
        assertEquals("1:04:12", formatTimeLeft((3_600 + 4 * 60 + 12) * 1_000L))
    }

    @Test
    fun `a partial second still counts as a second left`() {
        assertEquals("0:01", formatTimeLeft(200))
    }
}
