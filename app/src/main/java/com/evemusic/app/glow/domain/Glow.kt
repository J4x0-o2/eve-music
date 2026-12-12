package com.evemusic.app.glow.domain

import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.SectionKind
import kotlin.math.exp
import kotlin.math.pow

private const val DROP_BURST_DECAY_MS = 900f
/** A drop glows at least this bright from start to end, whatever its measured energy. */
private const val DROP_SUSTAIN = 0.9f
private const val BUILD_UP_FLOOR = 0.25f
private const val BUILD_UP_CEILING = 0.8f
private const val PULSE_WEIGHT = 0.25f
private const val LIVE_ONLY_REST = 0.15f
private const val LIVE_ONLY_PULSE = 0.5f

/**
 * How strongly the cover should glow at [positionMs], before smoothing.
 *
 * - CALM follows the energy, slightly held back.
 * - BUILD_UP rises with its progress, so the glow anticipates the drop.
 * - DROP bursts to full at its start, then stays high until it ends.
 * - BREAKDOWN dims below its energy.
 * The live beat [pulse] adds on top. Without an energy map, only the pulse drives it.
 */
fun glowTarget(map: EnergyMap?, positionMs: Long, pulse: Float): Float {
    if (map == null) return (LIVE_ONLY_REST + LIVE_ONLY_PULSE * pulse).coerceIn(0f, 1f)
    val energy = map.levelAt(positionMs)
    val section = map.sectionAt(positionMs)
    val base = when (section?.kind) {
        SectionKind.BUILD_UP -> {
            val progress = ((positionMs - section.startMs).toFloat() / (section.endMs - section.startMs)).coerceIn(0f, 1f)
            maxOf(energy, BUILD_UP_FLOOR + (BUILD_UP_CEILING - BUILD_UP_FLOOR) * progress.pow(1.5f))
        }
        SectionKind.DROP -> {
            val burst = exp(-(positionMs - section.startMs) / DROP_BURST_DECAY_MS)
            val held = maxOf(energy, DROP_SUSTAIN)
            held + (1f - held) * burst
        }
        SectionKind.BREAKDOWN -> energy * 0.6f
        SectionKind.CALM, null -> energy * 0.75f
    }
    return (base + PULSE_WEIGHT * pulse * (0.4f + 0.6f * energy)).coerceIn(0f, 1f)
}

/** Eases the glow toward its target: quick to flare, slower to fade, like light. */
class GlowSmoother(
    initial: Float = 0f,
    private val attackPerSecond: Float = 24f,
    private val releasePerSecond: Float = 3f,
) {
    var value: Float = initial
        private set

    fun step(target: Float, dtSeconds: Float): Float {
        val rate = if (target > value) attackPerSecond else releasePerSecond
        value += (target - value) * (1f - exp(-rate * dtSeconds))
        return value
    }
}

private val HEAT_STOPS = listOf(
    0f to 0xFF2A4BFF.toInt(),
    0.4f to 0xFF8A3DFF.toInt(),
    0.7f to 0xFFFF3D6E.toInt(),
    0.88f to 0xFFFFB03A.toInt(),
    1f to 0xFFFFF4E0.toInt(),
)

/** "Color by intensity": cool blue when calm, violet and pink as it builds, amber to white-hot at the peak. */
fun heatColor(intensity: Float): Int {
    val x = intensity.coerceIn(0f, 1f)
    val upper = HEAT_STOPS.indexOfFirst { x <= it.first }.coerceAtLeast(1)
    val (p0, c0) = HEAT_STOPS[upper - 1]
    val (p1, c1) = HEAT_STOPS[upper]
    return lerpArgb(c0, c1, (x - p0) / (p1 - p0))
}

internal fun lerpArgb(a: Int, b: Int, t: Float): Int {
    fun channel(shift: Int): Int {
        val ca = (a shr shift) and 0xFF
        val cb = (b shr shift) and 0xFF
        return (ca + (cb - ca) * t + 0.5f).toInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}
