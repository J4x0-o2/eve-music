package com.evemusic.app.library.domain

/** Port: where the library gets its songs from. */
interface SongRepository {
    suspend fun loadSongs(): List<Song>
}
