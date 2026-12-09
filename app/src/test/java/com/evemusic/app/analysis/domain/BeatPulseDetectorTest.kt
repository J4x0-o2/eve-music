package com.evemusic.app.analysis.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class BeatPulseDetectorTest {

    @Test
    fun `steady sound does not pulse`() {
        val detector = BeatPulseDetector()
        repeat(200) { detector.onBlock(0.3f) }
        assertTrue(detector.pulse < 0.05f)
    }

    @Test
    fun `a sudden hit pulses strongly`() {
        val detector = BeatPulseDetector()
        repeat(200) { detector.onBlock(0.1f) }
        detector.onBlock(0.6f)
        assertTrue("pulse was ${detector.pulse}", detector.pulse > 0.8f)
    }

    @Test
    fun `the pulse fades after the hit`() {
        val detector = BeatPulseDetector()
        repeat(200) { detector.onBlock(0.1f) }
        detector.onBlock(0.6f)
        val peak = detector.pulse
        repeat(10) { detector.onBlock(0.1f) }
        assertTrue(detector.pulse < peak * 0.5f)
    }
}
