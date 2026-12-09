package com.evemusic.app.glow.ui

import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb

/**
 * Light emanating from a rounded rectangle (the cover), drawn on the GPU with AGSL:
 * a wide soft halo in the glow color plus a tight hot core that can run white-hot.
 */
private const val GLOW_SHADER = """
uniform float2 size;
uniform float2 halfBox;
uniform float corner;
uniform float spread;
uniform float intensity;
layout(color) uniform half4 haloColor;
layout(color) uniform half4 coreColor;

half4 main(float2 p) {
    float2 q = abs(p - size * 0.5) - halfBox + corner;
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - corner;
    float outside = max(d, 0.0);
    float halo = exp(-outside / spread);
    float core = exp(-outside / (spread * 0.18));
    float haloAlpha = intensity * 0.75 * halo;
    float coreAlpha = intensity * 0.8 * core;
    half3 rgb = haloColor.rgb * haloAlpha + coreColor.rgb * coreAlpha;
    float alpha = clamp(haloAlpha + coreAlpha, 0.0, 1.0);
    return half4(min(rgb, half3(1.0)), alpha);
}
"""

class GlowPainter internal constructor() {
    private val shader = RuntimeShader(GLOW_SHADER)
    private val brush = ShaderBrush(shader)

    /**
     * Draws the glow of a rounded box of [boxSize] centered in this draw area.
     * [maxSpreadPx] is the halo radius at full intensity.
     */
    fun DrawScope.drawGlow(frame: GlowFrame, boxSize: Size, cornerPx: Float, maxSpreadPx: Float) {
        if (frame.intensity <= 0.005f) return
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("halfBox", boxSize.width / 2f, boxSize.height / 2f)
        shader.setFloatUniform("corner", cornerPx)
        shader.setFloatUniform("spread", maxSpreadPx * (0.2f + 0.8f * frame.intensity))
        shader.setFloatUniform("intensity", frame.intensity)
        shader.setColorUniform("haloColor", frame.haloColor.toArgb())
        shader.setColorUniform("coreColor", frame.color.toArgb())
        // Light may spread past this composable's bounds; nothing clips it on a black screen.
        val bleed = maxSpreadPx * 4f
        drawRect(brush, topLeft = Offset(-bleed, -bleed), size = Size(size.width + bleed * 2, size.height + bleed * 2))
    }
}

@Composable
fun rememberGlowPainter(): GlowPainter = remember { GlowPainter() }
