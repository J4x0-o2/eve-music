package com.evemusic.app.glow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.evemusic.app.analysis.domain.BandSmoother
import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.analysis.domain.LiveTimeline
import com.evemusic.app.glow.domain.DropLight
import com.evemusic.app.glow.domain.GlowColorMode
import com.evemusic.app.glow.domain.dropLight
import com.evemusic.app.glow.domain.GlowSmoother
import com.evemusic.app.glow.domain.PulseWaves
import com.evemusic.app.glow.domain.glowTarget
import com.evemusic.app.glow.domain.coverHeatColor
import com.evemusic.app.glow.domain.heatColor
import com.evemusic.app.playback.domain.PlaybackState

/**
 * The glow to draw on one frame: [color] at the hot core next to the cover, [haloColor] in
 * the wide halo. The reactive edge uses [bands] (live spectrum, lows first, 0..1),
 * [lowColor] where the lows show (the sides) and [highColor] where the highs show (top and bottom).
 * During drops, [beams] lights the white beams behind the cover and [flash] brightens the
 * screen (both 0..1), [strobe] blinks it white and [peak] flashes it on each kick;
 * [timeSeconds] keeps the beams moving.
 * [pulse] is the live beat (0..1) and [waves] the kicks' waves of light for the Pulse edge.
 */
data class GlowFrame(
    val intensity: Float,
    val color: Color,
    val haloColor: Color = color,
    val bands: FloatArray = FloatArray(0),
    val lowColor: Color = color,
    val highColor: Color = color,
    val beams: Float = 0f,
    val flash: Float = 0f,
    val timeSeconds: Float = 0f,
    val strobe: Boolean = false,
    val peak: Float = 0f,
    val pulse: Float = 0f,
    val waves: List<PulseWaves.Wave> = emptyList(),
    val waveLifeSeconds: Float = 1f,
) {
    companion object {
        val Rest = GlowFrame(0f, Color(heatColor(0f)))
    }
}

/**
 * Turns off what the user switched off: [coverGlow] the halo, reactive edge and pulse, [dropLights]
 * the beams. The screen strobe and kick flashes belong to the brightness setting and stay.
 */
fun GlowFrame.withLights(coverGlow: Boolean, dropLights: Boolean): GlowFrame {
    if (coverGlow && dropLights) return this
    var f = this
    if (!coverGlow) f = f.copy(intensity = 0f, bands = FloatArray(0), pulse = 0f, waves = emptyList())
    if (!dropLights) f = f.copy(beams = 0f)
    return f
}

/** The halo keeps its hue at the peak so the drop reads as light, not as a grey wash. */
private const val HALO_MAX_HEAT = 0.8f

private const val PAUSED_GLOW = 0.08f

/**
 * Recomputes the glow on every display frame. Playback position is extrapolated
 * between player updates, so the glow stays in time with the music.
 */
@Composable
fun rememberGlowFrame(
    playback: PlaybackState,
    energyMap: EnergyMap?,
    /** The live analysis for a playback position in ms, already aligned to what is audible. */
    live: (Long) -> LiveTimeline.Frame?,
    colorMode: GlowColorMode,
    coverColors: CoverColors?,
): State<GlowFrame> {
    val frame = remember { mutableStateOf(GlowFrame.Rest) }
    val currentPlayback by rememberUpdatedState(playback)
    val currentMap by rememberUpdatedState(energyMap)
    val currentMode by rememberUpdatedState(colorMode)
    val currentCoverColors by rememberUpdatedState(coverColors)
    val currentLive by rememberUpdatedState(live)

    LaunchedEffect(Unit) {
        val smoother = GlowSmoother()
        val bandSmoother = BandSmoother()
        // Beams land at once with the drop and fade briefly when it ends.
        val beamSmoother = GlowSmoother(attackPerSecond = 60f, releasePerSecond = 5f)
        val pulseWaves = PulseWaves()
        // Full brightness lands with the drop and eases back down once it is over.
        val flashSmoother = GlowSmoother(attackPerSecond = 30f, releasePerSecond = 1.5f)
        var lastFrameNanos = 0L
        var anchorPositionMs = -1L
        var anchorNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val state = currentPlayback
                if (state.positionMs != anchorPositionMs) {
                    anchorPositionMs = state.positionMs
                    anchorNanos = now
                }
                val positionMs = if (state.isPlaying) anchorPositionMs + (now - anchorNanos) / 1_000_000 else state.positionMs
                val liveFrame = if (state.isPlaying) currentLive(positionMs) else null
                val target = if (state.isPlaying) glowTarget(currentMap, positionMs, liveFrame?.pulse ?: 0f) else PAUSED_GLOW
                val dt = if (lastFrameNanos == 0L) 1f / 60f else ((now - lastFrameNanos) / 1e9f).coerceAtMost(0.1f)
                lastFrameNanos = now
                val intensity = smoother.step(target, dt)
                // Paused or not analyzed yet: the edge settles instead of freezing on the last spectrum.
                val bands = bandSmoother.step(liveFrame?.bands ?: FloatArray(bandSmoother.values.size), dt)
                val coverColors = currentCoverColors
                val cover = coverColors.takeIf { currentMode == GlowColorMode.FROM_COVER_ART }
                val whiten = intensity * intensity * 0.35f
                val light = if (state.isPlaying) dropLight(currentMap, positionMs, liveFrame?.pulse ?: 0f) else DropLight.Off
                val beams = beamSmoother.step(light.beams, dt)
                val time = ((now / 1_000_000L) % 600_000L) / 1000f
                val pulse = liveFrame?.pulse ?: 0f
                val waves = pulseWaves.step(pulse, dt)
                val colored = if (cover == null && coverColors != null) {
                    // By intensity, from the cover: its own color when calm, contrast as it rises.
                    val base = coverColors.low.toArgb()
                    val accent = coverColors.high.toArgb()
                    fun heat(x: Float) = Color(coverHeatColor(x, base, accent))
                    GlowFrame(
                        intensity,
                        color = heat(intensity),
                        haloColor = heat(minOf(intensity, HALO_MAX_HEAT)),
                        bands = bands,
                        lowColor = heat(intensity * 0.85f),
                        highColor = heat(minOf(1f, intensity + 0.2f)),
                    )
                } else if (cover != null) {
                    GlowFrame(
                        intensity,
                        color = lerp(cover.low, Color.White, whiten),
                        haloColor = cover.low,
                        bands = bands,
                        lowColor = lerp(cover.low, Color.White, whiten),
                        highColor = lerp(cover.high, Color.White, whiten),
                    )
                } else {
                    GlowFrame(
                        intensity,
                        color = Color(heatColor(intensity)),
                        haloColor = Color(heatColor(minOf(intensity, HALO_MAX_HEAT))),
                        bands = bands,
                        lowColor = Color(heatColor(intensity * 0.85f)),
                        highColor = Color(heatColor(minOf(1f, intensity + 0.2f))),
                    )
                }
                // Drop light and pulse apply whatever the color mode.
                frame.value = colored.copy(
                    beams = beams,
                    flash = flashSmoother.step(light.flash, dt),
                    timeSeconds = time,
                    strobe = light.strobe,
                    peak = light.peak,
                    pulse = pulse,
                    waves = waves,
                    waveLifeSeconds = pulseWaves.lifeSeconds,
                )
            }
        }
    }
    return frame
}
