package com.evemusic.app.glow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evemusic.app.glow.domain.RoundedRectOutline
import com.evemusic.app.glow.domain.bandLevelAt
import com.evemusic.app.glow.domain.EdgeStyle
import com.evemusic.app.glow.domain.barLength
import com.evemusic.app.glow.domain.needleLength

private const val NEEDLES_PER_QUARTER = 64
private const val BARS_PER_QUARTER = 30
private val BAR_WIDTH = 4.dp
/** EQ bars stand this far off the cover. */
private val BAR_GAP = 8.dp

/** How far the inner light reaches into the cover, relative to the outer spikes. */
private const val INWARD_REACH = 0.35f

/**
 * The live spectrum as light coming out of the cover's edge, following the rounded square:
 * lows on the sides, highs on top and bottom, mirrored. [style] picks sharp needles or
 * equalizer bars. Drawn twice, once wide and blurred (the glow) and once nearly sharp.
 * This composable is [coverSize] plus [margin] on each side; light reaches up to [maxSpike].
 */
@Composable
fun ReactiveEdgeLight(
    frame: State<GlowFrame>,
    style: EdgeStyle,
    coverSize: Dp,
    cornerRadius: Dp,
    margin: Dp,
    maxSpike: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val outline = rememberOutline(coverSize, cornerRadius, if (style == EdgeStyle.NEEDLES) NEEDLES_PER_QUARTER else BARS_PER_QUARTER)
    val paths = remember { listOf(Path(), Path()) }
    val maxSpikePx = with(density) { maxSpike.toPx() }
    val glowBlur = with(density) { 22.dp.toPx() }
    val spikeBlur = with(density) { 1.dp.toPx() }
    val barGapPx = with(density) { BAR_GAP.toPx() }
    val barStroke = with(density) { Stroke(width = BAR_WIDTH.toPx(), cap = StrokeCap.Round) }
    // Needles are half as wide as the spacing between them, so their tips stay sharp.
    val needleHalfWidth = outline.step * 0.42f

    Box(modifier = modifier.size(coverSize + margin * 2)) {
        for ((layer, blur, strength) in listOf(Triple(0, glowBlur, 0.55f), Triple(1, spikeBlur, 0.85f))) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(blur, blur, TileMode.Decal)
                        alpha = (strength + (1f - strength) * frame.value.intensity).coerceIn(0f, 1f)
                    },
            ) {
                val f = frame.value
                if (f.bands.isEmpty()) return@Canvas
                val center = Offset(size.width / 2f, size.height / 2f)
                val path = paths[layer]
                path.reset()
                for (i in 0 until outline.size) {
                    val level = bandLevelAt(f.bands, outline.t[i])
                    val x = center.x + outline.x[i]
                    val y = center.y + outline.y[i]
                    val nx = outline.nx[i]
                    val ny = outline.ny[i]
                    if (style == EdgeStyle.NEEDLES) {
                        val reach = needleLength(level, f.intensity, outline.k[i], maxSpikePx)
                        // Base along the edge (tangent = normal turned 90°), tip straight out.
                        path.moveTo(x + ny * needleHalfWidth, y - nx * needleHalfWidth)
                        path.lineTo(x + nx * reach, y + ny * reach)
                        path.lineTo(x - ny * needleHalfWidth, y + nx * needleHalfWidth)
                        path.close()
                    } else {
                        val reach = barLength(level, f.intensity, maxSpikePx - barGapPx)
                        path.moveTo(x + nx * barGapPx, y + ny * barGapPx)
                        path.lineTo(x + nx * (barGapPx + reach), y + ny * (barGapPx + reach))
                    }
                }
                if (style == EdgeStyle.NEEDLES) drawPath(path, edgeBrush(f, center)) else drawPath(path, edgeBrush(f, center), style = barStroke)
            }
        }
    }
}

/**
 * The same light reaching into the cover from its edge, softly, so on loud moments the
 * cover itself seems lit from its border. Sized exactly as the cover; draw it on top of it.
 */
@Composable
fun InnerEdgeLight(
    frame: State<GlowFrame>,
    coverSize: Dp,
    cornerRadius: Dp,
    maxSpike: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val outline = rememberOutline(coverSize, cornerRadius, NEEDLES_PER_QUARTER)
    val path = remember { Path() }
    val maxReachPx = with(density) { maxSpike.toPx() } * INWARD_REACH
    val cornerPx = with(density) { cornerRadius.toPx() }
    val blur = with(density) { 8.dp.toPx() }

    Canvas(
        modifier = modifier
            .size(coverSize)
            .graphicsLayer {
                clip = true
                shape = RoundedCornerShape(cornerRadius)
                renderEffect = BlurEffect(blur, blur, TileMode.Decal)
                alpha = (0.1f + 0.4f * frame.value.intensity).coerceIn(0f, 1f)
            },
    ) {
        val f = frame.value
        if (f.bands.isEmpty()) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        path.reset()
        path.fillType = PathFillType.EvenOdd
        path.addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(cornerPx)))
        for (i in 0 until outline.size) {
            val reach = needleLength(bandLevelAt(f.bands, outline.t[i]), f.intensity, outline.k[i], maxReachPx)
            val x = center.x + outline.x[i] - outline.nx[i] * reach
            val y = center.y + outline.y[i] - outline.ny[i] * reach
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, edgeBrush(f, center))
    }
}

@Composable
private fun rememberOutline(coverSize: Dp, cornerRadius: Dp, pointsPerQuarter: Int): RoundedRectOutline {
    val density = LocalDensity.current
    return remember(coverSize, cornerRadius, density, pointsPerQuarter) {
        val half = with(density) { coverSize.toPx() } / 2f
        RoundedRectOutline(half, half, with(density) { cornerRadius.toPx() }, pointsPerQuarter)
    }
}

/** Lows' color on the sides, highs' color on top and bottom, blended around the edge. */
private fun edgeBrush(frame: GlowFrame, center: Offset) = Brush.sweepGradient(
    0f to frame.lowColor,
    0.25f to frame.highColor,
    0.5f to frame.lowColor,
    0.75f to frame.highColor,
    1f to frame.lowColor,
    center = center,
)
