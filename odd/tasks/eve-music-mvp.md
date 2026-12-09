# Eve Music — MVP

Objective: build the MVP of Eve Music, an Android local-music player whose cover art glows with the music's intensity.
Branch: `feat/mvp` · Delivery: `ask-on-risk` · Test runner: `./gradlew testDebugUnitTest` (JUnit 4), device checks on AVD `Eve_Pixel7_API36`.
Design reference: https://claude.ai/artifact/HBhHHog5u4yeqTU6XVZ3TW (page "UI MVP").

## Specs

- **S1 Concept.** "es un reproductor de música android, que va a tener una particularidad unica, y es que al momento de reproducir las canciones desde su caratula emane brillo o un resplandor en los momentos en los que la cancion sube de nota o estalla, pensado más para sets de musica electronica que tiene varios de estos, pero que al final se adapte a cualquier genero, dependiendo de la intensidad y estructura de la cancion."
- **S2 Source.** "Solo, archivos locales".
- **S3 Stack.** "Kotlin nativo" (Kotlin + Jetpack Compose + Material 3 + Media3). minSdk 33 (Android 13), accepted: "Si".
- **S4 Analysis.** Hybrid, accepted: "EN ese caso, el hibrido está bien" — pre-analysis builds an energy map (build-ups, drops, breakdowns) so the glow can anticipate a drop; real-time analysis adds the beat pulse on top.
- **S5 Glow color.** "C, el color por intesidad toda la vida." (cool blue when calm → violet/pink in build-ups → amber → white-hot at the drop peak). Plus: "Agreguemos que a modo de preferencia se pueda configurar si usar el estilo del brilo segun el color de la caratula o segun el color por intesidad." Default: by intensity.
- **S6 MVP scope.** "Con el minimo está bien." — scan device music, song list with simple search, Now Playing screen with the glow, background playback with system media notification / lock-screen controls.
- **S7 Look.** "Pienso utilizar material UI con estilo premium parecido al de apple, con bordes redondeados." (Material 3 in Compose.) "Solo modo oscuro, el modo claro no me gusta nada".
- **S8 Progress bar.** "en vez de una barra tipica de tiempo de la canción sean dos estilos seleccionables de acuerdo al gusto: 1, el estilo que utilizas en el canvas me encanta con esa barra que sube gradual y va cambiando de color y un estilo de onda [...] como está, pero esta lleva un color fijo sin la función de la anterior." Wave = symmetric waveform of rounded vertical bars (reference image), played part in a fixed color.
- **S9 Player background.** "en la configuración establezcamos tres temas de presentaicon de la pantalla de reproducción, gradient, blur y gradient blur. Gradient by deafult."
- **S10 No section labels.** Now Playing does not show the track section ("no es necesario que especifique el momento del track").
- **S11 Mini player glow.** "El reproductor aquí tambien debe mantener el brillo." (Library mini player glows too.)
- **S12 Name.** "Para el nombre usemos Eve music, completo pero para la etiqueta que sea solo Eve".
- **S13 Notification.** System-rendered media controls (Android 13+): only actions and artwork are controllable; custom progress bars live in-app only.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T0 | S3, S7, S12 | inline | done | 511fa83 |
| T1 | S2, S6 | inline | done | a5dbf59 — RED: searchSongs unresolved; GREEN: 6/6 SongSearchTest; device: permission prompt, 4 songs with art, "cancio" → Canción del Sol |
| T2 | S6, S13 | inline | done | a8c3c5a — RED: PlaybackState unresolved; GREEN: 10/10 tests; device: PLAYING in media_session, mini player, transport notification with art while app in background |
| T3 | S1, S4 | inline | done | b47f90c — RED: domain unresolved, then kick-driven track not detected (device bug reproduced); GREEN: 25/25; device: 4 tracks → BUILD_UP 9.65-24.15, DROP 24.15-40.05, BREAKDOWN 40.05-48.2 s, ~1.8 s per minute of audio |
| T4 | S1, S5, S10, S11 | inline | done | 89433ec — RED: glow domain unresolved; GREEN: 34/34; device: intro faint blue → build-up warm → drop white-hot core → breakdown off; mini player halo; live pulse varies edge pixel 10-21 during intro |
| T5 | S8 | inline | done | 0bb1a15 — RED: seekbar domain unresolved; GREEN: 39/39; device: Energy bar shows song structure with heat colors, tap at 75% → 47.99 s. Wave drawn but device-checked in T6 |
| T6 | S5, S8, S9 | inline | done | commit "feat(settings): choose glow color…" — RED: settings domain unresolved; GREEN: 43/43; device: Settings screen per design; Wave + From cover art + Gradient blur applied on Now Playing; Blur and Gradient verified; choices persist after force-stop |

- T0 Project scaffold (Compose, dark theme, name/label).
- T1 Library: audio permission, MediaStore scan, song list with search (UI per design).
- T2 Playback: Media3 ExoPlayer + MediaSessionService (background, system notification), mini player, Now Playing controls.
- T3 Analysis: offline energy map (decode → RMS/onset frames → build-up/drop/breakdown detection) cached per song; real-time beat pulse.
- T4 Glow: AGSL glow on cover art driven by energy; intensity color ramp and cover-palette mode; mini player glow.
- T5 Progress bars: Energy and Wave styles.
- T6 Settings: DataStore preferences (glow color, progress bar, player background) and the three player backgrounds.

Architecture: screaming, feature-first packages (`library`, `playback`, `analysis`, `glow`, `settings`), each with `domain` (pure Kotlin, unit-tested) and `data`/`ui` adapters; manual DI through an `AppContainer`.

## Log

- L1 (2026-12-09): "Vamos a crear un nuevo proyecto, es un reproductor de música android, que va a tener una particularidad unica, y es que al momento de reproducir las canciones desde su caratula emane brillo o un resplandor en los momentos en los que la cancion sube de nota o estalla, pensado más para sets de musica electronica que tiene varios de estos, pero que al final se adapte a cualquier genero, dependiendo de la intensidad y estructura de la cancion. Vamos a definir todo primero antes de la contruccion. Hazme las preguntas necesarias rey"
- L2 (2026-12-09): "Si, ayudame con los pendientes y empezamos con la construcción de la app" — construction starts with T1.
- L3 (2026-12-09): T1 done. Test tracks generated with ffmpeg (64 s: intro 0-8, build-up 8-24, drop 24-40, breakdown 40-48, outro) pushed to the emulator's /sdcard/Music; reuse them for T3. Next: T2 playback.
- L4 (2026-12-09): T1 assess: medium / under_budget (no review due). T2 done; the Now Playing seek bar is a temporary Material Slider, replaced by the Energy/Wave bars in T5. Next: T3 analysis.
- L5 (2026-12-09): T3 done. First device run detected nothing: per-window normalization let kick transients set the 99th percentile, so drops only reached ~0.63. Fix: average power over 0.4 s before dB/normalization; also a drop must have 4 s of song left to sustain. Cache key `<songId>_<durationMs>_v2.energy`, stale versions deleted on write. Live beat pulse (TeeAudioProcessor → BeatPulseDetector) is wired and unit-tested but only becomes visible in T4; verify it there. Analysis of a 1 h set ≈ 1.5-2 min on first play (later plays read the cache).
- L6 (2026-12-09): T4 done. AGSL glow (rounded-rect SDF, wide halo + hot core), frame loop extrapolates position between player updates. Device iterations: (1) halo hit the draw bounds → hard rectangle and grey wash at peak; fixed with a separate halo color capped at heat 0.8 and drawing past bounds; (2) sides dimmer because the glow box was derived from the parent-clamped width; fixed by sizing the light box from the cover. "From cover art" color mode is implemented (Palette vibrant swatch) but selectable only after T6. Known: the live pulse is computed from PCM written to the AudioTrack, so it can lead the audible beat by the output latency (~100-200 ms); revisit if it feels early on a real device.
- L7 (2026-12-09): T6 done; all MVP tasks done (43 unit tests green, every screen device-checked on Eve_Pixel7_API36). Open points for the user: (a) the Wave bar is drawn from the smoothed energy map, so on the synthetic test tracks it reads smoother than the reference image's irregular bars; matching it needs a finer per-bar amplitude pass; (b) live pulse may lead the audible beat by the output latency; (c) first analysis of a 1 h set takes ~1.5-2 min. Next step: user review on a real device and with real electronic sets; push/PR are the user's decision.
- L8 (2026-12-09): User asked "creame un realese-apk y subela a drive". Release signing via untracked keystore.properties (commit 0f8c0d2); keystore ~/.android/eve-music-release.jks. Release APK (3.9 MB, R8) smoke-tested on emulator (play, analysis, glow, settings, no crashes) and uploaded to Drive as eve-music-0.1.0-release.apk.
- L9 (2026-12-09): User: "sube la rama y arma los PRs mientras pruebo la app". Chain strategy: stacked-to-main (user choice). Slices: #1 pr/01-library (a5dbf59, 679 lines), #2 pr/02-playback (a8c3c5a, 663), #3 pr/03-analysis (b47f90c, 762), #4 pr/04-glow (89433ec, 471), #5 pr/05-seekbar (0bb1a15, 282), #6 pr/06-settings (9f316b0, 644), #7 feat/mvp (0f8c0d2..HEAD, release signing + logs). #1-#4 and #6 labeled size:exception (one work unit each, ~half tests). After each merge, retarget the next PR to main.
- L10 (2026-12-09): #1 merged into main with a merge commit (0f35b30); #2 retargeted to main, diff clean (+647/-16).
