package com.evemusic.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Eve's palette: true black canvas, iOS-like greys. */
object EveColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF1C1C1F)
    val SurfaceRaised = Color(0xFF2C2C31)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF8E8E93)
    val TextTertiary = Color(0xFFA1A1A6)
}

private val EveColorScheme = darkColorScheme(
    primary = EveColors.TextPrimary,
    onPrimary = EveColors.Background,
    background = EveColors.Background,
    onBackground = EveColors.TextPrimary,
    surface = EveColors.Surface,
    onSurface = EveColors.TextPrimary,
    onSurfaceVariant = EveColors.TextSecondary,
)

/** Eve Music is dark-only by design: the glow effect needs a black canvas. */
@Composable
fun EveMusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EveColorScheme, content = content)
}
