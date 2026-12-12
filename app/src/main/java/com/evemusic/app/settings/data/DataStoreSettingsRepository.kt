package com.evemusic.app.settings.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.evemusic.app.settings.domain.Settings
import com.evemusic.app.settings.domain.SettingsRepository
import com.evemusic.app.settings.domain.decodeSettings
import com.evemusic.app.settings.domain.encodeSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Adapter: keeps preferences in Jetpack DataStore. */
class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    override val settings: Flow<Settings> = context.dataStore.data.map { prefs ->
        decodeSettings(prefs[GLOW], prefs[SEEK_BAR], prefs[BACKGROUND], prefs[EDGE], prefs[DROP_FLASH], prefs[COVER_GLOW], prefs[DROP_LIGHTS])
    }

    override suspend fun update(transform: (Settings) -> Settings) {
        context.dataStore.edit { prefs ->
            val next = encodeSettings(transform(decodeSettings(prefs[GLOW], prefs[SEEK_BAR], prefs[BACKGROUND], prefs[EDGE], prefs[DROP_FLASH], prefs[COVER_GLOW], prefs[DROP_LIGHTS])))
            prefs[GLOW] = next.glow
            prefs[SEEK_BAR] = next.seekBar
            prefs[BACKGROUND] = next.background
            prefs[EDGE] = next.edge
            prefs[DROP_FLASH] = next.dropFlash
            prefs[COVER_GLOW] = next.coverGlow
            prefs[DROP_LIGHTS] = next.dropLights
        }
    }

    private companion object {
        val GLOW = stringPreferencesKey("glow_color_mode")
        val SEEK_BAR = stringPreferencesKey("seek_bar_style")
        val BACKGROUND = stringPreferencesKey("player_background")
        val EDGE = stringPreferencesKey("edge_style")
        val DROP_FLASH = stringPreferencesKey("drop_flash")
        val COVER_GLOW = stringPreferencesKey("cover_glow")
        val DROP_LIGHTS = stringPreferencesKey("drop_lights")
    }
}
