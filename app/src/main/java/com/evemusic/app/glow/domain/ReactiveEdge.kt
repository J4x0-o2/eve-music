package com.evemusic.app.glow.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Points around a rounded rectangle centered at the origin (screen axes, y down),
 * built from one quarter and mirrored left-right and top-bottom, so whatever is drawn
 * on it is symmetric like the reference visualizer.
 *
 * For each point: position ([x], [y]), outward unit normal ([nx], [ny]), [t] from 0 at
 * the middle of the sides (the lows) to 1 at the middle of top and bottom (the highs),
 * and [k], its index within its quarter, equal for mirrored points.
 */
class RoundedRectOutline(halfWidth: Float, halfHeight: Float, corner: Float, pointsPerQuarter: Int) {
    val size = pointsPerQuarter * 4
    val x = FloatArray(size)
    val y = FloatArray(size)
    val nx = FloatArray(size)
    val ny = FloatArray(size)
    val t = FloatArray(size)
    val k = IntArray(size)

    /** Distance along the edge between neighbouring points. */
    val step: Float

    init {
        val r = corner.coerceIn(0f, min(halfWidth, halfHeight))
        val side = halfHeight - r
        val arc = (PI / 2).toFloat() * r
        val top = halfWidth - r
        val length = side + arc + top
        val n = pointsPerQuarter
        step = length / n
        val qx = FloatArray(n + 1)
        val qy = FloatArray(n + 1)
        val qnx = FloatArray(n + 1)
        val qny = FloatArray(n + 1)
        // One quarter: from the middle of the right side, up and around the corner, to the middle of the top.
        for (i in 0..n) {
            val s = length * i / n
            when {
                s <= side -> { qx[i] = halfWidth; qy[i] = -s; qnx[i] = 1f; qny[i] = 0f }
                s <= side + arc -> {
                    val angle = if (r > 0f) (s - side) / r else 0f
                    qnx[i] = cos(angle); qny[i] = -sin(angle)
                    qx[i] = top + r * qnx[i]; qy[i] = -side + r * qny[i]
                }
                else -> { qx[i] = top - (s - side - arc); qy[i] = -halfHeight; qnx[i] = 0f; qny[i] = -1f }
            }
        }
        var p = 0
        fun put(i: Int, sx: Float, sy: Float) {
            x[p] = qx[i] * sx; y[p] = qy[i] * sy
            nx[p] = qnx[i] * sx; ny[p] = qny[i] * sy
            t[p] = i.toFloat() / n
            k[p] = i
            p++
        }
        for (i in 0 until n) put(i, 1f, 1f) // right → top
        for (i in n downTo 1) put(i, -1f, 1f) // top → left
        for (i in 0 until n) put(i, -1f, -1f) // left → bottom
        for (i in n downTo 1) put(i, 1f, -1f) // bottom → right
    }
}

/** The spectrum level at [t] along the edge (0 = lowest band, 1 = highest), interpolated. */
fun bandLevelAt(bands: FloatArray, t: Float): Float {
    if (bands.isEmpty()) return 0f
    val pos = t.coerceIn(0f, 1f) * (bands.size - 1)
    val i = pos.toInt().coerceAtMost(bands.size - 1)
    val j = min(i + 1, bands.size - 1)
    return bands[i] + (bands[j] - bands[i]) * (pos - i)
}

private const val NEEDLE_REST = 0.04f
private const val BAR_REST = 0.03f
private const val BAR_REACH = 0.75f

/**
 * How far one needle rises out of the edge, up to [maxSpike]. Grows with the [level] of its
 * band and with the song's [intensity] (build-ups, drops). Needles have their own fixed
 * height, so the edge bristles; a silent band leaves them nearly flat.
 */
fun needleLength(level: Float, intensity: Float, index: Int, maxSpike: Float): Float {
    val height = 0.5f + 0.5f * tipHeight(index)
    val reach = NEEDLE_REST + (1f - NEEDLE_REST) * level.coerceIn(0f, 1f).pow(1.6f) * height
    return maxSpike * reach * reactToIntensity(intensity)
}

/** How long one equalizer bar is, up to [maxSpike]; always a short stub when silent. */
fun barLength(level: Float, intensity: Float, maxSpike: Float): Float {
    val reach = BAR_REST + BAR_REACH * level.coerceIn(0f, 1f).pow(1.3f)
    return maxSpike * reach * reactToIntensity(intensity)
}

private fun reactToIntensity(intensity: Float) = 0.5f + 0.5f * intensity.coerceIn(0f, 1f)

/** A fixed pseudo-random 0..1 per index, so needles differ but do not jitter between frames. */
private fun tipHeight(index: Int): Float {
    var h = index * 374_761_393 + 668_265_263
    h = (h xor (h ushr 13)) * 1_274_126_177
    return ((h xor (h ushr 16)) and 0xFFFF) / 65_535f
}

private const val MIN_HUE_DISTANCE = 25f
private const val MIN_SATURATION = 0.2f

/**
 * Two colors for the edge from the cover's [candidates] (most preferred first):
 * the first one for the lows, and for the highs the colorful candidate whose hue
 * contrasts the most with it, like magenta against yellow in the reference.
 * Without a contrasting one, a lighter version of the first. Null without candidates.
 */
fun pickEdgeColors(candidates: List<Int>): Pair<Int, Int>? {
    val primary = candidates.firstOrNull() ?: return null
    val (primaryHue, _) = hueAndSaturation(primary)
    val secondary = candidates.drop(1)
        .map { it to hueAndSaturation(it) }
        .filter { (_, hs) -> hs.second >= MIN_SATURATION && hueDistance(hs.first, primaryHue) >= MIN_HUE_DISTANCE }
        .maxByOrNull { (_, hs) -> hueDistance(hs.first, primaryHue) }
        ?.first
        ?: lerpArgb(primary, 0xFFFFFFFF.toInt(), 0.45f)
    return primary to secondary
}

private fun hueAndSaturation(argb: Int): Pair<Float, Float> {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    if (delta == 0f) return 0f to 0f
    val hue = when (maxC) {
        r -> 60f * (((g - b) / delta).mod(6f))
        g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    return hue to delta / maxC
}

private fun hueDistance(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return min(d, 360f - d)
}
