package com.evemusic.app.analysis.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Real-time spectrum in [bandCount] log-spaced bands, lows first, each 0..1.
 *
 * Samples are pushed one at a time (mono). Every half window it runs an FFT, measures
 * each band in decibels and compares it with that band's own recent peak, so quiet
 * recordings and thin highs still move the whole edge. Runs on the audio thread:
 * no allocation per sample, one small array per analysis.
 */
class SpectrumAnalyzer(
    val bandCount: Int = 48,
    private val fftSize: Int = 1024,
    private val minHz: Float = 45f,
    private val maxHz: Float = 14_000f,
    /** How far below a band's recent peak still shows, in dB. */
    private val rangeDb: Float = 30f,
    /** How fast a band's remembered peak falls, in dB per second. */
    private val peakFallDbPerSecond: Float = 4f,
    /** Below this a band counts as silence, whatever its recent peak. */
    private val silenceDb: Float = -90f,
) {
    init {
        require(fftSize > 0 && fftSize and (fftSize - 1) == 0) { "fftSize must be a power of two" }
    }

    private val hop = fftSize / 2
    private val window = FloatArray(fftSize) { (0.5 - 0.5 * cos(2 * PI * it / (fftSize - 1))).toFloat() }
    private val ring = FloatArray(fftSize)
    private var ringPos = 0
    private var sinceLast = 0
    private val re = FloatArray(fftSize)
    private val im = FloatArray(fftSize)
    private val peaks = FloatArray(bandCount) { Float.NEGATIVE_INFINITY }
    private var bandBins = IntArray(bandCount + 1)
    private var hopSeconds = hop / 44_100f

    /** The latest levels. A new array per analysis, so readers on other threads see a whole frame. */
    @Volatile
    var bands: FloatArray = FloatArray(bandCount)
        private set

    fun configure(sampleRateHz: Int) {
        val binHz = sampleRateHz.toFloat() / fftSize
        val top = minOf(maxHz, sampleRateHz / 2f)
        bandBins = IntArray(bandCount + 1) { i ->
            val hz = minHz * (top / minHz).pow(i.toFloat() / bandCount)
            (hz / binHz).toInt().coerceIn(1, fftSize / 2)
        }
        hopSeconds = hop.toFloat() / sampleRateHz
        reset()
    }

    /** Adds one sample; true when it completed a new analysis in [bands]. */
    fun push(sample: Float): Boolean {
        ring[ringPos] = sample
        ringPos = (ringPos + 1) % fftSize
        if (++sinceLast < hop) return false
        sinceLast = 0
        analyze()
        return true
    }

    fun reset() {
        ring.fill(0f)
        ringPos = 0
        sinceLast = 0
        peaks.fill(Float.NEGATIVE_INFINITY)
        bands = FloatArray(bandCount)
    }

    private fun analyze() {
        for (i in 0 until fftSize) {
            re[i] = ring[(ringPos + i) % fftSize] * window[i]
            im[i] = 0f
        }
        fft(re, im)
        val fall = peakFallDbPerSecond * hopSeconds
        val next = FloatArray(bandCount)
        for (b in 0 until bandCount) {
            val from = bandBins[b]
            val to = max(bandBins[b + 1], from + 1)
            var power = 0f
            for (k in from until to) power = max(power, re[k] * re[k] + im[k] * im[k])
            val db = if (power > 0f) 10f * log10(power / (fftSize * fftSize / 4f)) else Float.NEGATIVE_INFINITY
            if (db < silenceDb) {
                peaks[b] -= fall
                continue
            }
            peaks[b] = max(db, peaks[b] - fall)
            next[b] = (1f - (peaks[b] - db) / rangeDb).coerceIn(0f, 1f)
        }
        bands = next
    }
}

/** In-place iterative radix-2 FFT. */
private fun fft(re: FloatArray, im: FloatArray) {
    val n = re.size
    var j = 0
    for (i in 1 until n) {
        var bit = n shr 1
        while (j and bit != 0) {
            j = j xor bit
            bit = bit shr 1
        }
        j = j xor bit
        if (i < j) {
            re[i] = re[j].also { re[j] = re[i] }
            im[i] = im[j].also { im[j] = im[i] }
        }
    }
    var len = 2
    while (len <= n) {
        val angle = -2 * PI / len
        val wRe = cos(angle).toFloat()
        val wIm = sin(angle).toFloat()
        for (start in 0 until n step len) {
            var curRe = 1f
            var curIm = 0f
            for (k in 0 until len / 2) {
                val a = start + k
                val b = a + len / 2
                val tRe = re[b] * curRe - im[b] * curIm
                val tIm = re[b] * curIm + im[b] * curRe
                re[b] = re[a] - tRe
                im[b] = im[a] - tIm
                re[a] += tRe
                im[a] += tIm
                val nextRe = curRe * wRe - curIm * wIm
                curIm = curRe * wIm + curIm * wRe
                curRe = nextRe
            }
        }
        len = len shl 1
    }
}

/** Eases each band toward its live level: quick to rise, slower to fall, so spikes flick instead of flicker. */
class BandSmoother(
    private val attackPerSecond: Float = 30f,
    private val releasePerSecond: Float = 7f,
) {
    var values: FloatArray = FloatArray(0)
        private set

    fun step(target: FloatArray, dtSeconds: Float): FloatArray {
        if (values.size != target.size) values = FloatArray(target.size)
        val rise = 1f - exp(-attackPerSecond * dtSeconds)
        val fall = 1f - exp(-releasePerSecond * dtSeconds)
        val next = FloatArray(target.size)
        for (i in target.indices) {
            val v = values[i]
            next[i] = v + (target[i] - v) * if (target[i] > v) rise else fall
        }
        values = next
        return next
    }
}
