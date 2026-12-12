package com.evemusic.app.playlists.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evemusic.app.R
import com.evemusic.app.library.domain.Song
import com.evemusic.app.playlists.domain.Playlist
import com.evemusic.app.ui.theme.EveColors

/** Asks for a playlist name; [onConfirm] gets it trimmed and is only offered when it is not blank. */
@Composable
fun PlaylistNameDialog(
    @StringRes title: Int,
    initial: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.playlists_name)) },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()); onDismiss() }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.playlists_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.playlists_cancel)) } },
    )
}

@Composable
fun DeletePlaylistDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playlists_delete_title, name)) },
        text = { Text(stringResource(R.string.playlists_delete_body)) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(stringResource(R.string.playlists_delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.playlists_cancel)) } },
    )
}

/** Picks the playlist a song goes to, or starts a new one with it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    song: Song,
    playlists: List<Playlist>,
    onAdd: (Playlist) -> Unit,
    onNewPlaylist: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(), containerColor = EveColors.Surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.playlists_add_title), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(song.title, fontSize = 14.sp, color = EveColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
                item {
                    SheetRow(icon = R.drawable.ic_add, label = stringResource(R.string.playlists_new), onClick = { onNewPlaylist(); onDismiss() })
                }
                items(playlists, key = { it.id }) { playlist ->
                    SheetRow(
                        icon = R.drawable.ic_music_note,
                        label = playlist.name,
                        detail = pluralStringResource(R.plurals.settings_song_count, playlist.songIds.size, playlist.songIds.size),
                        onClick = { onAdd(playlist); onDismiss() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetRow(icon: Int, label: String, onClick: () -> Unit, detail: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).clickable(onClick = onClick).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = EveColors.TextPrimary, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (detail != null) Text(detail, fontSize = 13.sp, color = EveColors.TextSecondary)
    }
}
