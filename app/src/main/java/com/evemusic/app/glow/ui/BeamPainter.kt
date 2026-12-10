package com.evemusic.app.glow.ui

import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * White party beams from behind the cover, drawn on the GPU with AGSL: six wide cones like the
 * moving heads of a club, sweeping in opposite pairs, pumped by the kick, in a faint haze.
 */
private const val BEAM_SHADER = """
uniform float2 center;
uniform float reach;
uniform float time;
uniform float strength;
uniform float kick;
uniform float sweep;

// One wide cone of light along [axis]: solid across its width, soft only at its edges.
float cone(float a, float axis, float i) {
    float off = abs(atan(sin(a - axis), cos(a - axis)));
    float c = 1.0 - smoothstep(0.06, 0.14, off);
    return c * (0.8 + 0.2 * sin(time * 23.0 + i * 5.0));
}

half4 main(float2 p) {
    float2 d = p - center;
    float r = length(d);
    float a = atan(d.y, d.x);
    float ph = time * 3.3;
    float beams = cone(a, radians(195.0) + sweep * sin(ph), 0.0)
        + cone(a, radians(160.0) - sweep * sin(ph + 0.9), 1.0)
        + cone(a, radians(15.0) + sweep * sin(ph + 1.8), 2.0)
        + cone(a, radians(-20.0) - sweep * sin(ph + 2.7), 3.0)
        + cone(a, radians(235.0) + sweep * sin(ph + 3.6), 4.0)
        + cone(a, radians(305.0) - sweep * sin(ph + 4.5), 5.0);
    float pump = 0.6 + 0.4 * kick;
    float light = 1.1 * beams * exp(-r / reach) * pump;
    float haze = exp(-r / (reach * 0.6)) * 0.2 * (0.5 + 0.5 * kick);
    float alpha = clamp(strength * (light + haze), 0.0, 1.0);
    return half4(alpha, alpha, alpha, alpha);
}
"""

/** How far each beam swings to either side, in radians (about 24°). */
private const val SWEEP = 0.42f

class BeamPainter internal constructor() {
    private val shader = RuntimeShader(BEAM_SHADER)
    private val brush = ShaderBrush(shader)

    /**
     * Beams around a box of [boxSize] centered in this draw area. [strength] fades them in
     * and out, [kick] (the live beat) pumps them, [timeSeconds] moves them.
     */
    fun DrawScope.drawBeams(strength: Float, kick: Float, timeSeconds: Float, boxSize: Size) {
        if (strength <= 0.01f) return
        shader.setFloatUniform("center", size.width / 2f, size.height / 2f)
        shader.setFloatUniform("reach", boxSize.width * 1.5f)
        shader.setFloatUniform("time", timeSeconds)
        shader.setFloatUniform("strength", strength)
        shader.setFloatUniform("kick", kick.coerceIn(0f, 1f))
        shader.setFloatUniform("sweep", SWEEP)
        // The beams reach past this composable to the screen's edges; further out they have faded.
        val bleed = boxSize.width * 1.2f
        drawRect(brush, topLeft = Offset(-bleed, -bleed), size = Size(size.width + bleed * 2, size.height + bleed * 2))
    }
}

@Composable
fun rememberBeamPainter(): BeamPainter = remember { BeamPainter() }
