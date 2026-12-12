package com.evemusic.app.playlists.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evemusic.app.R
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.domain.Song
import com.evemusic.app.library.ui.AlbumArt
import com.evemusic.app.playback.ui.PlayPauseGlyph
import com.evemusic.app.playlists.domain.Playlist
import com.evemusic.app.ui.theme.EveColors

/** One playlist: play it, rename or delete it, and take songs out of it. */
@Composable
fun PlaylistScreen(
    playlist: Playlist,
    songs: List<Song>,
    artworkLoader: ArtworkLoader,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlay: (startIndex: Int) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onRemoveAt: (Int) -> Unit,
) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(EveColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleAction(R.drawable.ic_chevron_left, stringResource(R.string.settings_back), onBack)
                    Spacer(Modifier.weight(1f))
                    CircleAction(R.drawable.ic_edit, stringResource(R.string.playlists_rename)) { renaming = true }
                    Spacer(Modifier.width(8.dp))
                    CircleAction(R.drawable.ic_delete, stringResource(R.string.playlists_delete)) { deleting = true }
                }
                Mosaic(songs.take(4), artworkLoader, modifier = Modifier.padding(horizontal = 48.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(playlist.name, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(pluralStringResource(R.plurals.settings_song_count, songs.size, songs.size), fontSize = 14.sp, color = EveColors.TextSecondary)
                }
                Button(
                    onClick = { onPlay(0) },
                    enabled = songs.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EveColors.TextPrimary, contentColor = Color.Black),
                ) {
                    PlayPauseGlyph(isPlaying = false, color = Color.Black, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.player_play), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                if (songs.isEmpty()) {
                    Text(stringResource(R.string.playlists_empty), fontSize = 14.sp, color = EveColors.TextTertiary)
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        itemsIndexed(songs) { index, song ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPlay(index) }
                    .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AlbumArt(contentUri = song.contentUri, loader = artworkLoader, size = 52.dp, cornerRadius = 12.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(song.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, fontSize = 14.sp, color = EveColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { onRemoveAt(index) }) {
                    Icon(painterResource(R.drawable.ic_remove), contentDescription = stringResource(R.string.playlists_remove_song, song.title), tint = EveColors.TextSecondary)
                }
            }
        }
    }
    if (renaming) PlaylistNameDialog(R.string.playlists_rename, initial = playlist.name, onConfirm = onRename, onDismiss = { renaming = false })
    if (deleting) DeletePlaylistDialog(playlist.name, onConfirm = onDelete, onDismiss = { deleting = false })
}

@Composable
private fun CircleAction(icon: Int, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp).clip(CircleShape).background(EveColors.Surface)) {
        Icon(painterResource(icon), contentDescription = description, tint = EveColors.TextPrimary, modifier = Modifier.size(20.dp))
    }
}
