package com.evemusic.app.analysis.data

import android.util.Log
import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.playback.domain.Player
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

/** Keeps the energy map of whatever song is playing, analyzing it on first play. */
class CurrentSongEnergy(
    player: Player,
    private val repository: EnergyMapRepository,
    scope: CoroutineScope,
) {
    private val _map = MutableStateFlow<EnergyMap?>(null)
    val map: StateFlow<EnergyMap?> = _map.asStateFlow()

    init {
        scope.launch {
            player.state
                .distinctUntilChangedBy { it.currentSong?.id }
                .collectLatest { state ->
                    _map.value = null
                    val song = state.currentSong ?: return@collectLatest
                    try {
                        _map.value = repository.energyMapFor(song)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("EveAnalysis", "Analysis failed for '${song.title}'", e)
                    }
                }
        }
    }
}
