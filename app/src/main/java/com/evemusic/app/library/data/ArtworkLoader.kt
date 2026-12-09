package com.evemusic.app.library.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.util.LruCache
import android.util.Size
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Loads embedded cover art for a song, with an in-memory cache. Returns null when the file has none. */
class ArtworkLoader(private val resolver: ContentResolver) {

    private val cache = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private val missing = mutableSetOf<String>()

    suspend fun load(contentUri: String, sizePx: Int): Bitmap? {
        val key = "$contentUri@$sizePx"
        cache.get(key)?.let { return it }
        if (key in missing) return null
        return withContext(Dispatchers.IO) {
            try {
                resolver.loadThumbnail(contentUri.toUri(), Size(sizePx, sizePx), null).also { cache.put(key, it) }
            } catch (_: IOException) {
                synchronized(missing) { missing += key }
                null
            }
        }
    }

    private companion object {
        const val CACHE_BYTES = 24 * 1024 * 1024
    }
}
