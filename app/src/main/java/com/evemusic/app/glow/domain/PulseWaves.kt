package com.evemusic.app.glow.domain

/**
 * Turns the live beat pulse into waves of light for the "Pulse" edge: each kick sends one
 * wave out of the cover, which grows older until it fades away after [lifeSeconds].
 */
class PulseWaves(
    /** A hit must reach this pulse to send a wave. */
    private val threshold: Float = 0.45f,
    /** And rise this much over the previous frame, so a fading pulse sends nothing. */
    private val minRise: Float = 0.1f,
    /** Hits closer than this make one wave. */
    private val minGapSeconds: Float = 0.18f,
    val lifeSeconds: Float = 1.6f,
    private val maxWaves: Int = 4,
) {
    /** One wave: [ageSeconds] since its kick, [strength] the kick's pulse. */
    data class Wave(val ageSeconds: Float, val strength: Float)

    private var waves = emptyList<Wave>()
    private var lastPulse = 0f
    private var sinceSpawn = Float.MAX_VALUE

    /** Advances by [dtSeconds] with the current [pulse] and returns the live waves, newest last. */
    fun step(pulse: Float, dtSeconds: Float): List<Wave> {
        sinceSpawn += dtSeconds
        val aged = waves.map { it.copy(ageSeconds = it.ageSeconds + dtSeconds) }.filter { it.ageSeconds < lifeSeconds }
        val kick = pulse >= threshold && pulse - lastPulse >= minRise && sinceSpawn >= minGapSeconds
        lastPulse = pulse
        waves = if (kick) {
            sinceSpawn = 0f
            (aged + Wave(0f, pulse.coerceIn(0f, 1f))).takeLast(maxWaves)
        } else {
            aged
        }
        return waves
    }
}
