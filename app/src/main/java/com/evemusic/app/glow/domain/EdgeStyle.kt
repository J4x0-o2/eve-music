package com.evemusic.app.glow.domain

/** How the live spectrum is drawn around the cover. */
enum class EdgeStyle {
    /** Thin, sharp needles rising from the edge, like a spectrum visualizer. The default. */
    NEEDLES,

    /** Rounded bars standing off the edge, like an equalizer wrapped around the cover. */
    EQ_RING,
}
