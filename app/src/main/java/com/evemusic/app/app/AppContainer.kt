package com.evemusic.app.app

import android.content.Context
import com.evemusic.app.library.data.ArtworkLoader
import com.evemusic.app.library.data.MediaStoreSongRepository
import com.evemusic.app.library.domain.SongRepository

/** Manual dependency container: one instance per process, owned by [EveApplication]. */
class AppContainer(context: Context) {
    val songRepository: SongRepository = MediaStoreSongRepository(context.contentResolver)
    val artworkLoader = ArtworkLoader(context.contentResolver)
}
