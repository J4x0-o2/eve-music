package com.evemusic.app.app

import android.content.Context
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.data.MediaStoreSongRepository
import com.evemusic.app.library.domain.SongRepository
import com.evemusic.app.playback.data.MediaControllerPlayer
import com.evemusic.app.playback.domain.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container: one instance per process, owned by [EveApplication]. */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val songRepository: SongRepository = MediaStoreSongRepository(context.contentResolver)
    val artworkLoader = ArtworkLoader(context.contentResolver)
    val player: Player = MediaControllerPlayer(context, appScope).also { it.connect() }
}
