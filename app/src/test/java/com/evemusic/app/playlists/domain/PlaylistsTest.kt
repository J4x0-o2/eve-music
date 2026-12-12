package com.evemusic.app.playlists.domain

import com.evemusic.app.library.domain.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistsTest {

    private fun song(id: Long) = Song(id = id, title = "S$id", artist = "A", durationMs = 1_000, contentUri = "content://$id", albumId = 0)

    @Test
    fun `a new playlist is empty, gets the next id and a trimmed name`() {
        val (lists, created) = Playlists.create(listOf(Playlist(4, "Gym", emptyList())), "  Late night ")
        assertEquals(Playlist(5, "Late night", emptyList()), created)
        assertEquals(2, lists.size)
    }

    @Test
    fun `the first playlist gets id 1`() {
        assertEquals(1L, Playlists.create(emptyList(), "Chill").second.id)
    }

    @Test
    fun `renaming changes only that playlist`() {
        val lists = listOf(Playlist(1, "A", listOf(1)), Playlist(2, "B", emptyList()))
        assertEquals(listOf(Playlist(1, "Chill", listOf(1)), Playlist(2, "B", emptyList())), Playlists.rename(lists, 1, " Chill "))
    }

    @Test
    fun `deleting removes the playlist`() {
        val lists = listOf(Playlist(1, "A", emptyList()), Playlist(2, "B", emptyList()))
        assertEquals(listOf(Playlist(2, "B", emptyList())), Playlists.delete(lists, 1))
    }

    @Test
    fun `adding songs appends them in order and skips ones already there`() {
        val lists = listOf(Playlist(1, "A", listOf(3L)))
        assertEquals(listOf(3L, 7L, 9L), Playlists.addSongs(lists, 1, listOf(7L, 3L, 9L, 7L)).single().songIds)
    }

    @Test
    fun `removing takes out the song at that position`() {
        val lists = listOf(Playlist(1, "A", listOf(3L, 7L, 9L)))
        assertEquals(listOf(3L, 9L), Playlists.removeAt(lists, 1, 1).single().songIds)
    }

    @Test
    fun `a playlist plays its songs in its order and skips songs no longer on the device`() {
        val library = listOf(song(1), song(2), song(3))
        assertEquals(listOf(3L, 1L), Playlists.songsOf(Playlist(1, "A", listOf(3L, 99L, 1L)), library).map { it.id })
    }

    @Test
    fun `playlists survive being stored and read back, names with tabs and new lines included`() {
        val lists = listOf(Playlist(1, "Late\tnight\nmix", listOf(3L, 7L)), Playlist(2, "Empty", emptyList()))
        assertEquals(lists, Playlists.decode(Playlists.encode(lists)))
    }

    @Test
    fun `nothing stored, or a damaged line, reads as no playlists for that line`() {
        assertTrue(Playlists.decode("").isEmpty())
        assertEquals(listOf(Playlist(2, "Ok", listOf(5L))), Playlists.decode("garbage\n2\tOk\t5\n"))
    }
}
