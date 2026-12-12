package com.evemusic.app.playback.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayPauseMorphTest {

    @Test
    fun `at zero it draws the two pause bars`() {
        assertEquals(PlayPauseMorph.PAUSE, PlayPauseMorph.shapes(0f))
    }

    @Test
    fun `at one it draws the two halves of the play triangle`() {
        assertEquals(PlayPauseMorph.PLAY, PlayPauseMorph.shapes(1f))
    }

    @Test
    fun `halfway every corner sits between pause and play`() {
        val half = PlayPauseMorph.shapes(0.5f)
        for (shape in 0..1) for (corner in 0..3) {
            val p = PlayPauseMorph.PAUSE[shape][corner]
            val q = PlayPauseMorph.PLAY[shape][corner]
            assertEquals((p.x + q.x) / 2, half[shape][corner].x, 0.0001f)
            assertEquals((p.y + q.y) / 2, half[shape][corner].y, 0.0001f)
        }
    }

    @Test
    fun `progress outside 0 to 1 is clamped`() {
        assertEquals(PlayPauseMorph.PAUSE, PlayPauseMorph.shapes(-0.5f))
        assertEquals(PlayPauseMorph.PLAY, PlayPauseMorph.shapes(1.5f))
    }

    @Test
    fun `both halves of the play triangle meet on the same edge`() {
        val (left, right) = PlayPauseMorph.PLAY
        assertEquals(left[1], right[0])
        assertEquals(left[2], right[3])
    }
}
