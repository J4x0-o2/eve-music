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
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.ui.AlbumArt

/**
 * Cover art with the glow emanating from its edges. The composable is larger than the
 * cover by [glowMargin] on each side so the light has room to spread.
 */
@Composable
fun GlowingCover(
    contentUri: String,
    artworkLoader: ArtworkLoader,
    frame: State<GlowFrame>,
    coverSize: Dp,
    cornerRadius: Dp,
    glowMargin: Dp,
    modifier: Modifier = Modifier,
    breathe: Float = 0.025f,
) {
    val painter = rememberGlowPainter()
    Box(
        modifier = modifier
            .size(coverSize + glowMargin * 2)
            .drawBehind {
                with(painter) {
                    val coverPx = coverSize.toPx()
                    drawGlow(
                        frame = frame.value,
                        boxSize = Size(coverPx, coverPx),
                        cornerPx = cornerRadius.toPx(),
                        maxSpreadPx = glowMargin.toPx(),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AlbumArt(
            contentUri = contentUri,
            loader = artworkLoader,
            size = coverSize,
            cornerRadius = cornerRadius,
            modifier = Modifier.graphicsLayer {
                val scale = 1f + breathe * frame.value.intensity
                scaleX = scale
                scaleY = scale
            },
        )
    }
}
