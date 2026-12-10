package com.evemusic.app.glow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.evemusic.app.glow.domain.pickEdgeColors
import com.evemusic.app.library.data.ArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A color must cover at least this share of the art to light the edge. */
private const val MIN_COVER_SHARE = 0.03

/** Two colors taken from a cover: [low] lights the lows (sides), [high] the highs (top and bottom). */
data class CoverColors(val low: Color, val high: Color)

/** The cover's colors for the "from cover art" glow mode. Null when there is no art. */
@Composable
fun rememberCoverColors(contentUri: String?, loader: ArtworkLoader): State<CoverColors?> =
    produceState<CoverColors?>(initialValue = null, contentUri) {
        value = null
        val bitmap = contentUri?.let { loader.load(it, 128) } ?: return@produceState
        value = withContext(Dispatchers.Default) {
            val palette = Palette.from(bitmap).generate()
            val named = listOfNotNull(
                palette.vibrantSwatch,
                palette.lightVibrantSwatch,
                palette.darkVibrantSwatch,
                palette.mutedSwatch,
                palette.lightMutedSwatch,
                palette.dominantSwatch,
            )
            // Other colors count too, unless they are a tiny accent of the cover.
            val total = palette.swatches.sumOf { it.population }.coerceAtLeast(1)
            val others = palette.swatches.sortedByDescending { it.population }
                .filter { it.population >= total * MIN_COVER_SHARE && it !in named }
            val candidates = (named + others).map { it.rgb }
            pickEdgeColors(candidates)?.let { (low, high) -> CoverColors(Color(low), Color(high)) }
        }
    }
