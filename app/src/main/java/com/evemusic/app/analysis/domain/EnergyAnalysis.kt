package com.evemusic.app.analysis.domain

import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/** Collects PCM samples and returns the RMS of each fixed-length window. */
class RmsAccumulator(sampleRate: Int, windowMs: Int, channels: Int = 1) {
    private val windowSize = (sampleRate.toLong() * channels * windowMs / 1000).toInt().coerceAtLeast(1)
    private val result = ArrayList<Float>()
    private var sumSquares = 0.0
    private var count = 0

    fun add(samples: FloatArray, size: Int) {
        for (i in 0 until size) {
            val s = samples[i]
            sumSquares += s * s
            if (++count == windowSize) flushWindow()
        }
    }

    fun finish(): FloatArray {
        if (count >= windowSize / 2) flushWindow()
        return result.toFloatArray()
    }

    private fun flushWindow() {
        result += sqrt(sumSquares / count).toFloat()
        sumSquares = 0.0
        count = 0
    }
}

private const val SILENCE_RMS = 1e-4f
private const val MIN_DYNAMIC_RANGE_DB = 6f
private const val FALLBACK_RANGE_DB = 24f

/**
 * Turns raw RMS windows into a normalized energy map. Power is averaged over ~0.4 s first,
 * so individual kicks do not dominate, then converted to decibels and mapped to 0..1
 * between the song's quiet floor (10th percentile) and its peak (99th percentile).
 */
fun buildEnergyMap(rms: FloatArray, windowMs: Int): EnergyMap {
    if (rms.isEmpty() || rms.max() < SILENCE_RMS) {
        return EnergyMap(windowMs, FloatArray(rms.size))
    }
    val power = FloatArray(rms.size) { rms[it] * rms[it] }
    val sustained = movingAverage(power, windows(0.4f, windowMs))
    val silencePower = SILENCE_RMS * SILENCE_RMS
    val db = FloatArray(rms.size) { 10f * log10(max(sustained[it], silencePower)) }
    val hi = percentile(db, 0.99f)
    var lo = percentile(db, 0.10f)
    if (hi - lo < MIN_DYNAMIC_RANGE_DB) lo = hi - FALLBACK_RANGE_DB
    val levels = FloatArray(db.size) { ((db[it] - lo) / (hi - lo)).coerceIn(0f, 1f) }
    return EnergyMap(windowMs, levels)
}

// Section detection thresholds, on the 0..1 energy scale.
private const val DROP_MIN_LEVEL = 0.8f
private const val DROP_MIN_JUMP = 0.12f
private const val DROP_MIN_SUSTAIN = 0.7f
private const val DROP_EXIT_LEVEL = 0.55f
private const val BUILD_UP_MIN_RISE = 0.2f
private const val BREAKDOWN_MAX_LEVEL = 0.45f

/**
 * Finds drops (sudden sustained bursts), the build-ups rising into them and the
 * breakdowns after them. Everything else is CALM. Sections cover the whole song.
 */
fun detectSections(levels: FloatArray, windowMs: Int): List<Section> {
    val n = levels.size
    if (n == 0) return emptyList()
    val w = { seconds: Float -> windows(seconds, windowMs) }
    val slow = movingAverage(levels, w(2f))
    val found = mutableListOf<Pair<IntRange, SectionKind>>()

    var i = w(2f)
    while (i < n) {
        if (isDropStart(levels, i, w)) {
            val start = steepestRise(levels, (i - w(1f)).coerceAtLeast(1), (i + w(0.5f)).coerceAtMost(n - 1))
            val end = dropEnd(slow, start + w(2f), w(1.5f))
            val previousEnd = found.lastOrNull()?.first?.last?.plus(1) ?: 0
            buildUpStart(slow, start, previousEnd, w)?.let { found += (it until start) to SectionKind.BUILD_UP }
            found += (start until end) to SectionKind.DROP
            breakdownEnd(slow, end, w)?.let { found += (end until it) to SectionKind.BREAKDOWN }
            i = (found.last().first.last + 1).coerceAtLeast(end)
        } else {
            i++
        }
    }
    return fillWithCalm(found, n, windowMs)
}

private fun isDropStart(f: FloatArray, i: Int, w: (Float) -> Int): Boolean {
    if (f[i] < DROP_MIN_LEVEL) return false
    // A drop has to sustain: the last seconds of a song cannot start one.
    if (i + w(4f) >= f.size) return false
    val before = f.minOfRange(i - w(2f), i)
    if (f[i] - before < DROP_MIN_JUMP) return false
    return f.meanOfRange(i, i + w(4f)) >= DROP_MIN_SUSTAIN
}

private fun steepestRise(f: FloatArray, from: Int, to: Int): Int =
    (from..to).maxByOrNull { f[it] - f[it - 1] } ?: from

private fun dropEnd(slow: FloatArray, from: Int, hold: Int): Int {
    var j = from.coerceAtMost(slow.size)
    while (j < slow.size) {
        if (slow[j] < DROP_EXIT_LEVEL && slow.maxOfRange(j, j + hold) < DROP_EXIT_LEVEL) return j
        j++
    }
    return slow.size
}

private fun buildUpStart(slow: FloatArray, dropStart: Int, notBefore: Int, w: (Float) -> Int): Int? {
    val from = (dropStart - w(20f)).coerceAtLeast(notBefore)
    val to = dropStart - w(0.5f)
    if (to - from < w(3f)) return null
    val min = slow.minOfRange(from, to)
    if (slow[to] - min < BUILD_UP_MIN_RISE) return null
    val start = (to downTo from).first { slow[it] <= min + 0.02f }
    return start.takeIf { dropStart - it >= w(3f) }
}

/** A breakdown must turn quiet within a moment of the drop ending, and stay quiet for a few seconds. */
private fun breakdownEnd(slow: FloatArray, dropEnd: Int, w: (Float) -> Int): Int? {
    if (dropEnd >= slow.size) return null
    val quietFrom = (dropEnd until (dropEnd + w(1.5f)).coerceAtMost(slow.size))
        .firstOrNull { slow[it] < BREAKDOWN_MAX_LEVEL } ?: return null
    var j = quietFrom
    while (j < slow.size && slow[j] < BREAKDOWN_MAX_LEVEL) j++
    return j.takeIf { it - quietFrom >= w(3f) }
}

private fun fillWithCalm(found: List<Pair<IntRange, SectionKind>>, n: Int, windowMs: Int): List<Section> {
    val ms = { index: Int -> index.toLong() * windowMs }
    val sections = mutableListOf<Section>()
    var cursor = 0
    for ((range, kind) in found.sortedBy { it.first.first }) {
        val start = range.first.coerceAtLeast(cursor)
        val end = range.last + 1
        if (end <= start) continue
        if (start > cursor) sections += Section(ms(cursor), ms(start), SectionKind.CALM)
        sections += Section(ms(start), ms(end), kind)
        cursor = end
    }
    if (cursor < n) sections += Section(ms(cursor), ms(n), SectionKind.CALM)
    return sections
}

internal fun windows(seconds: Float, windowMs: Int): Int = (seconds * 1000 / windowMs).toInt().coerceAtLeast(1)

internal fun movingAverage(values: FloatArray, size: Int): FloatArray {
    if (size <= 1 || values.isEmpty()) return values.copyOf()
    val prefix = DoubleArray(values.size + 1)
    for (i in values.indices) prefix[i + 1] = prefix[i] + values[i]
    val half = size / 2
    return FloatArray(values.size) { i ->
        val from = (i - half).coerceAtLeast(0)
        val to = (i + half + 1).coerceAtMost(values.size)
        ((prefix[to] - prefix[from]) / (to - from)).toFloat()
    }
}

private fun percentile(values: FloatArray, p: Float): Float {
    val sorted = values.sortedArray()
    return sorted[((sorted.size - 1) * p).toInt()]
}

private fun FloatArray.minOfRange(from: Int, to: Int): Float {
    var m = Float.MAX_VALUE
    for (k in from.coerceAtLeast(0)..to.coerceAtMost(size - 1)) m = minOf(m, this[k])
    return m
}

private fun FloatArray.maxOfRange(from: Int, to: Int): Float {
    var m = -Float.MAX_VALUE
    for (k in from.coerceAtLeast(0)..to.coerceAtMost(size - 1)) m = maxOf(m, this[k])
    return m
}

private fun FloatArray.meanOfRange(from: Int, to: Int): Float {
    val a = from.coerceAtLeast(0)
    val b = to.coerceAtMost(size - 1)
    if (b < a) return 0f
    var sum = 0f
    for (k in a..b) sum += this[k]
    return sum / (b - a + 1)
}
