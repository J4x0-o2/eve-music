package com.evemusic.app.library.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.evemusic.app.playlists.domain.Playlist
import com.evemusic.app.playlists.ui.PlaylistsGrid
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evemusic.app.R
import com.evemusic.app.analysis.domain.AnalysisStatus
import com.evemusic.app.analysis.ui.LibraryAnalysisRing
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.domain.Song
import com.evemusic.app.ui.theme.EveColors

private const val AUDIO_PERMISSION = Manifest.permission.READ_MEDIA_AUDIO

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    artworkLoader: ArtworkLoader,
    onSongClick: (Song, List<Song>) -> Unit,
    onSettingsClick: () -> Unit,
    playlists: List<Playlist>,
    onSongLongPress: (Song) -> Unit,
    onNewPlaylist: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var tab by rememberSaveable { mutableStateOf(LibraryTab.SONGS) }
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, AUDIO_PERMISSION) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }
    LaunchedEffect(hasPermission) {
        if (hasPermission) viewModel.refresh()
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val analysis by viewModel.analysis.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        LibraryHeader(
            query = state.query,
            onQueryChange = viewModel::onQueryChange,
            totalSongs = state.totalSongs,
            showCount = hasPermission,
            onSettingsClick = onSettingsClick,
            tab = tab,
            onTabChange = { tab = it },
        )
        when {
            hasPermission && tab == LibraryTab.PLAYLISTS -> PlaylistsGrid(
                playlists = playlists,
                library = state.library,
                artworkLoader = artworkLoader,
                onNewPlaylist = onNewPlaylist,
                onOpen = onOpenPlaylist,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
            )
            !hasPermission -> PermissionPrompt(onAllow = { launcher.launch(AUDIO_PERMISSION) })
            state.isLoading && state.totalSongs == 0 -> CenteredBox { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }
            state.totalSongs == 0 -> CenteredBox { EmptyMessage(stringResource(R.string.library_empty)) }
            state.songs.isEmpty() -> CenteredBox { EmptyMessage(stringResource(R.string.library_no_results)) }
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
            ) {
                items(state.songs, key = { it.id }) { song ->
                    SongRow(
                        song = song,
                        analysis = analysis[song.id],
                        artworkLoader = artworkLoader,
                        onClick = { onSongClick(song, state.songs) },
                        onLongClick = { onSongLongPress(song) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    totalSongs: Int,
    showCount: Boolean,
    onSettingsClick: () -> Unit,
    tab: LibraryTab,
    onTabChange: (LibraryTab) -> Unit,
) {
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.library_title),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(EveColors.Surface),
            ) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings_title))
            }
        }
        LibraryTabs(selected = tab, onSelect = onTabChange)
        if (tab == LibraryTab.SONGS) SearchField(query = query, onQueryChange = onQueryChange)
        if (showCount && tab == LibraryTab.SONGS) {
            Text(
                text = pluralStringResource(R.plurals.library_count_plural, totalSongs, totalSongs),
                fontSize = 13.sp,
                color = EveColors.TextSecondary,
            )
        }
    }
}

private enum class LibraryTab { SONGS, PLAYLISTS }

@Composable
private fun LibraryTabs(selected: LibraryTab, onSelect: (LibraryTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(EveColors.Surface)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(LibraryTab.SONGS to R.string.library_tab_songs, LibraryTab.PLAYLISTS to R.string.library_tab_playlists).forEach { (tab, label) ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) Color(0xFF3A3A40) else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(label), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (isSelected) EveColors.TextPrimary else EveColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(EveColors.Surface)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = EveColors.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(stringResource(R.string.library_search_hint), color = EveColors.TextSecondary, fontSize = 16.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SongRow(song: Song, analysis: AnalysisStatus?, artworkLoader: ArtworkLoader, onClick: () -> Unit, onLongClick: () -> Unit) {
    val addLabel = stringResource(R.string.playlists_add_title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = addLabel)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(contentUri = song.contentUri, loader = artworkLoader, size = 52.dp, cornerRadius = 12.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(song.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, fontSize = 14.sp, color = EveColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        LibraryAnalysisRing(status = analysis, modifier = Modifier.padding(end = 10.dp))
        Text(formatDuration(song.durationMs), fontSize = 13.sp, color = EveColors.TextSecondary)
    }
}

@Composable
private fun PermissionPrompt(onAllow: () -> Unit) {
    CenteredBox {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            EmptyMessage(stringResource(R.string.library_permission_rationale))
            Button(
                onClick = onAllow,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text(stringResource(R.string.library_permission_button), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun EmptyMessage(text: String) {
    Text(text, color = EveColors.TextSecondary, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
}

internal fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}
