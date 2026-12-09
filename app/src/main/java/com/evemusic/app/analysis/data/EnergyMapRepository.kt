package com.evemusic.app.analysis.data

import android.util.Log
import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.buildEnergyMap
import com.evemusic.app.library.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.measureTimeMillis

/** Energy maps per song: computed once by decoding the file, then read from disk. */
class EnergyMapRepository(
    private val decoder: PcmEnergyDecoder,
    private val cacheDir: File,
) {
    suspend fun energyMapFor(song: Song): EnergyMap = withContext(Dispatchers.Default) {
        val file = File(cacheDir, "${song.id}_${song.durationMs}_v$FORMAT_VERSION.energy")
        readCached(file)?.let { return@withContext it }

        lateinit var map: EnergyMap
        val elapsed = measureTimeMillis {
            map = buildEnergyMap(decoder.rmsWindows(song.contentUri, WINDOW_MS), WINDOW_MS)
        }
        Log.i(TAG, "Analyzed '${song.title}' in ${elapsed}ms: ${map.sections.joinToString { "${it.kind} ${it.startMs / 1000.0}-${it.endMs / 1000.0}s" }}")
        runCatching {
            cacheDir.mkdirs()
            // Drop maps of this song from older analysis versions or older file contents.
            cacheDir.listFiles { f -> f.name.startsWith("${song.id}_") && f.name != file.name }?.forEach { it.delete() }
            file.writeBytes(map.encode())
        }.onFailure { Log.w(TAG, "Could not cache energy map", it) }
        map
    }

    private fun readCached(file: File): EnergyMap? =
        if (file.exists()) runCatching { EnergyMap.decode(file.readBytes()) }.getOrNull() else null

    private companion object {
        const val TAG = "EveAnalysis"
        const val WINDOW_MS = 50
        const val FORMAT_VERSION = 2
    }
}
