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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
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
import com.evemusic.app.analysis.domain.AnalysisStatus
import com.evemusic.app.analysis.ui.NowPlayingAnalysisRing
import com.evemusic.app.analysis.domain.EnergyMap
import com.evemusic.app.seekbar.domain.SeekBarStyle
import com.evemusic.app.settings.domain.PlayerBackground
import com.evemusic.app.seekbar.ui.SeekBar
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.glow.domain.EdgeStyle
import com.evemusic.app.glow.ui.GlowFrame
import com.evemusic.app.glow.ui.GlowingCover
import com.evemusic.app.playback.domain.PlaybackState
import com.evemusic.app.ui.theme.EveColors

@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    artworkLoader: ArtworkLoader,
    glow: State<GlowFrame>,
    edgeStyle: EdgeStyle,
    energyMap: EnergyMap?,
    seekBarStyle: SeekBarStyle,
    background: PlayerBackground,
    analysis: AnalysisStatus?,
    onClose: () -> Unit,
    onSettingsClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val song = state.currentSong ?: return
    Box(modifier = Modifier.fillMaxSize()) {
        PlayerBackdrop(background = background, contentUri = song.contentUri, artworkLoader = artworkLoader, glow = glow)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    RoundIconButton(R.drawable.ic_chevron_down, stringResource(R.string.player_close), onClose)
                    RoundIconButton(R.drawable.ic_settings, stringResource(R.string.settings_title), onSettingsClick)
                }
                // Where the section label used to be: the playing song's analysis progress.
                NowPlayingAnalysisRing(status = analysis)
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                GlowingCover(
                    contentUri = song.contentUri,
                    artworkLoader = artworkLoader,
                    frame = glow,
                    edgeStyle = edgeStyle,
                    coverSize = 300.dp,
                    cornerRadius = 28.dp,
                    glowMargin = 72.dp,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(song.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, fontSize = 17.sp, color = EveColors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SeekBar(
                style = seekBarStyle,
                energyMap = energyMap,
                progress = state.progress,
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                onSeek = onSeek,
            )
            PlayerControls(
                isPlaying = state.isPlaying,
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
            )
            Spacer(Modifier.height(8.dp))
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
