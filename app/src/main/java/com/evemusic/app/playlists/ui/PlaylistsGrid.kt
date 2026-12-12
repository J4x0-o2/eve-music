package com.evemusic.app.playlists.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.BoxWithConstraints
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
import com.evemusic.app.playlists.domain.Playlist
import com.evemusic.app.playlists.domain.Playlists
import com.evemusic.app.ui.theme.EveColors

/** "New playlist" first, then every playlist with a mosaic of its first covers. */
@Composable
fun PlaylistsGrid(
    playlists: List<Playlist>,
    library: List<Song>,
    artworkLoader: ArtworkLoader,
    onNewPlaylist: () -> Unit,
    onOpen: (Playlist) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "new") {
            Column(modifier = Modifier.clickable(onClick = onNewPlaylist), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .border(2.dp, Color(0xFF48484E), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = EveColors.TextTertiary, modifier = Modifier.size(36.dp))
                }
                Text(stringResource(R.string.playlists_new), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        items(playlists, key = { it.id }) { playlist ->
            val songs = Playlists.songsOf(playlist, library)
            Column(modifier = Modifier.clickable { onOpen(playlist) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Mosaic(songs.take(4), artworkLoader)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(playlist.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(pluralStringResource(R.plurals.settings_song_count, songs.size, songs.size), fontSize = 13.sp, color = EveColors.TextSecondary)
                }
            }
        }
    }
}

/** Up to four covers in a square; an empty playlist shows a plain tile. */
@Composable
fun Mosaic(songs: List<Song>, artworkLoader: ArtworkLoader, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(EveColors.Surface)) {
        val full = maxWidth
        when {
            songs.isEmpty() -> Icon(
                painterResource(R.drawable.ic_music_note),
                contentDescription = null,
                tint = EveColors.TextSecondary,
                modifier = Modifier.align(Alignment.Center).size(40.dp),
            )
            songs.size < 4 -> AlbumArt(contentUri = songs.first().contentUri, loader = artworkLoader, size = full, cornerRadius = 0.dp)
            else -> Column {
                for (row in 0..1) Row {
                    for (col in 0..1) AlbumArt(contentUri = songs[row * 2 + col].contentUri, loader = artworkLoader, size = full / 2, cornerRadius = 0.dp)
                }
            }
        }
    }
}
