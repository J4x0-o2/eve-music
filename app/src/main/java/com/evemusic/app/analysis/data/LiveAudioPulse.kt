package com.evemusic.app.analysis.data

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import com.evemusic.app.analysis.domain.BeatPulseDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Taps the PCM that ExoPlayer is about to play and turns it into a beat pulse.
 * Runs on the audio thread, so it only does cheap math.
 */
@OptIn(UnstableApi::class)
class LiveAudioPulse : TeeAudioProcessor.AudioBufferSink {

    private val detector = BeatPulseDetector()
    private val _pulse = MutableStateFlow(0f)
    val pulse: StateFlow<Float> = _pulse.asStateFlow()

    @Volatile private var encoding = C.ENCODING_PCM_16BIT

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.encoding = encoding
        detector.reset()
        _pulse.value = 0f
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        val data = buffer.duplicate().order(ByteOrder.nativeOrder())
        var sum = 0.0
        var count = 0
        when (encoding) {
            C.ENCODING_PCM_FLOAT -> {
                val floats = data.asFloatBuffer()
                while (floats.hasRemaining()) {
                    val s = floats.get()
                    sum += s * s
                    count++
                }
            }
            C.ENCODING_PCM_16BIT -> {
                val shorts = data.asShortBuffer()
                while (shorts.hasRemaining()) {
                    val s = shorts.get() / 32768f
                    sum += s * s
                    count++
                }
            }
            else -> return
        }
        if (count == 0) return
        detector.onBlock(sqrt(sum / count).toFloat())
        _pulse.value = detector.pulse
    }

    /** Called when playback pauses so the glow does not freeze mid-pulse. */
    fun settle() {
        detector.reset()
        _pulse.value = 0f
    }
}
