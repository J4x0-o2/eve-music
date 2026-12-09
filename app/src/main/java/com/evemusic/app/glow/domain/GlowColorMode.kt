package com.evemusic.app.glow.domain

/** Where the glow takes its color from. */
enum class GlowColorMode {
    /** Cool when calm, warm in build-ups, white-hot at the drop. The default. */
    BY_INTENSITY,

    /** The cover art's most vibrant color; intensity only changes size and brightness. */
    FROM_COVER_ART,
}
