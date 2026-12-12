package com.evemusic.app.library.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evemusic.app.analysis.domain.AnalysisStatus
import com.evemusic.app.analysis.domain.LibraryAnalyzer
import com.evemusic.app.library.domain.Song
import com.evemusic.app.library.domain.SongRepository
import com.evemusic.app.library.domain.searchSongs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val isLoading: Boolean = false,
    val query: String = "",
    val totalSongs: Int = 0,
    val songs: List<Song> = emptyList(),
    /** Every song, whatever the search; playlists are resolved against it. */
    val library: List<Song> = emptyList(),
)

class LibraryViewModel(
    private val repository: SongRepository,
    private val analyzer: LibraryAnalyzer,
) : ViewModel() {

    /** Analysis state of every song, for the progress rings. */
    val analysis: StateFlow<Map<Long, AnalysisStatus>> = analyzer.statuses

    private val allSongs = MutableStateFlow<List<Song>>(emptyList())
    private val query = MutableStateFlow("")
    private val loading = MutableStateFlow(false)

    val state: StateFlow<LibraryUiState> = combine(allSongs, query, loading) { songs, q, isLoading ->
        LibraryUiState(isLoading = isLoading, query = q, totalSongs = songs.size, songs = searchSongs(songs, q), library = songs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            val songs = repository.loadSongs()
            allSongs.value = songs
            loading.value = false
            analyzer.submitLibrary(songs)
        }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }
}
