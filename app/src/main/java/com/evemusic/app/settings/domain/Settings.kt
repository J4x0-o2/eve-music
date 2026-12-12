package com.evemusic.app.settings.domain

import com.evemusic.app.glow.domain.EdgeStyle
import com.evemusic.app.glow.domain.GlowColorMode
import com.evemusic.app.seekbar.domain.SeekBarStyle
import kotlinx.coroutines.flow.Flow

/** How the Now Playing screen is backed. */
enum class PlayerBackground {
    /** Black with a radial wash of the glow color. The default. */
    GRADIENT,

    /** The cover art, enlarged and blurred, behind everything. */
    BLUR,

    /** The blurred cover fading into black toward the controls. */
    GRADIENT_BLUR,
}

/**
 * The user's preferences. Defaults: glow from cover art, Energy bar, Gradient background,
 * needles edge, the screen brightening at drops, and the cover glow and drop beams on.
 */
data class Settings(
    val glowColorMode: GlowColorMode = GlowColorMode.FROM_COVER_ART,
    val seekBarStyle: SeekBarStyle = SeekBarStyle.ENERGY,
    val playerBackground: PlayerBackground = PlayerBackground.GRADIENT,
    val edgeStyle: EdgeStyle = EdgeStyle.NEEDLES,
    val dropFlash: Boolean = true,
    /** The halo and reactive edge around the cover. */
    val coverGlow: Boolean = true,
    /** The white beams behind the cover at drops. */
    val dropLights: Boolean = true,
)

/** Port: where preferences are kept. */
interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun update(transform: (Settings) -> Settings)
}

/** Settings as stored: one string per choice. */
data class EncodedSettings(
    val glow: String,
    val seekBar: String,
    val background: String,
    val edge: String,
    val dropFlash: String,
    val coverGlow: String,
    val dropLights: String,
)

fun encodeSettings(settings: Settings) = EncodedSettings(
    glow = settings.glowColorMode.name,
    seekBar = settings.seekBarStyle.name,
    background = settings.playerBackground.name,
    edge = settings.edgeStyle.name,
    dropFlash = settings.dropFlash.toString(),
    coverGlow = settings.coverGlow.toString(),
    dropLights = settings.dropLights.toString(),
)

/** Reads stored strings; anything missing or unknown keeps that setting's default. */
fun decodeSettings(
    glow: String?,
    seekBar: String?,
    background: String?,
    edge: String? = null,
    dropFlash: String? = null,
    coverGlow: String? = null,
    dropLights: String? = null,
): Settings {
    val defaults = Settings()
    return Settings(
        glowColorMode = enumOrNull<GlowColorMode>(glow) ?: defaults.glowColorMode,
        seekBarStyle = enumOrNull<SeekBarStyle>(seekBar) ?: defaults.seekBarStyle,
        playerBackground = enumOrNull<PlayerBackground>(background) ?: defaults.playerBackground,
        edgeStyle = enumOrNull<EdgeStyle>(edge) ?: defaults.edgeStyle,
        dropFlash = dropFlash?.toBooleanStrictOrNull() ?: defaults.dropFlash,
        coverGlow = coverGlow?.toBooleanStrictOrNull() ?: defaults.coverGlow,
        dropLights = dropLights?.toBooleanStrictOrNull() ?: defaults.dropLights,
    )
}

private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
    name?.let { value -> enumValues<E>().firstOrNull { it.name == value } }
