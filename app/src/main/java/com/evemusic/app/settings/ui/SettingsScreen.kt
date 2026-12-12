package com.evemusic.app.settings.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evemusic.app.R
import com.evemusic.app.glow.domain.EdgeStyle
import com.evemusic.app.glow.domain.GlowColorMode
import com.evemusic.app.glow.domain.heatColor
import com.evemusic.app.seekbar.domain.SeekBarStyle
import com.evemusic.app.settings.domain.PlayerBackground
import com.evemusic.app.settings.domain.Settings
import com.evemusic.app.ui.theme.EveColors

private val SampleCover = Brush.linearGradient(listOf(Color(0xFFFF3FA4), Color(0xFF7A1468), Color(0xFF2B0A3D)))
private val Selected = Color(0xFF3A3A40)

@Composable
fun SettingsScreen(
    settings: Settings,
    songCount: Int,
    onBack: () -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
    onRescan: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EveColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp).clip(CircleShape).background(EveColors.Surface)) {
                Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.settings_back), tint = EveColors.TextPrimary, modifier = Modifier.size(20.dp))
            }
            Text(stringResource(R.string.settings_title), fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
        }

        SettingsSection(R.string.settings_glow_color) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Segmented(
                    options = listOf(
                        GlowColorMode.BY_INTENSITY to R.string.settings_glow_by_intensity,
                        GlowColorMode.FROM_COVER_ART to R.string.settings_glow_from_cover,
                    ),
                    selected = settings.glowColorMode,
                    onSelect = { mode -> onChange { it.copy(glowColorMode = mode) } },
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val previewGlow = if (settings.glowColorMode == GlowColorMode.BY_INTENSITY) Color(heatColor(0.88f)) else Color(0xFFFF3FA4)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .border(3.dp, previewGlow.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                            .padding(3.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(SampleCover),
                    )
                    Text(
                        stringResource(
                            if (settings.glowColorMode == GlowColorMode.BY_INTENSITY) R.string.settings_glow_by_intensity_help
                            else R.string.settings_glow_from_cover_help,
                        ),
                        fontSize = 14.sp,
                        color = EveColors.TextTertiary,
                        lineHeight = 20.sp,
                    )
                }
            }
        }

        SettingsSection(R.string.settings_edge_style) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Segmented(
                    options = listOf(
                        EdgeStyle.NEEDLES to R.string.settings_edge_needles,
                        EdgeStyle.PULSE to R.string.settings_edge_pulse,
                    ),
                    selected = settings.edgeStyle,
                    onSelect = { style -> onChange { it.copy(edgeStyle = style) } },
                )
                Text(
                    stringResource(
                        if (settings.edgeStyle == EdgeStyle.NEEDLES) R.string.settings_edge_needles_help
                        else R.string.settings_edge_pulse_help,
                    ),
                    fontSize = 14.sp,
                    color = EveColors.TextTertiary,
                    lineHeight = 20.sp,
                )
            }
        }

        SettingsSection(R.string.settings_drop) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = settings.dropFlash,
                            role = Role.Switch,
                            onValueChange = { on -> onChange { it.copy(dropFlash = on) } },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.settings_drop_flash), fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Switch(checked = settings.dropFlash, onCheckedChange = null)
                }
                Text(stringResource(R.string.settings_drop_flash_help), fontSize = 14.sp, color = EveColors.TextTertiary, lineHeight = 20.sp)
            }
        }

        SettingsSection(R.string.settings_player_background) {
            Row(
                modifier = Modifier.padding(10.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    PlayerBackground.GRADIENT to R.string.settings_background_gradient,
                    PlayerBackground.BLUR to R.string.settings_background_blur,
                    PlayerBackground.GRADIENT_BLUR to R.string.settings_background_gradient_blur,
                ).forEach { (background, label) ->
                    BackgroundTile(
                        background = background,
                        label = label,
                        selected = settings.playerBackground == background,
                        onClick = { onChange { it.copy(playerBackground = background) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        SettingsSection(R.string.settings_progress_bar) {
            Column(modifier = Modifier.padding(8.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SeekBarOption(SeekBarStyle.ENERGY, R.string.settings_bar_energy, R.string.settings_bar_energy_help, settings.seekBarStyle, onChange)
                SeekBarOption(SeekBarStyle.WAVE, R.string.settings_bar_wave, R.string.settings_bar_wave_help, settings.seekBarStyle, onChange)
            }
        }

        SettingsSection(R.string.settings_library) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clickable(onClick = onRescan)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.settings_rescan), fontSize = 16.sp)
                Text(pluralStringResource(R.plurals.settings_song_count, songCount, songCount), fontSize = 14.sp, color = EveColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun SettingsSection(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title).uppercase(),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = EveColors.TextSecondary,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(start = 16.dp),
        )
        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(EveColors.Surface)) { content() }
    }
}

@Composable
private fun <T> Segmented(options: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) Selected else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(label), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (isSelected) EveColors.TextPrimary else EveColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun BackgroundTile(background: PlayerBackground, @StringRes label: Int, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Selected else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black)) {
            if (background != PlayerBackground.GRADIENT) {
                Box(Modifier.fillMaxSize().blur(14.dp).background(SampleCover))
            }
            val overlay = when (background) {
                PlayerBackground.GRADIENT -> Brush.radialGradient(listOf(Color(0x80FF3D6E), Color.Black), radius = 220f)
                PlayerBackground.BLUR -> Brush.verticalGradient(listOf(Color(0x4D000000), Color(0x4D000000)))
                PlayerBackground.GRADIENT_BLUR -> Brush.verticalGradient(listOf(Color(0x0D000000), Color.Black))
            }
            Box(Modifier.fillMaxSize().background(overlay))
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SampleCover),
            )
        }
        Text(stringResource(label), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) EveColors.TextPrimary else EveColors.TextSecondary)
    }
}

@Composable
private fun SeekBarOption(
    style: SeekBarStyle,
    @StringRes label: Int,
    @StringRes help: Int,
    selected: SeekBarStyle,
    onChange: ((Settings) -> Settings) -> Unit,
) {
    val isSelected = style == selected
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) Color(0xFF2C2C31) else Color.Transparent)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onChange { it.copy(seekBarStyle = style) } })
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(label), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Box(
                Modifier
                    .size(22.dp)
                    .border(if (isSelected) 7.dp else 2.dp, if (isSelected) EveColors.TextPrimary else Color(0xFF5A5A60), CircleShape),
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(30.dp)) { drawPreviewBars(style) }
        Text(stringResource(help), fontSize = 13.sp, color = EveColors.TextTertiary)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPreviewBars(style: SeekBarStyle) {
    val count = 36
    val gap = 3.dp.toPx()
    val w = (size.width - gap * (count - 1)) / count
    for (i in 0 until count) {
        val env = when {
            i < 8 -> 0.2f
            i < 18 -> 0.2f + (i - 8) / 10f * 0.5f
            i < 27 -> 1f - (i - 18) * 0.015f
            i < 31 -> 0.12f
            else -> 0.3f
        }
        val played = i < 22
        val level = if (style == SeekBarStyle.WAVE) {
            val amp = kotlin.math.abs(kotlin.math.sin(i * 1.7f) * 0.6f + kotlin.math.sin(i * 0.45f + 1f) * 0.4f)
            amp * (0.4f + env * 0.6f)
        } else env
        val h = 4.dp.toPx() + level * (size.height - 4.dp.toPx())
        val color = when {
            !played -> Color(0xFF3A3A40)
            style == SeekBarStyle.ENERGY -> Color(heatColor(env))
            else -> EveColors.TextPrimary
        }
        val top = if (style == SeekBarStyle.WAVE) (size.height - h) / 2f else size.height - h
        drawRoundRect(color, Offset(i * (w + gap), top), Size(w, h), CornerRadius(w / 2f))
    }
}
