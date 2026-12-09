package com.evemusic.app.playback.domain

import com.evemusic.app.library.domain.Song

/** What is playing right now, as the UI sees it. */
data class PlaybackState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
) {
    /** Fraction of the song already played, always within 0..1. */
    val progress: Float
        get() = if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)

    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0)
}
