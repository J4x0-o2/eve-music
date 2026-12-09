package com.evemusic.app.analysis.data

import android.util.Log
import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.EnergyMapStore
import com.evemusic.app.analysis.domain.buildEnergyMap
import com.evemusic.app.library.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.measureTimeMillis

/**
 * Energy maps per song, computed once by decoding the file and kept in the app's
 * internal storage ([storageDir], under `files/`), so they survive restarts and
 * Android's "clear cache". They go away only with the app's data.
 */
class EnergyMapRepository(
    private val decoder: PcmEnergyDecoder,
    private val storageDir: File,
) : EnergyMapStore {

    override fun isAnalyzed(song: Song): Boolean = fileFor(song).exists()

    override suspend fun analyze(song: Song, onProgress: (Float) -> Unit): EnergyMap = withContext(Dispatchers.Default) {
        lateinit var map: EnergyMap
        val elapsed = measureTimeMillis {
            map = buildEnergyMap(decoder.rmsWindows(song.contentUri, WINDOW_MS, onProgress), WINDOW_MS)
        }
        Log.i(TAG, "Analyzed '${song.title}' in ${elapsed}ms: ${map.sections.joinToString { "${it.kind} ${it.startMs / 1000.0}-${it.endMs / 1000.0}s" }}")
        val file = fileFor(song)
        runCatching {
            storageDir.mkdirs()
            // Drop maps of this song from older analysis versions or older file contents.
            storageDir.listFiles { f -> f.name.startsWith("${song.id}_") && f.name != file.name }?.forEach { it.delete() }
            file.writeBytes(map.encode())
        }.onFailure { Log.w(TAG, "Could not store energy map", it) }
        map
    }

    override suspend fun load(song: Song): EnergyMap? = withContext(Dispatchers.IO) {
        val file = fileFor(song)
        if (file.exists()) runCatching { EnergyMap.decode(file.readBytes()) }.getOrNull() else null
    }

    private fun fileFor(song: Song) = File(storageDir, "${song.id}_${song.durationMs}_v$FORMAT_VERSION.energy")

    private companion object {
        const val TAG = "EveAnalysis"
        const val WINDOW_MS = 50
        const val FORMAT_VERSION = 2
    }
}
