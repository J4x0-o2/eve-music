package com.evemusic.app.playback.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evemusic.app.R
import com.evemusic.app.playback.domain.SleepTimer
import com.evemusic.app.ui.theme.EveColors
import kotlinx.coroutines.delay

private val Presets = listOf(15, 30, 45, 60, 90, 120)

/** Time left on the sleep timer, refreshed every second; null while none runs. */
@Composable
fun rememberSleepTimerLeft(endsAtMs: Long?): Long? {
    val left by produceState<Long?>(initialValue = null, endsAtMs) {
        while (endsAtMs != null) {
            value = (endsAtMs - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            delay(1_000L - (value ?: 0) % 1_000L)
        }
        value = null
    }
    return left
}

/** "44:12", or "1:04:12" past an hour. */
fun formatTimeLeft(ms: Long): String {
    val total = (ms + 999) / 1_000
    val h = total / 3_600
    val m = total % 3_600 / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

@Composable
private fun minutesLabel(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.sleep_timer_minutes, minutes)
    minutes % 60 == 0 -> stringResource(R.string.sleep_timer_hours, minutes / 60)
    else -> stringResource(R.string.sleep_timer_hours_minutes, minutes / 60, minutes % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    timeLeftMs: Long?,
    onStart: (minutes: Int) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    var minutes by rememberSaveable { mutableIntStateOf(DEFAULT_MINUTES) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = EveColors.Surface) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painterResource(R.drawable.ic_sleep_timer), contentDescription = null, tint = EveColors.TextPrimary)
                Text(stringResource(R.string.sleep_timer_title), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            if (timeLeftMs != null) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.sleep_timer_running, formatTimeLeft(timeLeftMs)), fontSize = 16.sp, color = EveColors.TextSecondary)
                    TextButton(onClick = { onCancel(); onDismiss() }) { Text(stringResource(R.string.sleep_timer_cancel)) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                StepButton("−", stringResource(R.string.sleep_timer_less)) { minutes = SleepTimer.clampMinutes(minutes - SleepTimer.STEP_MINUTES) }
                Text(minutesLabel(minutes), fontSize = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
                StepButton("+", stringResource(R.string.sleep_timer_more)) { minutes = SleepTimer.clampMinutes(minutes + SleepTimer.STEP_MINUTES) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = SleepTimer.clampMinutes(it.toInt()) },
                    valueRange = SleepTimer.MIN_MINUTES.toFloat()..SleepTimer.MAX_MINUTES.toFloat(),
                    steps = (SleepTimer.MAX_MINUTES - SleepTimer.MIN_MINUTES) / SleepTimer.STEP_MINUTES - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = EveColors.TextPrimary,
                        activeTrackColor = EveColors.TextPrimary,
                        inactiveTrackColor = Color(0xFF3A3A40),
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(minutesLabel(SleepTimer.MIN_MINUTES), fontSize = 12.sp, color = EveColors.TextSecondary)
                    Text(minutesLabel(SleepTimer.MAX_MINUTES), fontSize = 12.sp, color = EveColors.TextSecondary)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Presets.forEach { preset ->
                    FilterChip(selected = minutes == preset, onClick = { minutes = preset }, label = { Text(minutesLabel(preset)) })
                }
            }
            Text(stringResource(R.string.sleep_timer_help), fontSize = 14.sp, color = EveColors.TextTertiary)
            Button(
                onClick = { onStart(minutes); onDismiss() },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EveColors.TextPrimary, contentColor = Color.Black),
            ) {
                Text(stringResource(R.string.sleep_timer_start), fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFF2C2C31))) {
        Text(symbol, fontSize = 28.sp, color = EveColors.TextPrimary, modifier = Modifier.semantics { contentDescription = description })
    }
}

private const val DEFAULT_MINUTES = 30
