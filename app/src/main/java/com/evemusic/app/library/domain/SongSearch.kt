package com.evemusic.app.library.domain

import java.text.Normalizer

private val combiningMarks = Regex("\\p{Mn}+")

/** Lowercases and strips accents so "CANCIÓN" matches "cancion". */
internal fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(combiningMarks, "").lowercase()

/**
 * Returns the songs whose title or artist contains [query], ignoring case and accents.
 * A blank query returns every song, preserving order.
 */
fun searchSongs(songs: List<Song>, query: String): List<Song> {
    val needle = normalizeForSearch(query.trim())
    if (needle.isEmpty()) return songs
    return songs.filter { song ->
        normalizeForSearch(song.title).contains(needle) || normalizeForSearch(song.artist).contains(needle)
    }
}
