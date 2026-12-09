package com.evemusic.app.playback.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evemusic.app.R
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.glow.ui.GlowFrame
import com.evemusic.app.glow.ui.GlowingCover
import com.evemusic.app.library.ui.formatDuration
import com.evemusic.app.playback.domain.PlaybackState
import com.evemusic.app.ui.theme.EveColors

@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    artworkLoader: ArtworkLoader,
    glow: State<GlowFrame>,
    onClose: () -> Unit,
    onSettingsClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val song = state.currentSong ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EveColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            RoundIconButton(R.drawable.ic_chevron_down, stringResource(R.string.player_close), onClose)
            RoundIconButton(R.drawable.ic_settings, stringResource(R.string.settings_title), onSettingsClick)
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            GlowingCover(
                contentUri = song.contentUri,
                artworkLoader = artworkLoader,
                frame = glow,
                coverSize = 300.dp,
                cornerRadius = 28.dp,
                glowMargin = 72.dp,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(song.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, fontSize = 17.sp, color = EveColors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SeekBar(state = state, onSeek = onSeek)
        PlayerControls(
            isPlaying = state.isPlaying,
            onPrevious = onPrevious,
            onPlayPause = onPlayPause,
            onNext = onNext,
        )
        Spacer(Modifier.height(8.dp))
    }
}

/** Temporary seek bar; replaced by the Energy and Wave styles in T5. */
@Composable
private fun SeekBar(state: PlaybackState, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Slider(
            value = dragging ?: state.progress,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek((it * state.durationMs).toLong()) }
                dragging = null
            },
            colors = SliderDefaults.colors(
                thumbColor = EveColors.TextPrimary,
                activeTrackColor = EveColors.TextPrimary,
                inactiveTrackColor = EveColors.SurfaceRaised,
            ),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(state.positionMs), fontSize = 12.sp, color = EveColors.TextSecondary)
            Text("-" + formatDuration(state.remainingMs), fontSize = 12.sp, color = EveColors.TextSecondary)
        }
    }
}

@Composable
private fun RoundIconButton(icon: Int, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = EveColors.TextPrimary, modifier = Modifier.size(20.dp))
    }
}
