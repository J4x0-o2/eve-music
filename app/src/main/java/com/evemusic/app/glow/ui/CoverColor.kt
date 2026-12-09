package com.evemusic.app.glow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.evemusic.app.library.data.ArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The cover's most vibrant color, for the "from cover art" glow mode. Null when there is no art. */
@Composable
fun rememberCoverColor(contentUri: String?, loader: ArtworkLoader): State<Color?> =
    produceState<Color?>(initialValue = null, contentUri) {
        value = null
        val bitmap = contentUri?.let { loader.load(it, 128) } ?: return@produceState
        value = withContext(Dispatchers.Default) {
            val palette = Palette.from(bitmap).generate()
            (palette.vibrantSwatch ?: palette.lightVibrantSwatch ?: palette.dominantSwatch)?.rgb?.let(::Color)
        }
    }
