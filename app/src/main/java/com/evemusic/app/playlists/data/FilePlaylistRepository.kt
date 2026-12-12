package com.evemusic.app.playlists.data

import com.evemusic.app.playlists.domain.Playlist
import com.evemusic.app.playlists.domain.PlaylistRepository
import com.evemusic.app.playlists.domain.Playlists
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Adapter: keeps playlists in one text file in the app's private storage. */
class FilePlaylistRepository(private val file: File, scope: CoroutineScope) : PlaylistRepository {

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    override val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()
    private val lock = Mutex()
    private var loaded = false

    init {
        scope.launch { lock.withLock { ensureLoaded() } }
    }

    override suspend fun create(name: String): Playlist {
        var created: Playlist? = null
        change { lists -> Playlists.create(lists, name).also { created = it.second }.first }
        return created!!
    }

    override suspend fun rename(id: Long, name: String) = change { Playlists.rename(it, id, name) }

    override suspend fun delete(id: Long) = change { Playlists.delete(it, id) }

    override suspend fun addSongs(id: Long, songIds: List<Long>) = change { Playlists.addSongs(it, id, songIds) }

    override suspend fun removeAt(id: Long, index: Int) = change { Playlists.removeAt(it, id, index) }

    private suspend fun change(transform: (List<Playlist>) -> List<Playlist>) = lock.withLock {
        ensureLoaded()
        val next = transform(_playlists.value)
        _playlists.value = next
        withContext(Dispatchers.IO) {
            // Write a copy first and swap it in, so a crash never leaves half a file.
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(Playlists.encode(next))
            if (!tmp.renameTo(file)) {
                file.writeText(Playlists.encode(next))
                tmp.delete()
            }
        }
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        _playlists.value = withContext(Dispatchers.IO) { if (file.exists()) Playlists.decode(file.readText()) else emptyList() }
        loaded = true
    }
}
