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
 * as spikes around the rounded square, and the same light reaching into the cover.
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
    val maxSpike = glowMargin * 0.8f
    Box(
        modifier = modifier
            .size(coverSize + glowMargin * 2)
            .drawBehind {
                with(painter) {
                    val coverPx = coverSize.toPx()
                    val f = frame.value
                    drawGlow(
                        frame = f.copy(intensity = f.intensity * HALO_SHARE),
                        boxSize = Size(coverPx, coverPx),
                        cornerPx = cornerRadius.toPx(),
                        maxSpreadPx = glowMargin.toPx(),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                val scale = 1f + breathe * frame.value.intensity
                scaleX = scale
                scaleY = scale
            },
            contentAlignment = Alignment.Center,
        ) {
            if (edgeStyle != null) {
                ReactiveEdgeLight(frame = frame, style = edgeStyle, coverSize = coverSize, cornerRadius = cornerRadius, margin = glowMargin, maxSpike = maxSpike)
            }
            AlbumArt(contentUri = contentUri, loader = artworkLoader, size = coverSize, cornerRadius = cornerRadius)
            if (edgeStyle != null) {
                InnerEdgeLight(frame = frame, coverSize = coverSize, cornerRadius = cornerRadius, maxSpike = maxSpike)
            }
        }
    }
}
