package com.evemusic.app.library.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SongSearchTest {

    private val songs = listOf(
        song(1, "Neon Pulse", "Live Set"),
        song(2, "Canción del Sol", "Mira Sol"),
        song(3, "Deep Ocean", "Tidal Drift"),
    )

    @Test
    fun `blank query returns every song in order`() {
        assertEquals(songs, searchSongs(songs, "   "))
    }

    @Test
    fun `matches title ignoring case`() {
        assertEquals(listOf(songs[0]), searchSongs(songs, "neon"))
    }

    @Test
    fun `matches artist`() {
        assertEquals(listOf(songs[2]), searchSongs(songs, "tidal"))
    }

    @Test
    fun `ignores accents in both query and song`() {
        assertEquals(listOf(songs[1]), searchSongs(songs, "cancion"))
        assertEquals(listOf(songs[1]), searchSongs(songs, "CANCIÓN"))
    }

    @Test
    fun `matches any song where title or artist contains the query`() {
        assertEquals(listOf(songs[1]), searchSongs(songs, "sol"))
    }

    @Test
    fun `no match returns empty list`() {
        assertEquals(emptyList<Song>(), searchSongs(songs, "zzz"))
    }

    private fun song(id: Long, title: String, artist: String) =
        Song(id = id, title = title, artist = artist, durationMs = 1000, contentUri = "content://media/$id", albumId = id)
}
