package com.evemusic.app.playback.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.evemusic.app.R
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.domain.Song
import com.evemusic.app.library.ui.AlbumArt
import com.evemusic.app.playback.domain.PlaybackState
import com.evemusic.app.ui.theme.EveColors

private val RowHeight = 64.dp

/** A song of "up next", keyed by the song and how many times it already appeared, so a key survives reordering. */
private data class UpNextItem(val key: String, val song: Song)

private fun upNextItems(songs: List<Song>): List<UpNextItem> {
    val seen = HashMap<Long, Int>()
    return songs.map { song ->
        val n = seen.merge(song.id, 1, Int::plus)!!
        UpNextItem("${song.id}#$n", song)
    }
}

/** The playing song and what plays after it; drag a song by its handle to reorder. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    state: PlaybackState,
    artworkLoader: ArtworkLoader,
    onMove: (from: Int, to: Int) -> Unit,
    onPlay: (index: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = state.currentSong ?: return
    var items by remember(state.queue, state.currentIndex) {
        mutableStateOf(upNextItems(state.upNext))
    }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragFrom by remember { mutableStateOf(0) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = EveColors.Surface,
    ) {
        Column(modifier = Modifier.fillMaxHeight(0.85f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.queue_title), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.queue_hint), fontSize = 13.sp, color = EveColors.TextSecondary)
            }
            QueueRow(
                song = current,
                subtitle = stringResource(R.string.queue_now_playing, current.artist),
                artworkLoader = artworkLoader,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF2C2C31)),
            )
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                itemsIndexed(items, key = { _, item -> item.key }) { _, item ->
                    val dragging = item.key == draggedKey
                    QueueRow(
                        song = item.song,
                        subtitle = item.song.artist,
                        artworkLoader = artworkLoader,
                        onClick = { onPlay(state.queueIndexOfUpNext(items.indexOf(item))) },
                        handle = Modifier.pointerInput(item.key) {
                            detectDragGestures(
                                onDragStart = {
                                    draggedKey = item.key
                                    dragFrom = items.indexOfFirst { it.key == item.key }
                                    dragOffset = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val pos = items.indexOfFirst { it.key == draggedKey }
                                    // Past half a row, the dragged song trades places with its neighbour.
                                    if (dragOffset > rowPx / 2 && pos < items.lastIndex) {
                                        items = items.toMutableList().apply { add(pos + 1, removeAt(pos)) }
                                        dragOffset -= rowPx
                                    } else if (dragOffset < -rowPx / 2 && pos > 0) {
                                        items = items.toMutableList().apply { add(pos - 1, removeAt(pos)) }
                                        dragOffset += rowPx
                                    }
                                },
                                onDragEnd = {
                                    val to = items.indexOfFirst { it.key == draggedKey }
                                    if (to >= 0 && to != dragFrom) onMove(state.queueIndexOfUpNext(dragFrom), state.queueIndexOfUpNext(to))
                                    draggedKey = null
                                    dragOffset = 0f
                                },
                                onDragCancel = {
                                    draggedKey = null
                                    dragOffset = 0f
                                },
                            )
                        },
                        modifier = if (dragging) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer { translationY = dragOffset; scaleX = 1.02f; scaleY = 1.02f }
                                .shadow(12.dp, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF3A3A40))
                        } else Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    song: Song,
    subtitle: String,
    artworkLoader: ArtworkLoader,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    handle: Modifier? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(RowHeight)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AlbumArt(contentUri = song.contentUri, loader = artworkLoader, size = 48.dp, cornerRadius = 10.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(song.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 13.sp, color = EveColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (handle != null) {
            Icon(
                painterResource(R.drawable.ic_drag_handle),
                contentDescription = stringResource(R.string.queue_reorder),
                tint = EveColors.TextSecondary,
                modifier = handle.size(44.dp).padding(10.dp),
            )
        }
    }
}
