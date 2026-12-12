package com.evemusic.app.glow.domain

import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.SectionKind
import kotlin.math.exp
import kotlin.math.min

private const val BEAMS_REST = 0.6f
private const val BEAMS_PULSE = 0.4f
private const val BURST_DECAY_MS = 1000f

/** Past this, a long drop keeps going without the beams: they would stop feeling like a moment. */
private const val BEAMS_MAX_MS = 15_000L
private const val BEAMS_FADE_MS = 1_000L

private const val STROBE_MS = 450L
private const val STROBE_FLICKER_MS = 70L

/**
 * The light reserved for drops: [beams] is the strength of the white party beams behind
 * the cover, [flash] how far the screen brightness is pushed toward full, [peak] a white
 * flash of the screen on each kick (all 0..1), and [strobe] whether it blinks white now.
 */
data class DropLight(val beams: Float, val flash: Float, val strobe: Boolean = false, val peak: Float = 0f) {
    companion object {
        val Off = DropLight(0f, 0f)
    }
}

/**
 * Drop light at [positionMs]: nothing outside a drop, not even as the build-up peaks,
 * so the beams land with the drop instead of fading in. The drop opens with a brief
 * strobe; the screen stays at full brightness and flashes on each kick of the live beat
 * [pulse] for as long as the drop lasts. The beams pulse with the beat for at most
 * 15 seconds, fading over the last one. Without an analysis, off.
 */
fun dropLight(map: EnergyMap?, positionMs: Long, pulse: Float): DropLight {
    val section = map?.sectionAt(positionMs) ?: return DropLight.Off
    if (section.kind != SectionKind.DROP) return DropLight.Off
    val sinceMs = positionMs - section.startMs
    val burst = exp(-sinceMs / BURST_DECAY_MS)
    val left = ((BEAMS_MAX_MS - sinceMs).toFloat() / BEAMS_FADE_MS).coerceIn(0f, 1f)
    val beams = min(1f, BEAMS_REST + BEAMS_PULSE * pulse.coerceIn(0f, 1f) + burst) * left
    val strobe = sinceMs < STROBE_MS && (sinceMs / STROBE_FLICKER_MS) % 2 == 0L
    return DropLight(beams, flash = 1f, strobe = strobe, peak = pulse.coerceIn(0f, 1f))
}
