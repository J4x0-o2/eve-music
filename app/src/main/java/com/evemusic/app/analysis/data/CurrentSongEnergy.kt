package com.evemusic.app.analysis.data

import com.evemusic.app.analysis.domain.AnalysisStatus
import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.LibraryAnalyzer
import com.evemusic.app.playback.domain.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The energy map of whatever song is playing. Asks the [analyzer] to put the playing
 * song first, and loads its map as soon as it is ready.
 */
class CurrentSongEnergy(
    player: Player,
    private val analyzer: LibraryAnalyzer,
    scope: CoroutineScope,
) {
    private val _map = MutableStateFlow<EnergyMap?>(null)
    val map: StateFlow<EnergyMap?> = _map.asStateFlow()

    init {
        val currentSong = player.state.map { it.currentSong }.distinctUntilChangedBy { it?.id }
        scope.launch { currentSong.collect { analyzer.prioritize(it) } }
        scope.launch {
            combine(currentSong, analyzer.statuses) { song, statuses -> song to (statuses[song?.id] == AnalysisStatus.Ready) }
                .distinctUntilChanged { old, new -> old.first?.id == new.first?.id && old.second == new.second }
                .collectLatest { (song, ready) ->
                    _map.value = if (song != null && ready) analyzer.load(song) else null
                }
        }
    }
}
