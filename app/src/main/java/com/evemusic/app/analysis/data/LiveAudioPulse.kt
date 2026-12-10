package com.evemusic.app.analysis.data

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import com.evemusic.app.analysis.domain.BeatPulseDetector
import com.evemusic.app.analysis.domain.SpectrumAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Taps the PCM that ExoPlayer is about to play and turns it into a beat pulse and a
 * live spectrum. Runs on the audio thread, so it only does cheap math.
 */
@OptIn(UnstableApi::class)
class LiveAudioPulse : TeeAudioProcessor.AudioBufferSink {

    private val detector = BeatPulseDetector()
    private val analyzer = SpectrumAnalyzer()
    private val _pulse = MutableStateFlow(0f)
    val pulse: StateFlow<Float> = _pulse.asStateFlow()

    /** The latest spectrum, lows first, each band 0..1. Safe to read from any thread. */
    val spectrum: FloatArray get() = analyzer.bands

    @Volatile private var encoding = C.ENCODING_PCM_16BIT
    @Volatile private var channels = 2

    /** Set from the main thread; the analyzer is only touched on the audio thread. */
    @Volatile private var spectrumResetPending = false

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.encoding = encoding
        this.channels = channelCount.coerceAtLeast(1)
        detector.reset()
        analyzer.configure(sampleRateHz)
        _pulse.value = 0f
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (spectrumResetPending) {
            spectrumResetPending = false
            analyzer.reset()
        }
        val data = buffer.duplicate().order(ByteOrder.nativeOrder())
        val channelCount = channels
        var sum = 0.0
        var count = 0
        // Each frame is averaged to mono for the spectrum; every sample counts toward the loudness.
        fun frames(next: () -> Float, remaining: () -> Int) {
            while (remaining() >= channelCount) {
                var mono = 0f
                repeat(channelCount) {
                    val s = next()
                    sum += s * s
                    mono += s
                }
                count += channelCount
                analyzer.push(mono / channelCount)
            }
        }
        when (encoding) {
            C.ENCODING_PCM_FLOAT -> data.asFloatBuffer().let { floats -> frames({ floats.get() }, { floats.remaining() }) }
            C.ENCODING_PCM_16BIT -> data.asShortBuffer().let { shorts -> frames({ shorts.get() / 32768f }, { shorts.remaining() }) }
            else -> return
        }
        if (count == 0) return
        detector.onBlock(sqrt(sum / count).toFloat())
        _pulse.value = detector.pulse
    }

    /** Called when playback pauses so the glow does not freeze mid-pulse. */
    fun settle() {
        detector.reset()
        spectrumResetPending = true
        _pulse.value = 0f
    }
}
