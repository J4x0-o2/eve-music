package com.evemusic.app.playback.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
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
    /** False while another screen covers this one: no immersive mode, no brightness flash. */
    foreground: Boolean,
    dropFlash: Boolean,
    onClose: () -> Unit,
    onSettingsClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    sleepTimerEndsAt: Long?,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onPlayQueueItem: (Int) -> Unit,
) {
    val song = state.currentSong ?: return
    DropFlashBrightness(glow = glow, enabled = dropFlash && foreground)
    // Any touch restarts the countdown; once it runs out while playing, only the cover stays.
    var touches by remember { mutableIntStateOf(0) }
    var immersive by remember { mutableStateOf(false) }
    val timerLeft = rememberSleepTimerLeft(sleepTimerEndsAt)
    var timerSheetOpen by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    LaunchedEffect(touches, state.isPlaying, foreground, queueOpen, timerSheetOpen) {
        immersive = false
        if (state.isPlaying && foreground && !queueOpen && !timerSheetOpen) {
            delay(IMMERSIVE_AFTER_MS)
            immersive = true
        }
    }
    val chromeAlpha by animateFloatAsState(if (immersive) 0f else 1f, tween(500), label = "chrome")
    val focus by animateFloatAsState(if (immersive) 1f else 0f, tween(700, easing = FastOutSlowInEasing), label = "focus")
    var rootCenterY by remember { mutableFloatStateOf(0f) }
    var coverCenterY by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootCenterY = it.positionInRoot().y + it.size.height / 2f }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        touches++
                    }
                }
            },
    ) {
        PlayerBackdrop(background = background, contentUri = song.contentUri, artworkLoader = artworkLoader, glow = glow)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = chromeAlpha }, contentAlignment = Alignment.Center) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    RoundIconButton(R.drawable.ic_chevron_down, stringResource(R.string.player_close), onClose)
                    RoundIconButton(R.drawable.ic_settings, stringResource(R.string.settings_title), onSettingsClick)
                }
                // Where the section label used to be: the playing song's analysis progress.
                NowPlayingAnalysisRing(status = analysis)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .zIndex(1f)
                    .onGloballyPositioned { coverCenterY = it.positionInRoot().y + it.size.height / 2f }
                    .graphicsLayer {
                        // Immersive: the cover glides to the middle of the screen and grows a little.
                        translationY = (rootCenterY - coverCenterY) * focus
                        val scale = 1f + IMMERSIVE_SCALE * focus
                        scaleX = scale
                        scaleY = scale
                    },
                contentAlignment = Alignment.Center,
            ) {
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
            Column(modifier = Modifier.graphicsLayer { alpha = chromeAlpha }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(song.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, fontSize = 17.sp, color = EveColors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(modifier = Modifier.graphicsLayer { alpha = chromeAlpha }) {
                SeekBar(
                    style = seekBarStyle,
                    energyMap = energyMap,
                    progress = state.progress,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    onSeek = onSeek,
                )
            }
            Box(modifier = Modifier.graphicsLayer { alpha = chromeAlpha }) {
                PlayerControls(
                    isPlaying = state.isPlaying,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = chromeAlpha },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SleepTimerButton(timeLeftMs = timerLeft, onClick = { timerSheetOpen = true })
                RoundIconButton(R.drawable.ic_queue, stringResource(R.string.queue_open)) { queueOpen = true }
            }
            Spacer(Modifier.height(4.dp))
        }
        if (queueOpen) {
            QueueSheet(
                state = state,
                artworkLoader = artworkLoader,
                onMove = onMoveQueueItem,
                onPlay = onPlayQueueItem,
                onDismiss = { queueOpen = false },
            )
        }
        if (timerSheetOpen) {
            SleepTimerSheet(
                timeLeftMs = timerLeft,
                onStart = onStartSleepTimer,
                onCancel = onCancelSleepTimer,
                onDismiss = { timerSheetOpen = false },
            )
        }
        if (dropFlash && foreground) {
            // The drop opens with a brief white strobe, then each kick flashes the player.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(3f)
                    .graphicsLayer {
                        val f = glow.value
                        alpha = if (f.strobe) STROBE_ALPHA else PEAK_ALPHA * f.peak * f.peak
                    }
                    .background(Color.White),
            )
        }
        if (immersive) {
            // Hidden controls must not react: the first tap only brings them back.
            val label = stringResource(R.string.player_show_controls)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(2f)
                    .semantics { contentDescription = label }
                    .clickable(interactionSource = null, indication = null) { touches++ },
            )
        }
    }
}

private const val IMMERSIVE_AFTER_MS = 5_000L
private const val IMMERSIVE_SCALE = 0.06f
private const val STROBE_ALPHA = 0.28f
private const val PEAK_ALPHA = 0.16f

/** The moon; while a timer runs it also shows the time left. */
@Composable
private fun SleepTimerButton(timeLeftMs: Long?, onClick: () -> Unit) {
    val label = if (timeLeftMs == null) stringResource(R.string.sleep_timer_open)
    else stringResource(R.string.sleep_timer_open_running, formatTimeLeft(timeLeftMs))
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = if (timeLeftMs == null) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_sleep_timer), contentDescription = null, tint = EveColors.TextPrimary, modifier = Modifier.size(20.dp))
        if (timeLeftMs != null) Text(formatTimeLeft(timeLeftMs), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
