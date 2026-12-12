package com.evemusic.app.analysis.domain

/**
 * Live analysis frames stamped with the media time they describe.
 *
 * The player analyzes audio as it fills the output buffer, a few hundred milliseconds
 * before it is heard. Reading the latest frame would light the cover ahead of the beat;
 * [at] returns the frame for the moment that is audible instead.
 * Written on the audio thread, read on the UI thread.
 */
class LiveTimeline(private val capacity: Int = 512) {

    class Frame(val timeUs: Long, val pulse: Float, val bands: FloatArray)

    private val frames = arrayOfNulls<Frame>(capacity)
    private var next = 0
    private var size = 0

    @Synchronized
    fun record(frame: Frame) {
        frames[next] = frame
        next = (next + 1) % capacity
        if (size < capacity) size++
    }

    @Synchronized
    fun clear() {
        frames.fill(null)
        next = 0
        size = 0
    }

    /** The newest frame at or before [timeUs], or null if none is that old. */
    @Synchronized
    fun at(timeUs: Long): Frame? {
        // Frames arrive in time order, so walk back from the newest.
        for (i in 1..size) {
            val frame = frames[(next - i + capacity) % capacity]!!
            if (frame.timeUs <= timeUs) return frame
        }
        return null
    }
}
