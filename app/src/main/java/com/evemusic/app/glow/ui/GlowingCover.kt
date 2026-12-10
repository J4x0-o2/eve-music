package com.evemusic.app.glow.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.evemusic.app.glow.domain.EdgeStyle
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.ui.AlbumArt

/** The soft halo stays as ambient light; the reactive edge carries the music. */
private const val HALO_SHARE = 0.6f

/**
 * Cover art with light coming out of its edges: a soft ambient halo, the live spectrum
 * around the rounded square (needles, or pulses that light the cover and send waves out),
 * and white party beams sweeping from behind it during drops.
 * The composable is larger than the cover by [glowMargin] on each side so the light has room.
 */
@Composable
fun GlowingCover(
    contentUri: String,
    artworkLoader: ArtworkLoader,
    frame: State<GlowFrame>,
    /** Null draws only the soft halo, for covers too small for the reactive edge. */
    edgeStyle: EdgeStyle? = null,
    coverSize: Dp,
    cornerRadius: Dp,
    glowMargin: Dp,
    modifier: Modifier = Modifier,
    breathe: Float = 0.025f,
) {
    val painter = rememberGlowPainter()
    val beamPainter = rememberBeamPainter()
    val maxSpike = glowMargin * 0.8f
    Box(
        modifier = modifier
            .size(coverSize + glowMargin * 2)
            .drawBehind {
                val coverPx = coverSize.toPx()
                val f = frame.value
                with(painter) {
                    drawGlow(
                        frame = f.copy(intensity = f.intensity * HALO_SHARE),
                        boxSize = Size(coverPx, coverPx),
                        cornerPx = cornerRadius.toPx(),
                        maxSpreadPx = glowMargin.toPx(),
                    )
                }
                // Beams only around the full-size cover: over the halo, which would bury them, still behind the cover.
                if (edgeStyle != null) {
                    with(beamPainter) { drawBeams(f.beams, f.pulse, f.timeSeconds, Size(coverPx, coverPx)) }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                val f = frame.value
                // Pulse: the cover beats with each kick on top of its slow breathing.
                val beat = if (edgeStyle == EdgeStyle.PULSE) PULSE_THUMP * f.pulse * (0.4f + 0.6f * f.intensity) else 0f
                val scale = 1f + breathe * f.intensity + beat
                scaleX = scale
                scaleY = scale
            },
            contentAlignment = Alignment.Center,
        ) {
            when (edgeStyle) {
                EdgeStyle.NEEDLES -> ReactiveEdgeLight(frame = frame, coverSize = coverSize, cornerRadius = cornerRadius, margin = glowMargin, maxSpike = maxSpike)
                EdgeStyle.PULSE -> PulseWavesLight(frame = frame, coverSize = coverSize)
                null -> Unit
            }
            AlbumArt(contentUri = contentUri, loader = artworkLoader, size = coverSize, cornerRadius = cornerRadius)
            when (edgeStyle) {
                EdgeStyle.NEEDLES -> InnerEdgeLight(frame = frame, coverSize = coverSize, cornerRadius = cornerRadius, maxSpike = maxSpike)
                EdgeStyle.PULSE -> CoverFlash(frame = frame, coverSize = coverSize, cornerRadius = cornerRadius)
                null -> Unit
            }
        }
    }
}

/** How much the cover grows on a full kick with the Pulse edge. */
private const val PULSE_THUMP = 0.035f
