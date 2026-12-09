# Eve Music — analysis progress ring

Objective: show when each song is being analyzed and when it is ready, and analyze the whole library in the background.
Branch: `feat/analysis-progress` · Delivery: `ask-on-risk` (stacked-to-main cached) · Test runner: `./gradlew testDebugUnitTest`, device checks on AVD `Eve_Pixel7_API36` · Target version: 0.2.0.

## Specs

- **S1 Ring.** "Neceitamos saber cuando una canción está siendo escaneada, y cuando ya esté lista. Para eso pienso en usar un aro que se vaya  a medida que el escaneo de la app se vaya completando"
- **S2 Placement.** "esto puede ir a la izquierda del tiempo de la canción en la pantalla library y en donde iban las etiquetas que te pedí quitar al principio." (Library row: left of the duration. Now Playing: top center, where the section label was.)
- **S3 When to analyze.** Chosen: "Toda la biblioteca en 2º plano (Recomendado)" — analyze every pending song in the background, one at a time, prioritizing the song that is playing.
- **S4 Ring states (assumption, adjustable).** Pending: faint empty ring. Analyzing: ring fills with progress. Ready: no ring in the library; in Now Playing the ring completes and fades out.
- **S5 Version.** Release as 0.2.0 with README history (user rule: SemVer, always recorded in README).

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S3 | inline | done | ae6d4cf — RED: LibraryAnalyzer unresolved; GREEN: 50/50; device: fresh install analyzes all 4 songs in background without playing; relaunch → 0 re-analyses |
| T2 | S1, S2, S4 | inline | done | 2685a61 — RED: libraryRingProgress unresolved; GREEN: 54/54; device: Library rings (ready none, analyzing filling, pending empty); Now Playing ring top center; playing Long Set B preempted Long Set A (order Canción, Deep, B, A, Neon, Warehouse); ring faded after ready and the energy bar switched to the real map |
| T3 | S5 | inline | done | commit "chore(release): 0.2.0" — versionCode 2, versionName 0.2.0, README history; release APK smoke-tested (rings in library, no crashes) |

- T1 Background library analyzer: per-song status (pending / analyzing with progress / ready / failed), queue prioritizing the current song with preemption, decoder progress reporting; Now Playing glow reads maps from it.
- T2 Progress ring UI in Library rows and Now Playing top center.
- T3 Bump to 0.2.0 (versionName/versionCode) and README history.

## Log

- L1 (2026-12-09): "Neceitamos saber cuando una canción está siendo escaneada, y cuando ya esté lista. Para eso pienso en usar un aro que se vaya  a medida que el escaneo de la app se vaya completando, esto puede ir a la izquierda del tiempo de la canción en la pantalla library y en donde iban las etiquetas que te pedí quitar al principio."
- L2 (2026-12-09): Scan scope answer: "Toda la biblioteca en 2º plano (Recomendado)".
- L3 (2026-12-09): User asked whether scans survive reopening the app ("cuando hablas de caché pienso en el de la app"). Answer: maps live in internal storage `files/energy/` (not Android's cache dir); they survive restarts and "clear cache", only "clear storage"/uninstall removes them. Verified: relaunch → 0 re-analyses. Renamed `cacheDir` → `storageDir` to avoid the confusion. Test note: `advanceUntilIdle` ignores `backgroundScope`, so tests advance the virtual clock explicitly.
- L4 (2026-12-09): All tasks done; 54 unit tests green. Not pushed: push, PR and Drive upload await the user.
