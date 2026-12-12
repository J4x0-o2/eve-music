package com.evemusic.app.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evemusic.app.glow.ui.rememberCoverColors
import com.evemusic.app.glow.ui.rememberGlowFrame
import com.evemusic.app.glow.ui.withLights
import androidx.compose.ui.platform.LocalContext
import com.evemusic.app.library.ui.LibraryScreen
import com.evemusic.app.settings.domain.Settings
import com.evemusic.app.settings.ui.SettingsScreen
import kotlinx.coroutines.launch
import com.evemusic.app.library.ui.LibraryViewModel
import com.evemusic.app.playback.ui.MiniPlayer
import com.evemusic.app.playback.ui.NowPlayingScreen
import com.evemusic.app.R
import com.evemusic.app.playlists.domain.Playlist
import com.evemusic.app.playlists.domain.Playlists
import com.evemusic.app.playlists.ui.AddToPlaylistSheet
import com.evemusic.app.playlists.ui.PlaylistNameDialog
import com.evemusic.app.playlists.ui.PlaylistScreen

/** Root of the UI: library with a floating mini player, and Now Playing sliding over it. */
@Composable
fun EveApp(container: AppContainer) {
    val player = container.player
    val playback by player.state.collectAsStateWithLifecycle()
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = Settings())
    val scope = rememberCoroutineScope()
    val sleepTimerEndsAt by container.sleepTimer.endsAtMs.collectAsStateWithLifecycle()
    val playlists by container.playlistRepository.playlists.collectAsStateWithLifecycle()
    var openPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Song chosen with a long press, waiting for a playlist; and whether the new-playlist dialog is up.
    var addSongId by rememberSaveable { mutableStateOf<Long?>(null) }
    var newPlaylistOpen by rememberSaveable { mutableStateOf(false) }
    var newPlaylistSongId by rememberSaveable { mutableStateOf<Long?>(null) }
    val energyMap by container.currentSongEnergy.map.collectAsStateWithLifecycle()
    val analysisStatuses by container.libraryAnalyzer.statuses.collectAsStateWithLifecycle()
    val coverColors by rememberCoverColors(playback.currentSong?.contentUri, container.artworkLoader)
    val rawGlow = rememberGlowFrame(
        playback = playback,
        energyMap = energyMap,
        live = container.liveAudioPulse::at,
        colorMode = settings.glowColorMode,
        coverColors = coverColors,
    )
    val lights by rememberUpdatedState(settings.coverGlow to settings.dropLights)
    val glow = remember(rawGlow) { derivedStateOf { rawGlow.value.withLights(coverGlow = lights.first, dropLights = lights.second) } }
    val libraryViewModel: LibraryViewModel = viewModel(
        factory = viewModelFactory { initializer { LibraryViewModel(container.songRepository, container.libraryAnalyzer) } },
    )
    val library by libraryViewModel.state.collectAsStateWithLifecycle()
    val bottomPadding = PaddingValues(bottom = if (playback.currentSong != null) 96.dp else 0.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        LibraryScreen(
            viewModel = libraryViewModel,
            artworkLoader = container.artworkLoader,
            onSongClick = { song, visible ->
                player.playQueue(visible, visible.indexOf(song).coerceAtLeast(0))
                nowPlayingOpen = true
            },
            onSettingsClick = { settingsOpen = true },
            playlists = playlists,
            onSongLongPress = { addSongId = it.id },
            onNewPlaylist = { newPlaylistSongId = null; newPlaylistOpen = true },
            onOpenPlaylist = { openPlaylistId = it.id },
            contentPadding = bottomPadding,
        )
        val openPlaylist = playlists.firstOrNull { it.id == openPlaylistId }
        AnimatedVisibility(
            visible = openPlaylist != null,
            enter = slideInHorizontally(tween(300)) { it },
            exit = slideOutHorizontally(tween(260)) { it },
        ) {
            // Keep showing the last playlist while it slides out after being deleted.
            val shown = remember { mutableStateOf<Playlist?>(null) }
            if (openPlaylist != null) shown.value = openPlaylist
            val playlist = shown.value ?: return@AnimatedVisibility
            val songs = Playlists.songsOf(playlist, library.library)
            PlaylistScreen(
                playlist = playlist,
                songs = songs,
                artworkLoader = container.artworkLoader,
                contentPadding = bottomPadding,
                onBack = { openPlaylistId = null },
                onPlay = { index ->
                    player.playQueue(songs, index)
                    nowPlayingOpen = true
                },
                onRename = { name -> scope.launch { container.playlistRepository.rename(playlist.id, name) } },
                onDelete = {
                    openPlaylistId = null
                    scope.launch { container.playlistRepository.delete(playlist.id) }
                },
                onRemoveAt = { index -> scope.launch { container.playlistRepository.removeAt(playlist.id, index) } },
            )
        }
        MiniPlayer(
            state = playback,
            artworkLoader = container.artworkLoader,
            glow = glow,
            onOpen = { nowPlayingOpen = true },
            onPlayPause = player::togglePlayPause,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        )
        AnimatedVisibility(
            visible = nowPlayingOpen && playback.currentSong != null,
            enter = slideInVertically(tween(320)) { it },
            exit = slideOutVertically(tween(280)) { it },
        ) {
            NowPlayingScreen(
                state = playback,
                artworkLoader = container.artworkLoader,
                glow = glow,
                edgeStyle = settings.edgeStyle,
                energyMap = energyMap,
                seekBarStyle = settings.seekBarStyle,
                background = settings.playerBackground,
                analysis = playback.currentSong?.let { analysisStatuses[it.id] },
                foreground = !settingsOpen,
                dropFlash = settings.dropFlash,
                onClose = { nowPlayingOpen = false },
                onSettingsClick = { settingsOpen = true },
                onPlayPause = player::togglePlayPause,
                onNext = player::skipToNext,
                onPrevious = player::skipToPrevious,
                onSeek = player::seekTo,
                sleepTimerEndsAt = sleepTimerEndsAt,
                onStartSleepTimer = container.sleepTimer::start,
                onCancelSleepTimer = container.sleepTimer::cancel,
                onMoveQueueItem = player::moveQueueItem,
                onPlayQueueItem = player::playQueueItem,
            )
        }
        AnimatedVisibility(
            visible = settingsOpen,
            enter = slideInHorizontally(tween(300)) { it },
            exit = slideOutHorizontally(tween(260)) { it },
        ) {
            SettingsScreen(
                settings = settings,
                songCount = library.totalSongs,
                versionName = appVersionName(),
                onBack = { settingsOpen = false },
                onChange = { transform -> scope.launch { container.settingsRepository.update(transform) } },
                onRescan = libraryViewModel::refresh,
            )
        }
    }
    addSongId?.let { id ->
        val song = library.library.firstOrNull { it.id == id }
        if (song == null) addSongId = null else AddToPlaylistSheet(
            song = song,
            playlists = playlists,
            onAdd = { playlist -> scope.launch { container.playlistRepository.addSongs(playlist.id, listOf(song.id)) } },
            onNewPlaylist = { newPlaylistSongId = song.id; newPlaylistOpen = true },
            onDismiss = { addSongId = null },
        )
    }
    if (newPlaylistOpen) {
        PlaylistNameDialog(
            title = R.string.playlists_new,
            onConfirm = { name ->
                val songId = newPlaylistSongId
                scope.launch {
                    val created = container.playlistRepository.create(name)
                    if (songId != null) container.playlistRepository.addSongs(created.id, listOf(songId))
                }
            },
            onDismiss = { newPlaylistOpen = false; newPlaylistSongId = null },
        )
    }
    BackHandler(enabled = openPlaylistId != null && !nowPlayingOpen && !settingsOpen) { openPlaylistId = null }
    BackHandler(enabled = nowPlayingOpen && !settingsOpen) { nowPlayingOpen = false }
    BackHandler(enabled = settingsOpen) { settingsOpen = false }
}

@Composable
private fun appVersionName(): String {
    val context = LocalContext.current
    return remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
}
