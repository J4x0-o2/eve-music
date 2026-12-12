# Eve Music — player essentials (0.7.0)

Objective: round playback controls with a play/pause morph, sleep timer, editable queue, playlists, optional glow and lights, English/Spanish following the phone, version and author in Settings; remove the swipe-to-change-song gesture.
Branch: `feat/player-essentials` (stacked on `feat/brand-identity`, 0.6.0) · Delivery: `ask-on-risk` · Test runner: `./gradlew testDebugUnitTest`, device checks on AVD `Eve_Pixel7_API36` + user's phone · Target version: 0.7.0 · Designs validated on the canvas before any code (L2).

## Specs

- **S1 Round controls.** "Rediseño botones de reproducción, redondos"
- **S2 Play/pause morph.** "Animacion de pausa a play y viceversa en el boton de de la pantalla de reproducción"
- **S3 Sleep timer.** "Temporizador con icono de media luna para configurar el tiempo de reproducción, empezando desde 5 min hasta 250 min, una vez llegue a tiempo configurado se detiene la reproducción." Assumption: 5-minute steps; the timer can be cancelled and shows the time left.
- **S4 Queue.** "Ver cola de reproducción con un botón en la pantalla de reproducción, ahi mismo poder cambiar el orden de la cola de reproducción"
- **S5 No swipe.** "Eliminar gesto de cambiar canciones deslizando hacia la derecha o izquierda". Open: Eve's code has no horizontal swipe outside the seek bar; where the user sees it must be reproduced first.
- **S6 Optional lights.** "Poner como opcionarl los resplandores y luces". Assumption: two Settings switches, cover glow and drop lights (beams + strobe), both on by default.
- **S7 Playlists.** "Crear listas". Assumption: create, rename, delete, add/remove songs, play; stored on the device.
- **S8 Language.** "Modo de idioma configurado segun configuracion del telefono, por defecto ingles y español". English is the fallback; Spanish when the phone is in Spanish.
- **S9 About.** "Mostrar version en ajustes y que al tocar la version muestre mi nombre J4x y el link directo al repo de github." Repo: https://github.com/J4x0-o2/eve-music
- **S10 Version.** 0.7.0 with README history.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T0 | S1–S4, S6, S7, S9 | inline | done (approved 2026-12-12) | canvas page "Funcionalidades 0.7" (EssPlayer, EssTimer, EssQueue, EssPlaylists, EssSettings) |
| T1 | S1, S2 | inline | done | d1d3a75 — RED: PlayPauseMorph unresolved; GREEN 5 tests; device: rounded play↔pause glyph, skip icons without circles |
| T2 | S3 | inline | done | 751ce5f — RED: SleepTimer unresolved; GREEN 6+3 tests (expiry, cancel, restart, clamp, format); device: sheet, 40 min started, pill counts down, Turn off. Expiry on device not waited (unit-tested) |
| T3 | S4 | inline | done | dc2e769 — RED: queue/currentIndex unresolved; GREEN 3 tests; device: drag down/up reorders the player queue and persists on reopen; tap plays. Bug found on device: keys by position broke the second drag → keys per song + occurrence |
| T4 | S5 | inline | dropped (not reproducible) | user could not reproduce it (L7); no code change |
| T5 | S6 | inline | done | 074ef56 — RED: coverGlow/withLights unresolved; GREEN 3+4 tests (old stores keep them on) |
| T6 | S7 | inline | done | 51d197a — RED: Playlists unresolved; GREEN 9 tests; device (es): create, long-press add (duplicates skipped), play, rename, remove song, delete, survives restart. ~780 lines: one coherent feature |
| T7 | S8 | inline | done | dcd2f07 — RED: TranslationsTest (no values-es); GREEN; device: Settings in Spanish via per-app locale |
| T8 | S9 | inline | done | 074ef56 — device: Versión row reveals "Hecho por J4x" + repo link |
| T9 | S10 | inline | done | chore(release): 0.7.0 |

Route evidence: one parent; units share NowPlayingScreen, Settings and strings files → no parallel writer trigger.

## Log

- L1 (2026-12-12): "Está perfecto. Implementa esto, documenta version sube cambios y de ahi seguimos con la lista de funcionalidades:Lista de fun: - Rediseño botones de reproducción, redondos - Animacion de pausa a play y viceversa en el boton de de la pantalla de reproducción - Temporizador con icono de media luna para configurar el tiempo de reproducción, empezando desde 5 min hasta 250 min, una vez llegue a tiempo configurado se detiene la reproducción. - Ver cola de reproducción con un botón en la pantalla de reproducción, ahi mismo poder cambiar el orden de la cola de reproducción - Eliminar gesto de cambiar canciones deslizando hacia la derecha o izquierda - Poner como opcionarl los resplandores y luces - Crear listas - Modo de idioma configurado segun configuracion del telefono, por defecto ingles y español - Mostrar version en ajustes y que al tocar la version muestre mi nombre J4x y el link directo al repo de github."
- L2 (2026-12-12): Earlier in the session the user objected to building before seeing designs ("no me has presentado los diseños") → designs go to the canvas first.
- L3 (2026-12-12): 0.6.0 (brand) committed and pushed on feat/brand-identity (fadbc76, b812fa7); feat/drop-sustain pushed too.
- L4 (2026-12-12): Canvas page "Funcionalidades 0.7" published (https://claude.ai/artifact/HBhHHog5u4yeqTU6XVZ3TW#page-v07). "Drop lights" switch covers beams + strobe; the existing brightness-flash setting stays separate. Splash flap moved into Compose (SplashFlap) because the system splash did not animate the AVD on the emulator.
- L5 (2026-12-12): User approved the designs ("Sí, aprobados, empieza a implementar") after two canvas comments: skip triangles rounded without circles; switches in Android (Material 3) style instead of iOS.
- L6 (2026-12-12): T1–T3, T5–T9 done and checked on emulator; `assembleRelease` passes. Risk: none (new settings keys default on, new playlists file; no existing stored data changes). T4 blocked on the user.
- L7 (2026-12-12): "Ahora revisando bien y haciendo la prueba no sucede, pero me pasó una vez que dezlisaba por el nombre de la canción y se cambiaba el track. Listo subamos cambios". Hypothesis, unverified: a horizontal drag that landed on the seek bar right under the title scrubbed to the end, so the next song started. Revisit if it happens again.
