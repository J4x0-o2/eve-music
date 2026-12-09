package com.evemusic.app.analysis.domain

import kotlin.math.max

/**
 * Real-time beat pulse: compares each short audio block with the recent average
 * loudness and spikes when a hit stands out, then fades.
 */
class BeatPulseDetector(
    private val sensitivity: Float = 1.4f,
    private val decay: Float = 0.82f,
    private val averaging: Float = 0.05f,
) {
    /** Current pulse strength, 0..1. */
    var pulse: Float = 0f
        private set

    private var average = -1f

    fun onBlock(rms: Float) {
        if (average < 0f) average = rms
        val onset = if (average > 1e-4f) (rms / average - sensitivity) / sensitivity else 0f
        pulse = max(onset.coerceIn(0f, 1f), pulse * decay)
        average += (rms - average) * averaging
    }

    fun reset() {
        pulse = 0f
        average = -1f
    }
}
