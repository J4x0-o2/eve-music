package com.evemusic.app.playback.domain

import com.evemusic.app.library.domain.Song
import kotlinx.coroutines.flow.StateFlow

/** Port: controls playback, wherever it actually runs. */
interface Player {
    val state: StateFlow<PlaybackState>
    fun playQueue(songs: List<Song>, startIndex: Int)
    fun togglePlayPause()
    fun pause()
    fun skipToNext()
    fun skipToPrevious()
    fun seekTo(positionMs: Long)

    /** Moves the song at [from] in the queue to [to]; the playing song keeps playing. */
    fun moveQueueItem(from: Int, to: Int)

    /** Jumps to the song at [index] in the queue. */
    fun playQueueItem(index: Int)
}
