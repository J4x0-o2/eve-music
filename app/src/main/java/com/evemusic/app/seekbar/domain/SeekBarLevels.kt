package com.evemusic.app.seekbar.domain

import com.evemusic.app.analysis.domain.EnergyMap

/** The two progress bar looks the user can choose from. */
enum class SeekBarStyle {
    /** Bars rise with the song's energy and take the intensity color as they are played. */
    ENERGY,

    /** A symmetric waveform of rounded bars in a fixed color. */
    WAVE,
}

enum class BarAggregate { MEAN, PEAK }

/** Height used for every bar while the song is still being analyzed. */
const val PENDING_BAR_LEVEL = 0.15f

/** Splits the song into [barCount] slices and returns one 0..1 level per slice. */
fun seekBarLevels(map: EnergyMap?, barCount: Int, mode: BarAggregate = BarAggregate.MEAN): FloatArray {
    if (map == null || map.levels.isEmpty()) return FloatArray(barCount) { PENDING_BAR_LEVEL }
    val levels = map.levels
    val n = levels.size
    return FloatArray(barCount) { i ->
        val start = (i.toLong() * n / barCount).toInt()
        val end = ((i + 1).toLong() * n / barCount).toInt()
        if (end <= start) {
            levels[start.coerceAtMost(n - 1)]
        } else when (mode) {
            BarAggregate.MEAN -> {
                var sum = 0f
                for (k in start until end) sum += levels[k]
                sum / (end - start)
            }
            BarAggregate.PEAK -> {
                var max = 0f
                for (k in start until end) max = maxOf(max, levels[k])
                max
            }
        }
    }
}

/** How many bars are behind the playhead: a bar counts once the playhead reaches its middle. */
fun playedBarCount(progress: Float, barCount: Int): Int =
    (progress.coerceIn(0f, 1f) * barCount + 0.5f).toInt().coerceIn(0, barCount)
