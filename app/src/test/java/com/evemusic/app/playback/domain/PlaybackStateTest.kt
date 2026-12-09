package com.evemusic.app.playback.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackStateTest {

    @Test
    fun `progress is position over duration`() {
        assertEquals(0.25f, PlaybackState(positionMs = 1_000, durationMs = 4_000).progress, 0.0001f)
    }

    @Test
    fun `progress is zero when duration is unknown`() {
        assertEquals(0f, PlaybackState(positionMs = 1_000, durationMs = 0).progress, 0.0001f)
    }

    @Test
    fun `progress never leaves the 0 to 1 range`() {
        assertEquals(1f, PlaybackState(positionMs = 9_000, durationMs = 4_000).progress, 0.0001f)
        assertEquals(0f, PlaybackState(positionMs = -50, durationMs = 4_000).progress, 0.0001f)
    }

    @Test
    fun `remaining time counts down from the duration`() {
        assertEquals(3_000L, PlaybackState(positionMs = 1_000, durationMs = 4_000).remainingMs)
        assertEquals(0L, PlaybackState(positionMs = 5_000, durationMs = 4_000).remainingMs)
    }
}
