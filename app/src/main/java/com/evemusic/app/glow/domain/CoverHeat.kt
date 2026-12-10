package com.evemusic.app.glow.domain

import kotlin.math.max
import kotlin.math.min

private const val WHITE = 0xFFFFFFFF.toInt()
private const val SATURATION_GAIN = 0.4f
private const val LIFT = 0.5f
private const val PEAK_WHITE = 0.65f

/**
 * "Color by intensity" taken from the cover: calm parts glow in the cover's own [base]
 * color, build-ups lean toward its contrasting [accent] while getting richer and brighter,
 * and the peak of a drop runs near white. Saturation is only multiplied, so a grey cover
 * stays grey and brightens instead of getting a color it does not have.
 */
fun coverHeatColor(intensity: Float, base: Int, accent: Int): Int {
    val x = intensity.coerceIn(0f, 1f)
    val blended = lerpArgb(base, accent, smoothstep(0.25f, 0.85f, x))
    val (h, s, v) = toHsv(blended)
    val lifted = fromHsv(h, min(1f, s * (1f + SATURATION_GAIN * x)), v + (1f - v) * LIFT * x)
    return lerpArgb(lifted, WHITE, PEAK_WHITE * smoothstep(0.75f, 1f, x))
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun toHsv(argb: Int): Triple<Float, Float, Float> {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val maxC = max(r, max(g, b))
    val delta = maxC - min(r, min(g, b))
    val hue = when {
        delta == 0f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return Triple(hue, if (maxC == 0f) 0f else delta / maxC, maxC)
}

private fun fromHsv(h: Float, s: Float, v: Float): Int {
    val c = v * s
    val hp = h / 60f
    val x = c * (1f - kotlin.math.abs(hp % 2f - 1f))
    val (r, g, b) = when (hp.toInt()) {
        0 -> Triple(c, x, 0f)
        1 -> Triple(x, c, 0f)
        2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c)
        4 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = v - c
    fun channel(f: Float) = ((f + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
}
