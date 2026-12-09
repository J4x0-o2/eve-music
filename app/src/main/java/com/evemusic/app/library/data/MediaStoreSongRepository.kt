package com.evemusic.app.library.data

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.MediaStore
import com.evemusic.app.library.domain.Song
import com.evemusic.app.library.domain.SongRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Adapter: reads music files indexed by Android's MediaStore. */
class MediaStoreSongRepository(private val resolver: ContentResolver) : SongRepository {

    override suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val order = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        resolver.query(collection, projection, selection, null, order)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    add(
                        Song(
                            id = id,
                            title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled",
                            artist = cursor.getString(artistCol)
                                ?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
                                ?: "Unknown artist",
                            durationMs = cursor.getLong(durationCol),
                            contentUri = ContentUris.withAppendedId(collection, id).toString(),
                            albumId = cursor.getLong(albumCol),
                        ),
                    )
                }
            }
        } ?: emptyList()
    }
}
