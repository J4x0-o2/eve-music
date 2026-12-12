<p align="center"><img src="docs/banner.png" alt="Eve Music" width="100%"></p>

# Eve Music

**Version 0.7.0** · [Versioning](#versioning)

An Android music player for local files whose cover art glows with the music: it builds up during build-ups and bursts at drops. Designed for electronic sets, adaptable to any genre.

![Eve Music: Library and Now Playing during a drop, with the cover glowing in its own colors](docs/images/cover.png)

## Stack

- Kotlin, Jetpack Compose, Material 3 (dark only)
- Media3 (ExoPlayer) for playback
- AGSL shaders for the glow effect
- minSdk 33 (Android 13), targetSdk 37

## MVP

- Scan local music, song list with search
- Now Playing screen with a live, music-reactive cover edge (Needles: the spectrum around the rounded cover, lows on the sides and highs on top and bottom, mirrored; or Pulse: the cover flashes and beats with each kick), in colors taken from the cover
- Drops: white party beams behind the cover (up to 15 s), a short strobe, then full screen brightness and a white flash on each kick until the drop ends; immersive cover-only view after 5 s without touching
- Round playback controls; the play button morphs between pause and play
- Sleep timer (moon button on Now Playing): 5 to 250 minutes, then playback stops
- Queue sheet on Now Playing: see what plays next, drag a song by its handle to reorder, tap one to play it
- Playlists: a Playlists tab in the Library to create, play, rename and delete them; long-press a song to add it to one
- English and Spanish, following the phone's language (English when the phone uses another one)
- Background playback with system media controls
- Settings: glow color (from cover art, the default / by intensity), cover edge (Needles, the default / Pulse), lights (cover glow, drop beams and brightness flash at drops, each on by default and optional), progress bar (Energy / Wave), player background (Gradient / Blur / Gradient blur), and About, where tapping the version shows the author and the repository

## Screenshots

| Library | Now Playing at a drop | Immersive cover |
|---|---|---|
| ![Library](docs/images/library.png) | ![Now Playing at a drop](docs/images/now-playing-drop.png) | ![Immersive cover](docs/images/immersive.png) |

| Queue | Sleep timer | Glow from another cover |
|---|---|---|
| ![Queue](docs/images/queue.png) | ![Sleep timer](docs/images/sleep-timer.png) | ![Now Playing with a blue cover](docs/images/now-playing-blue.png) |

| Playlists | Playlist | Lights settings |
|---|---|---|
| ![Playlists](docs/images/playlists.png) | ![Playlist](docs/images/playlist.png) | ![Lights settings](docs/images/settings-lights.png) |

The screenshots use demo songs with generated covers.

## Brand

The icon is a white butterfly on black. Its vector master is `art/eve-butterfly.svg` (the README banner is `art/banner.svg`, exported to `docs/banner.png`). On launch the system splash shows the butterfly, which then beats its wings twice (`res/drawable/splash_butterfly.xml`, played by `SplashFlap`) and fades into the app.

## Build

```sh
./gradlew assembleDebug
```

Requires JDK 17+ and the Android SDK (Android Studio sets up `local.properties`).

## Versioning

Eve Music follows [Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`):

- **MAJOR**: incompatible changes, such as stored data or settings that older versions cannot read.
- **MINOR**: new features that keep compatibility.
- **PATCH**: bug fixes only.

While the version is `0.y.z` the app is in initial development and anything may change.

The version lives in `app/build.gradle.kts` (`versionName`, plus `versionCode`, which increases by one on every release) and is recorded here on every release.

### History

| Version | Date | Changes |
|---------|------|---------|
| 0.7.0 | 2026-12-12 | Round playback controls with a play/pause morph, a sleep timer (5–250 min), a reorderable queue, playlists, optional cover glow and drop beams, Spanish translation following the phone, and the version with author and repository link in Settings. |
| 0.6.0 | 2026-12-12 | New identity: a white butterfly icon on black (adaptive and themed), a splash where the butterfly beats its wings twice before fading into the app, and a README banner. |
| 0.5.0 | 2026-12-10 | Drops hold their energy from start to end: the screen stays at full brightness and flashes white on each kick for as long as the drop lasts, easing back down when it ends, and the cover glow stays high instead of settling. The party beams are wider and easier to see. |
| 0.4.0 | 2026-12-10 | Drops hit harder: white party beams sweep from behind the cover for up to 15 seconds, the drop opens with a short strobe and a brightness flash (can be turned off in Settings), and after 5 seconds without touching the screen only the cover stays, centered. The live reaction is synced to what is audible (it ran almost a second ahead). "By intensity" colors now come from the cover. The EQ ring edge is replaced by Pulse: the cover flashes and beats with each kick and sends soft waves of light outward. |
| 0.3.0 | 2026-12-09 | The cover edge reacts to the live spectrum, as sharp needles or an EQ ring (chosen in Settings) that follow the rounded cover, lows on the sides and highs on top and bottom, mirrored, with light reaching into the cover on loud moments. Edge colors come from the cover (two contrasting colors), now the default glow color. |
| 0.2.0 | 2026-12-09 | The whole library is analyzed in the background, one song at a time, with the playing song first; a progress ring shows each song's analysis in the Library and on Now Playing. Energy maps persist in internal storage across launches. |
| 0.1.0 | 2026-12-09 | First MVP: local library with search, background playback with system media controls, energy analysis (build-ups, drops, breakdowns), intensity-driven cover glow, Energy and Wave progress bars, settings for glow color, progress bar and player background. |

