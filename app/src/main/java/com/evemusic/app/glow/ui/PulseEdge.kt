package com.evemusic.app.glow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** A wave starts just outside the cover, as wide as this share of it. */
private const val WAVE_START = 1.15f

/** How fast a wave grows, in cover widths per second, when calm and at full intensity. */
private const val WAVE_SPEED_CALM = 0.55f
private const val WAVE_SPEED_FULL = 1.0f

/** At most this much white is added to the cover on a kick. */
private const val COVER_FLASH = 0.35f

/**
 * Soft round waves of light leaving the cover, one per kick, in the cover's color. They
 * grow and fade; louder songs send them further. Draw behind the cover; it spills past
 * this composable, which is the size of the cover.
 */
@Composable
fun PulseWavesLight(frame: State<GlowFrame>, coverSize: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(coverSize)) {
        val f = frame.value
        val center = Offset(size.width / 2f, size.height / 2f)
        val speed = WAVE_SPEED_CALM + (WAVE_SPEED_FULL - WAVE_SPEED_CALM) * f.intensity
        for (wave in f.waves) {
            val life = (1f - wave.ageSeconds / f.waveLifeSeconds).coerceIn(0f, 1f)
            val alpha = (0.9f * life * life * wave.strength * (0.3f + 0.7f * f.intensity)).coerceIn(0f, 1f)
            if (alpha < 0.01f) continue
            val radius = size.width * (WAVE_START + wave.ageSeconds * speed) / 2f
            val color = f.lowColor
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color.Transparent,
                    0.55f to Color.Transparent,
                    0.8f to color.copy(alpha = alpha),
                    1f to Color.Transparent,
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

/** The cover lighting up for an instant on each kick. Sized and shaped as the cover; draw it on top. */
@Composable
fun CoverFlash(frame: State<GlowFrame>, coverSize: Dp, cornerRadius: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(coverSize).clip(RoundedCornerShape(cornerRadius))) {
        val f = frame.value
        val alpha = COVER_FLASH * f.pulse * (0.4f + 0.6f * f.intensity)
        if (alpha > 0.01f) drawRect(Color.White.copy(alpha = alpha.coerceIn(0f, 1f)), blendMode = BlendMode.Screen)
    }
}
