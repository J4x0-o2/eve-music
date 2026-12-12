package com.evemusic.app.playback.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.evemusic.app.playback.domain.PlayPauseMorph

/** Pause bars that morph into a play triangle and back, with rounded corners. */
@Composable
fun PlayPauseGlyph(isPlaying: Boolean, color: Color, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(
        targetValue = if (isPlaying) 0f else 1f,
        animationSpec = tween(MORPH_MS, easing = FastOutSlowInEasing),
        label = "playPause",
    )
    Canvas(modifier) {
        val unit = size.minDimension / GLYPH_BOX
        val stroke = Stroke(width = CORNER_ROUNDING * unit, join = StrokeJoin.Round)
        for (shape in PlayPauseMorph.shapes(progress)) {
            val path = Path().apply {
                shape.forEachIndexed { i, p -> if (i == 0) moveTo(p.x * unit, p.y * unit) else lineTo(p.x * unit, p.y * unit) }
                close()
            }
            drawPath(path, color)
            // A round-joined outline of the same color softens every corner.
            drawPath(path, color, style = stroke)
        }
    }
}

private const val MORPH_MS = 240
private const val GLYPH_BOX = 24f
private const val CORNER_ROUNDING = 2f
