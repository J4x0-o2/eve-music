package com.evemusic.app.analysis.domain

import com.evemusic.app.library.domain.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where a song stands in the analysis. */
sealed interface AnalysisStatus {
    data object Pending : AnalysisStatus
    data class Analyzing(val progress: Float) : AnalysisStatus
    data object Ready : AnalysisStatus
    data object Failed : AnalysisStatus
}

/** Port: stored energy maps, kept on the device between app launches. */
interface EnergyMapStore {
    fun isAnalyzed(song: Song): Boolean
    suspend fun analyze(song: Song, onProgress: (Float) -> Unit): EnergyMap
    suspend fun load(song: Song): EnergyMap?
}

/** The next song to analyze: the [priority] song if it still needs it, otherwise the first pending one in library order. */
fun nextToAnalyze(songs: List<Song>, statuses: Map<Long, AnalysisStatus>, priority: Song?): Song? {
    if (priority != null && statuses[priority.id] is AnalysisStatus.Pending) return priority
    return songs.firstOrNull { statuses[it.id] is AnalysisStatus.Pending }
}

/**
 * Analyzes the whole library in the background, one song at a time. The playing song
 * jumps the queue: whatever was being analyzed goes back to pending and resumes later.
 */
class LibraryAnalyzer(
    private val store: EnergyMapStore,
    private val scope: CoroutineScope,
) {
    private val _statuses = MutableStateFlow<Map<Long, AnalysisStatus>>(emptyMap())
    val statuses: StateFlow<Map<Long, AnalysisStatus>> = _statuses.asStateFlow()

    private var songs: List<Song> = emptyList()
    private var priority: Song? = null
    private var running: Job? = null
    private var runningSong: Song? = null

    fun submitLibrary(library: List<Song>) {
        songs = library
        register(library)
        schedule()
    }

    /** The song that is playing now: analyze it before anything else. */
    fun prioritize(song: Song?) {
        priority = song
        if (song == null) return
        register(listOf(song))
        val current = runningSong
        if (current != null && current.id != song.id && _statuses.value[song.id] is AnalysisStatus.Pending) {
            running?.cancel()
            setStatus(current.id, AnalysisStatus.Pending)
            running = null
            runningSong = null
        }
        schedule()
    }

    suspend fun load(song: Song): EnergyMap? = store.load(song)

    private fun register(newSongs: List<Song>) {
        _statuses.update { current ->
            current + newSongs.filter { it.id !in current }.associate { song ->
                song.id to if (store.isAnalyzed(song)) AnalysisStatus.Ready else AnalysisStatus.Pending
            }
        }
    }

    private fun schedule() {
        if (running?.isActive == true) return
        val queue = if (priority != null && songs.none { it.id == priority?.id }) songs + priority!! else songs
        val next = nextToAnalyze(queue, _statuses.value, priority) ?: return
        runningSong = next
        running = scope.launch {
            setStatus(next.id, AnalysisStatus.Analyzing(0f))
            val outcome = try {
                store.analyze(next) { progress -> setStatus(next.id, AnalysisStatus.Analyzing(progress)) }
                AnalysisStatus.Ready
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AnalysisStatus.Failed
            }
            setStatus(next.id, outcome)
            running = null
            runningSong = null
            schedule()
        }
    }

    private fun setStatus(id: Long, status: AnalysisStatus) {
        _statuses.update { it + (id to status) }
    }
}

/** How full the library's ring is for [status], or null when no ring is shown (ready, failed, unknown). */
fun libraryRingProgress(status: AnalysisStatus?): Float? = when (status) {
    AnalysisStatus.Pending -> 0f
    is AnalysisStatus.Analyzing -> status.progress
    AnalysisStatus.Ready, AnalysisStatus.Failed, null -> null
}
