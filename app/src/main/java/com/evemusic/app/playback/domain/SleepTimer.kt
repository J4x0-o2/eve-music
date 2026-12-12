package com.evemusic.app.playback.domain

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Stops playback once the chosen time runs out. [now] is a monotonic clock in milliseconds;
 * [onExpire] runs once, when the time is up, unless the timer was cancelled or restarted.
 */
class SleepTimer(
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val onExpire: () -> Unit,
) {
    private val _endsAtMs = MutableStateFlow<Long?>(null)

    /** When playback will stop, on the [now] clock; null while no timer runs. */
    val endsAtMs: StateFlow<Long?> = _endsAtMs.asStateFlow()

    private var job: Job? = null

    fun start(minutes: Int) {
        job?.cancel()
        val durationMs = clampMinutes(minutes) * MINUTE_MS
        _endsAtMs.value = now() + durationMs
        job = scope.launch {
            delay(durationMs)
            _endsAtMs.value = null
            onExpire()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _endsAtMs.value = null
    }

    /** Time left, or zero when no timer runs. */
    fun remainingMs(): Long = _endsAtMs.value?.let { (it - now()).coerceAtLeast(0) } ?: 0

    companion object {
        const val MIN_MINUTES = 5
        const val MAX_MINUTES = 250
        const val STEP_MINUTES = 5
        private const val MINUTE_MS = 60_000L

        /** Snaps to the nearest 5-minute step within 5..250. */
        fun clampMinutes(minutes: Int): Int {
            val stepped = Math.round(minutes / STEP_MINUTES.toFloat()) * STEP_MINUTES
            return stepped.coerceIn(MIN_MINUTES, MAX_MINUTES)
        }
    }
}
