# Eve Music

**Version 0.1.0** · [Versioning](#versioning)

An Android music player for local files whose cover art glows with the music: it builds up during build-ups and bursts at drops. Designed for electronic sets, adaptable to any genre.

## Stack

- Kotlin, Jetpack Compose, Material 3 (dark only)
- Media3 (ExoPlayer) for playback
- AGSL shaders for the glow effect
- minSdk 33 (Android 13), targetSdk 37

## MVP

- Scan local music, song list with search
- Now Playing screen with intensity-reactive cover glow
- Background playback with system media controls
- Settings: glow color (by intensity / from cover art), progress bar (Energy / Wave), player background (Gradient / Blur / Gradient blur)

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
| 0.1.0 | 2026-12-09 | First MVP: local library with search, background playback with system media controls, energy analysis (build-ups, drops, breakdowns), intensity-driven cover glow, Energy and Wave progress bars, settings for glow color, progress bar and player background. |

