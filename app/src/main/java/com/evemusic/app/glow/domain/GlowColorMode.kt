package com.evemusic.app.glow.domain

/** Where the glow takes its color from. */
enum class GlowColorMode {
    /** The cover's own color when calm, its contrasting color as it builds, near white at the drop. Without art: cool to white-hot. */
    BY_INTENSITY,

    /** The cover art's most vibrant color; intensity only changes size and brightness. */
    FROM_COVER_ART,
}
