package com.evemusic.app.playback.data

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player as Media3Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.evemusic.app.library.domain.Song
import com.evemusic.app.playback.domain.PlaybackState
import com.evemusic.app.playback.domain.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Adapter: drives [PlaybackService] through a Media3 [MediaController].
 * Commands issued before the controller connects are queued and replayed.
 */
class MediaControllerPlayer(
    private val context: Context,
    private val scope: CoroutineScope,
) : Player {

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private val pending = mutableListOf<(MediaController) -> Unit>()
    private var connecting = false
    private var ticker: Job? = null

    /** Songs of the current queue by media id, so state can expose the domain [Song]. */
    private val queueById = mutableMapOf<String, Song>()

    private val listener = object : Media3Player.Listener {
        override fun onEvents(player: Media3Player, events: Media3Player.Events) = publish(player)
    }

    fun connect() {
        if (controller != null || connecting) return
        connecting = true
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val connected = future.get()
            controller = connected
            connecting = false
            connected.addListener(listener)
            pending.forEach { it(connected) }
            pending.clear()
            publish(connected)
        }, ContextCompat.getMainExecutor(context))
    }

    override fun playQueue(songs: List<Song>, startIndex: Int) = withController { c ->
        queueById.clear()
        songs.forEach { queueById[it.id.toString()] = it }
        c.setMediaItems(songs.map { it.toMediaItem() }, startIndex, 0L)
        c.prepare()
        c.play()
    }

    override fun togglePlayPause() = withController { c -> if (c.isPlaying) c.pause() else c.play() }

    override fun pause() = withController { it.pause() }

    override fun skipToNext() = withController { it.seekToNextMediaItem() }

    override fun skipToPrevious() = withController { it.seekToPrevious() }

    override fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }

    override fun moveQueueItem(from: Int, to: Int) = withController { c ->
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount && from != to) c.moveMediaItem(from, to)
    }

    override fun playQueueItem(index: Int) = withController { c ->
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0L)
            c.play()
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val current = controller
        if (current != null) action(current) else {
            pending += action
            connect()
        }
    }

    private fun publish(player: Media3Player) {
        val item = player.currentMediaItem
        val song = item?.let { queueById[it.mediaId] ?: it.toSong() }
        _state.value = PlaybackState(
            currentSong = song,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.takeIf { it > 0 } ?: song?.durationMs ?: 0,
            queue = List(player.mediaItemCount) { i -> player.getMediaItemAt(i).let { queueById[it.mediaId] ?: it.toSong() } },
            currentIndex = if (player.mediaItemCount == 0) -1 else player.currentMediaItemIndex,
        )
        updateTicker(player.isPlaying)
    }

    /** While playing, refresh the position a few times per second. */
    private fun updateTicker(playing: Boolean) {
        if (!playing) {
            ticker?.cancel()
            ticker = null
            return
        }
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                controller?.let { c -> _state.value = _state.value.copy(positionMs = c.currentPosition.coerceAtLeast(0)) }
                delay(POSITION_REFRESH_MS)
            }
        }
    }

    private fun Song.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri.toUri())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setDurationMs(durationMs)
                    .setExtras(android.os.Bundle().apply {
                        putString(EXTRA_CONTENT_URI, contentUri)
                        putLong(EXTRA_ALBUM_ID, albumId)
                    })
                    .build(),
            )
            .build()

    /** Rebuilds a [Song] when the app reconnects to a session it did not start in this process. */
    private fun MediaItem.toSong(): Song {
        val extras = mediaMetadata.extras
        return Song(
            id = mediaId.toLongOrNull() ?: 0,
            title = mediaMetadata.title?.toString().orEmpty(),
            artist = mediaMetadata.artist?.toString().orEmpty(),
            durationMs = mediaMetadata.durationMs ?: 0,
            contentUri = extras?.getString(EXTRA_CONTENT_URI) ?: localConfiguration?.uri?.toString().orEmpty(),
            albumId = extras?.getLong(EXTRA_ALBUM_ID) ?: 0,
        )
    }

    private companion object {
        const val POSITION_REFRESH_MS = 200L
        const val EXTRA_CONTENT_URI = "eve.contentUri"
        const val EXTRA_ALBUM_ID = "eve.albumId"
    }
}
