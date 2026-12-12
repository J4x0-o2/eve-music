package com.evemusic.app.app

import android.content.Context
import android.os.SystemClock
import com.evemusic.app.analysis.data.CurrentSongEnergy
import com.evemusic.app.analysis.data.EnergyMapRepository
import com.evemusic.app.analysis.data.LiveAudioPulse
import com.evemusic.app.analysis.data.PcmEnergyDecoder
import com.evemusic.app.analysis.domain.LibraryAnalyzer
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.data.MediaStoreSongRepository
import com.evemusic.app.library.domain.SongRepository
import com.evemusic.app.playback.data.MediaControllerPlayer
import com.evemusic.app.playlists.data.FilePlaylistRepository
import com.evemusic.app.playlists.domain.PlaylistRepository
import com.evemusic.app.playback.domain.Player
import com.evemusic.app.playback.domain.SleepTimer
import com.evemusic.app.settings.data.DataStoreSettingsRepository
import com.evemusic.app.settings.domain.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container: one instance per process, owned by [EveApplication]. */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val songRepository: SongRepository = MediaStoreSongRepository(context.contentResolver)
    val artworkLoader = ArtworkLoader(context.contentResolver)
    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(context)
    val playlistRepository: PlaylistRepository = FilePlaylistRepository(java.io.File(context.filesDir, "playlists.tsv"), appScope)
    val player: Player = MediaControllerPlayer(context, appScope).also { it.connect() }

    /** Lives with the process, which the playback service keeps alive while music plays. */
    val sleepTimer = SleepTimer(appScope, SystemClock::elapsedRealtime, onExpire = player::pause)

    /** Fed by the playback service's audio pipeline; read by the glow. */
    val liveAudioPulse = LiveAudioPulse()
    private val energyMaps = EnergyMapRepository(PcmEnergyDecoder(context), java.io.File(context.filesDir, "energy"))
    val libraryAnalyzer = LibraryAnalyzer(energyMaps, appScope)
    val currentSongEnergy = CurrentSongEnergy(player, libraryAnalyzer, appScope)
}
