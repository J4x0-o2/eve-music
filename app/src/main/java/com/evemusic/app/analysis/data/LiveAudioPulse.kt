package com.evemusic.app.analysis.data

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.evemusic.app.analysis.domain.BeatPulseDetector
import com.evemusic.app.analysis.domain.LiveTimeline
import com.evemusic.app.analysis.domain.SpectrumAnalyzer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/** Loudness blocks for the beat pulse last about this long (1/40 s, like one decoded MP3 frame). */
private const val PULSE_BLOCKS_PER_SECOND = 40

/**
 * Passes the PCM that ExoPlayer is about to play through unchanged, and turns it into a
 * beat pulse and a live spectrum stamped with the media time they belong to.
 * The player analyzes audio before it is heard, so readers ask [at] for the audible moment.
 * Runs on the playback thread, so it only does cheap math.
 */
@OptIn(UnstableApi::class)
class LiveAudioPulse : BaseAudioProcessor() {

    private val detector = BeatPulseDetector()
    private val analyzer = SpectrumAnalyzer()
    private val timeline = LiveTimeline()

    private var startUs = 0L
    private var frames = 0L
    private var blockSum = 0.0
    private var blockFrames = 0

    /** The live analysis for media time [positionMs], or null if there is none yet. */
    fun at(positionMs: Long): LiveTimeline.Frame? = timeline.at(positionMs * 1000)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        startUs = streamMetadata.positionOffsetUs
        frames = 0
        blockSum = 0.0
        blockFrames = 0
        detector.reset()
        analyzer.configure(inputAudioFormat.sampleRate)
        timeline.clear()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        // An empty input is the shared empty buffer, which is also the empty output: copying would fail.
        if (!inputBuffer.hasRemaining()) return
        analyze(inputBuffer.duplicate().order(ByteOrder.nativeOrder()))
        val output = replaceOutputBuffer(inputBuffer.remaining())
        output.put(inputBuffer)
        output.flip()
    }

    private fun analyze(data: ByteBuffer) {
        val format = inputAudioFormat
        val channels = format.channelCount.coerceAtLeast(1)
        val sampleRate = format.sampleRate
        val framesPerBlock = (sampleRate / PULSE_BLOCKS_PER_SECOND).coerceAtLeast(1)
        // Each frame is averaged to mono for the spectrum; every sample counts toward the loudness.
        fun frames(next: () -> Float, remaining: () -> Int) {
            while (remaining() >= channels) {
                var mono = 0f
                repeat(channels) {
                    val s = next()
                    blockSum += s * s
                    mono += s
                }
                frames++
                if (++blockFrames >= framesPerBlock) {
                    detector.onBlock(sqrt(blockSum / (blockFrames * channels)).toFloat())
                    blockSum = 0.0
                    blockFrames = 0
                }
                if (analyzer.push(mono / channels)) {
                    timeline.record(LiveTimeline.Frame(startUs + frames * 1_000_000 / sampleRate, detector.pulse, analyzer.bands))
                }
            }
        }
        when (format.encoding) {
            C.ENCODING_PCM_FLOAT -> data.asFloatBuffer().let { floats -> frames({ floats.get() }, { floats.remaining() }) }
            C.ENCODING_PCM_16BIT -> data.asShortBuffer().let { shorts -> frames({ shorts.get() / 32768f }, { shorts.remaining() }) }
        }
    }
}
