package com.evemusic.app.playback.domain

/** A corner of the play/pause glyph, in a 24×24 box. */
data class GlyphPoint(val x: Float, val y: Float)

/**
 * The play/pause glyph as two four-corner shapes: the pause bars turn into the left and right
 * halves of the play triangle, corner by corner.
 */
object PlayPauseMorph {
    val PAUSE: List<List<GlyphPoint>> = listOf(
        listOf(GlyphPoint(7f, 6f), GlyphPoint(9.5f, 6f), GlyphPoint(9.5f, 18f), GlyphPoint(7f, 18f)),
        listOf(GlyphPoint(14.5f, 6f), GlyphPoint(17f, 6f), GlyphPoint(17f, 18f), GlyphPoint(14.5f, 18f)),
    )

    val PLAY: List<List<GlyphPoint>> = listOf(
        listOf(GlyphPoint(8.5f, 6f), GlyphPoint(13f, 8.9f), GlyphPoint(13f, 15.1f), GlyphPoint(8.5f, 18f)),
        listOf(GlyphPoint(13f, 8.9f), GlyphPoint(18.5f, 12f), GlyphPoint(18.5f, 12f), GlyphPoint(13f, 15.1f)),
    )

    /** [progress] 0 is pause, 1 is play; values outside are clamped. */
    fun shapes(progress: Float): List<List<GlyphPoint>> {
        val k = progress.coerceIn(0f, 1f)
        return PAUSE.zip(PLAY) { from, to ->
            from.zip(to) { p, q -> GlyphPoint(p.x + (q.x - p.x) * k, p.y + (q.y - p.y) * k) }
        }
    }
}
