package com.evemusic.app.library.domain

/** A playable audio file found on the device. Pure model: no Android types. */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val contentUri: String,
    val albumId: Long,
)
