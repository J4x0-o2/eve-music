package com.evemusic.app.playlists.domain

import com.evemusic.app.library.domain.Song
import kotlinx.coroutines.flow.StateFlow

/** A named list of songs, by MediaStore id, in the user's order. */
data class Playlist(val id: Long, val name: String, val songIds: List<Long>)

/** Port: where playlists are kept. */
interface PlaylistRepository {
    val playlists: StateFlow<List<Playlist>>
    suspend fun create(name: String): Playlist
    suspend fun rename(id: Long, name: String)
    suspend fun delete(id: Long)
    suspend fun addSongs(id: Long, songIds: List<Long>)
    suspend fun removeAt(id: Long, index: Int)
}

/** The rules of playlists, on plain lists, so every store shares them. */
object Playlists {

    fun create(lists: List<Playlist>, name: String): Pair<List<Playlist>, Playlist> {
        val created = Playlist(id = (lists.maxOfOrNull { it.id } ?: 0) + 1, name = name.trim(), songIds = emptyList())
        return lists + created to created
    }

    fun rename(lists: List<Playlist>, id: Long, name: String): List<Playlist> =
        lists.map { if (it.id == id) it.copy(name = name.trim()) else it }

    fun delete(lists: List<Playlist>, id: Long): List<Playlist> = lists.filterNot { it.id == id }

    /** Appends [songIds] in order, leaving out songs the playlist already has. */
    fun addSongs(lists: List<Playlist>, id: Long, songIds: List<Long>): List<Playlist> =
        lists.map { if (it.id == id) it.copy(songIds = (it.songIds + songIds).distinct()) else it }

    fun removeAt(lists: List<Playlist>, id: Long, index: Int): List<Playlist> =
        lists.map { p -> if (p.id == id && index in p.songIds.indices) p.copy(songIds = p.songIds.filterIndexed { i, _ -> i != index }) else p }

    /** The playlist's songs found in [library], in playlist order; songs no longer on the device are skipped. */
    fun songsOf(playlist: Playlist, library: List<Song>): List<Song> {
        val byId = library.associateBy { it.id }
        return playlist.songIds.mapNotNull(byId::get)
    }

    /** One playlist per line: id, name and comma-separated song ids, tab-separated. */
    fun encode(lists: List<Playlist>): String = lists.joinToString(separator = "\n", postfix = if (lists.isEmpty()) "" else "\n") { p ->
        "${p.id}\t${escape(p.name)}\t${p.songIds.joinToString(",")}"
    }

    /** Reads [encode]'s format; a line that cannot be read is skipped. */
    fun decode(text: String): List<Playlist> = text.lineSequence().mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size != 3) return@mapNotNull null
        val id = parts[0].toLongOrNull() ?: return@mapNotNull null
        val songs = if (parts[2].isEmpty()) emptyList() else parts[2].split(',').map { it.toLongOrNull() ?: return@mapNotNull null }
        Playlist(id, unescape(parts[1]), songs)
    }.toList()

    private fun escape(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

    private fun unescape(s: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                out.append(when (s[i + 1]) { 't' -> '\t'; 'n' -> '\n'; else -> s[i + 1] })
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }
}
