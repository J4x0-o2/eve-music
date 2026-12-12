package com.evemusic.app.playback.domain

import com.evemusic.app.library.domain.Song

/** What is playing right now, as the UI sees it. */
data class PlaybackState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    /** Every song of the play queue, in play order. */
    val queue: List<Song> = emptyList(),
    /** Where [currentSong] sits in [queue]; -1 without a queue. */
    val currentIndex: Int = -1,
) {
    /** Fraction of the song already played, always within 0..1. */
    val progress: Float
        get() = if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)

    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0)

    /** The songs that will play after the current one. */
    val upNext: List<Song>
        get() = if (currentIndex < 0) emptyList() else queue.drop(currentIndex + 1)

    /** Position in [queue] of the song at [upNextIndex] in [upNext]. */
    fun queueIndexOfUpNext(upNextIndex: Int): Int = currentIndex + 1 + upNextIndex
}
