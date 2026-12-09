package com.evemusic.app.playback.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.evemusic.app.glow.ui.GlowFrame
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.ui.AlbumArt
import com.evemusic.app.settings.domain.PlayerBackground

/** The Now Playing backdrop for the chosen [background] style. */
@Composable
fun PlayerBackdrop(
    background: PlayerBackground,
    contentUri: String,
    artworkLoader: ArtworkLoader,
    glow: State<GlowFrame>,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (background) {
            PlayerBackground.GRADIENT -> Box(
                Modifier.fillMaxSize().drawBehind {
                    val frame = glow.value
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(frame.haloColor.copy(alpha = 0.45f * frame.intensity), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.38f),
                            radius = size.maxDimension * 0.7f,
                        ),
                    )
                },
            )
            PlayerBackground.BLUR, PlayerBackground.GRADIENT_BLUR -> {
                BoxWithBlurredCover(contentUri, artworkLoader)
                val overlay = if (background == PlayerBackground.BLUR) {
                    Brush.verticalGradient(listOf(Color(0x8C000000), Color(0x8C000000)))
                } else {
                    Brush.verticalGradient(0f to Color(0x33000000), 0.35f to Color(0x66000000), 0.8f to Color.Black)
                }
                Box(Modifier.fillMaxSize().background(overlay))
            }
        }
    }
}

@Composable
private fun BoxWithBlurredCover(contentUri: String, artworkLoader: ArtworkLoader) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        // Enlarged so the blur's soft edges fall off-screen.
        AlbumArt(
            contentUri = contentUri,
            loader = artworkLoader,
            size = maxHeight * 1.2f,
            cornerRadius = 0.dp,
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.Center)
                .blur(80.dp),
        )
    }
}
