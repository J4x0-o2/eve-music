package com.evemusic.app.analysis.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveTimelineTest {

    private fun frame(timeUs: Long, pulse: Float) = LiveTimeline.Frame(timeUs, pulse, floatArrayOf(pulse))

    @Test
    fun `shows what is audible now, not what was analyzed last`() {
        val timeline = LiveTimeline()
        // Analysis runs ahead of the speaker: frames up to 1 s are already in.
        for (ms in 0L..1000L step 10) timeline.record(frame(ms * 1000, ms / 1000f))
        assertEquals(0.4f, timeline.at(400_000)!!.pulse, 1e-6f)
        assertEquals(0.4f, timeline.at(405_000)!!.pulse, 1e-6f)
    }

    @Test
    fun `nothing is shown before the first analyzed moment`() {
        val timeline = LiveTimeline()
        timeline.record(frame(500_000, 1f))
        assertNull(timeline.at(400_000))
    }

    @Test
    fun `clearing forgets frames from before a seek`() {
        val timeline = LiveTimeline()
        timeline.record(frame(100_000, 1f))
        timeline.clear()
        assertNull(timeline.at(200_000))
    }

    @Test
    fun `old frames give way to new ones when the buffer is full`() {
        val timeline = LiveTimeline(capacity = 4)
        for (i in 0L until 10L) timeline.record(frame(i * 1000, i.toFloat()))
        assertEquals(9f, timeline.at(50_000)!!.pulse, 1e-6f)
        assertNull(timeline.at(5_000))
    }
}
