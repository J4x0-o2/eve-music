package com.evemusic.app.playback.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evemusic.app.R
import com.evemusic.app.ui.theme.EveColors

@Composable
fun PlayerControls(
    isPlaying: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ControlIcon(R.drawable.ic_skip_previous, stringResource(R.string.player_previous), 56.dp, 32.dp, onPrevious)
        IconButton(
            onClick = onPlayPause,
            modifier = Modifier.size(80.dp).clip(CircleShape).background(EveColors.TextPrimary),
        ) {
            Icon(
                painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
                tint = Color.Black,
                modifier = Modifier.size(32.dp),
            )
        }
        ControlIcon(R.drawable.ic_skip_next, stringResource(R.string.player_next), 56.dp, 32.dp, onNext)
    }
}

@Composable
fun ControlIcon(
    @DrawableRes icon: Int,
    description: String,
    touchSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.size(touchSize)) {
        Icon(painterResource(icon), contentDescription = description, tint = EveColors.TextPrimary, modifier = Modifier.size(iconSize))
    }
}
