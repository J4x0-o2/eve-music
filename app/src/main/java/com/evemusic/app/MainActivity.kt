package com.evemusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evemusic.app.app.EveApplication
import com.evemusic.app.library.ui.LibraryScreen
import com.evemusic.app.library.ui.LibraryViewModel
import com.evemusic.app.ui.theme.EveMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as EveApplication).container
        setContent {
            EveMusicTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val libraryViewModel: LibraryViewModel = viewModel(
                        factory = viewModelFactory { initializer { LibraryViewModel(container.songRepository) } },
                    )
                    LibraryScreen(
                        viewModel = libraryViewModel,
                        artworkLoader = container.artworkLoader,
                        onSongClick = { _, _ -> },
                        onSettingsClick = {},
                    )
                }
            }
        }
    }
}
