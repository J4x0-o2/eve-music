package com.evemusic.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EveColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5F7),
    onPrimary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF1C1C1F),
    onSurface = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFF8E8E93),
)

/** Eve Music is dark-only by design: the glow effect needs a black canvas. */
@Composable
fun EveMusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EveColorScheme, content = content)
}
