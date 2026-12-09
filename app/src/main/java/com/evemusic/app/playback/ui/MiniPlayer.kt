package com.evemusic.app.playback.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evemusic.app.R
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.glow.ui.GlowFrame
import com.evemusic.app.glow.ui.GlowingCover
import com.evemusic.app.glow.ui.rememberGlowPainter
import com.evemusic.app.playback.domain.PlaybackState
import com.evemusic.app.ui.theme.EveColors

/** Floating capsule above the library showing the current song. */
@Composable
fun MiniPlayer(
    state: PlaybackState,
    artworkLoader: ArtworkLoader,
    glow: State<GlowFrame>,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = state.currentSong ?: return
    val painter = rememberGlowPainter()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .drawBehind {
                // A soft halo around the whole capsule, half as strong as the cover's.
                with(painter) {
                    val frame = glow.value
                    drawGlow(frame.copy(intensity = frame.intensity * 0.5f), size, 22.dp.toPx(), 28.dp.toPx())
                }
            }
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xEB242428))
            .clickable(onClick = onOpen)
            .padding(start = 0.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        GlowingCover(
            contentUri = song.contentUri,
            artworkLoader = artworkLoader,
            frame = glow,
            coverSize = 48.dp,
            cornerRadius = 12.dp,
            glowMargin = 10.dp,
            breathe = 0.04f,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(song.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, fontSize = 13.sp, color = EveColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ControlIcon(
            icon = if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            description = stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play),
            touchSize = 44.dp,
            iconSize = 22.dp,
            onClick = onPlayPause,
        )
    }
}
