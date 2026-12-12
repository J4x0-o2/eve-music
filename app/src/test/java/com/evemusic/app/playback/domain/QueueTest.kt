package com.evemusic.app.playback.domain

import com.evemusic.app.library.domain.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueTest {

    private fun song(id: Long) = Song(id = id, title = "S$id", artist = "A", durationMs = 1_000, contentUri = "content://$id", albumId = 0)
    private val queue = (1L..5L).map(::song)

    @Test
    fun `up next is every song after the playing one`() {
        assertEquals(listOf(4L, 5L), PlaybackState(queue = queue, currentIndex = 2).upNext.map { it.id })
    }

    @Test
    fun `nothing is up next without a queue`() {
        assertEquals(emptyList<Song>(), PlaybackState().upNext)
    }

    @Test
    fun `a place in up next maps to its place in the whole queue`() {
        val state = PlaybackState(queue = queue, currentIndex = 2)
        assertEquals(3, state.queueIndexOfUpNext(0))
        assertEquals(4, state.queueIndexOfUpNext(1))
    }
}
