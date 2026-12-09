package com.evemusic.app.seekbar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.glow.domain.heatColor
import com.evemusic.app.library.ui.formatDuration
import com.evemusic.app.seekbar.domain.BarAggregate
import com.evemusic.app.seekbar.domain.SeekBarStyle
import com.evemusic.app.seekbar.domain.playedBarCount
import com.evemusic.app.seekbar.domain.seekBarLevels
import com.evemusic.app.ui.theme.EveColors

private val UnplayedEnergy = Color(0xFF2C2C31)
private val UnplayedWave = Color(0xFF3A3A40)
private val WaveColor = EveColors.TextPrimary
private const val ENERGY_BARS = 44
private const val WAVE_BARS = 56

/** Song progress drawn in the chosen [style]; tap or drag to seek. Shows elapsed and remaining time. */
@Composable
fun SeekBar(
    style: SeekBarStyle,
    energyMap: EnergyMap?,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember { mutableStateOf<Float?>(null) }
    val shown = preview ?: progress
    val currentDuration by rememberUpdatedState(durationMs)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val barCount = if (style == SeekBarStyle.ENERGY) ENERGY_BARS else WAVE_BARS
    val levels = remember(energyMap, style) {
        seekBarLevels(energyMap, barCount, if (style == SeekBarStyle.ENERGY) BarAggregate.MEAN else BarAggregate.PEAK)
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                    setProgress { target ->
                        currentOnSeek((target.coerceIn(0f, 1f) * currentDuration).toLong())
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        currentOnSeek(((offset.x / size.width).coerceIn(0f, 1f) * currentDuration).toLong())
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { preview = (it.x / size.width).coerceIn(0f, 1f) },
                        onHorizontalDrag = { change, _ -> preview = (change.position.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            preview?.let { currentOnSeek((it * currentDuration).toLong()) }
                            preview = null
                        },
                        onDragCancel = { preview = null },
                    )
                },
        ) {
            val played = playedBarCount(shown, levels.size)
            when (style) {
                SeekBarStyle.ENERGY -> drawEnergyBars(levels, played)
                SeekBarStyle.WAVE -> drawWaveBars(levels, played)
            }
        }
        val elapsed = if (preview != null) (shown * durationMs).toLong() else positionMs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(elapsed), fontSize = 12.sp, color = EveColors.TextSecondary)
            Text("-" + formatDuration((durationMs - elapsed).coerceAtLeast(0)), fontSize = 12.sp, color = EveColors.TextSecondary)
        }
    }
}

/** Bottom-aligned bars; played ones take the intensity color of their own energy. */
private fun DrawScope.drawEnergyBars(levels: FloatArray, played: Int) {
    val gap = 3.dp.toPx()
    val barWidth = (size.width - gap * (levels.size - 1)) / levels.size
    val minHeight = 6.dp.toPx()
    val radius = CornerRadius(3.dp.toPx())
    levels.forEachIndexed { i, level ->
        val h = minHeight + level * (size.height - minHeight)
        drawRoundRect(
            color = if (i < played) Color(heatColor(level)) else UnplayedEnergy,
            topLeft = Offset(i * (barWidth + gap), size.height - h),
            size = Size(barWidth, h),
            cornerRadius = radius,
        )
    }
}

/** Bars mirrored around the center line with fully rounded ends, in one fixed color. */
private fun DrawScope.drawWaveBars(levels: FloatArray, played: Int) {
    val gap = 3.dp.toPx()
    val barWidth = (size.width - gap * (levels.size - 1)) / levels.size
    val minHeight = 6.dp.toPx()
    val radius = CornerRadius(barWidth / 2f)
    levels.forEachIndexed { i, level ->
        val h = minHeight + level * (size.height - minHeight)
        drawRoundRect(
            color = if (i < played) WaveColor else UnplayedWave,
            topLeft = Offset(i * (barWidth + gap), (size.height - h) / 2f),
            size = Size(barWidth, h),
            cornerRadius = radius,
        )
    }
}
