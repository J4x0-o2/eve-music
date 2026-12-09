# Eve Music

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
