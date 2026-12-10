# Eve Music — drop impact

Objective: make the drop feel alive: tighter reaction, cover-based intensity colors, screen brightness flash, white light beams behind the cover, immersive cover-only mode.
Branch: `feat/drop-impact` (stacked on unpushed `feat/reactive-cover-edge`) · Delivery: `ask-on-risk` (stacked-to-main cached) · Test runner: `./gradlew testDebugUnitTest`, device checks on AVD `Eve_Pixel7_API36` + user's phone · Target version: 0.4.0.

## Specs

- **S1 Delay.** "a veces es como que no es un pequeño delay en las reacciones del brillo y el momento en el que explota, pues la canción en el momento del drogo". Scope now: faster glow attack. Output-latency compensation (Bluetooth) waits for the user's speaker vs headphones test.
- **S2 Intensity colors from the cover.** "que en el tema de los colores por intensidad no fuese siempre la misma pareja de colores, sino que fuese de acuerdo a la carátula" · "encontrar colores que ayuden a contrazar pero que sean similares" · "cuando estén lo bajito, es decir, todavía muy lejos del drop en la parte suave, que ese color es muy similares a la carátula. Y una vez vaya graduándose, o sea, va subiendo, pues ahí se va leyendo ese cambio para que se note mucho más y sea mucho más ese impacto." Neutral/grey covers must not get invented purple/blue.
- **S3 Screen brightness.** "cuando vaya eso, o sea suba el brillo de la pantalla". User accepts the battery cost ("si uno quiere quedarse viendo, pues obviamente uno notará eso"). Assumption: Settings toggle, on by default; boost only at drops, capped, only while Now Playing is visible.
- **S4 Light beams.** "luces que salgan detrás de la carátula iluminando hacia los lados" · reference image: radial beams from a center point · "Yo no quiero que sean de colores, quiero que sean luces blancas". Assumption: beam strength follows the glow intensity (faint when calm, full at the drop).
- **S5 Immersive cover.** "después de unos segundos, de una interacción y con la pantalla encendida, que la carátula pase a ser el centro ... y que lo demás como que se desaparezca por momento, pero si yo toco la pantalla, se sigue a aparecer el botón de pausar, pero que se deja de tocar la pantalla por un momento, como que eso se oculte y se utiliza únicamente la carátula". Assumption: ~5 s without touch while playing.
- **S6 Version.** 0.4.0 with README history.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S2 | inline | done | feat(glow) commit — RED: coverHeatColor unresolved; GREEN: 5/5, suite 79/79; device: calm edge = cover pink, drop edge = cover's contrasting light blue |
| T2 | S1 | inline | done | fix(glow) commit — RED: LiveTimeline unresolved; GREEN: 4/4, suite 83/83; device: analysis led playback by 852–1105 ms, now shown frame within 10 ms of position, also after seek. Risk: item 4 (audio thread writes, UI reads) → feature-end verifier |
| T3 | S4 | inline | todo | |
| T4 | S3 | inline | todo | |
| T5 | S5 | inline | todo | |
| T6 | S6 | inline | todo | |

Route evidence: one parent, sequential dependent UI units on shared files (GlowFrame, NowPlayingScreen, Settings) → no writer trigger.

## Log

- L1 (2026-12-10): "acabo de probar y no es tan mal, honestamente está bien, pero que pasa, a veces es como que no es un pequeño delay en las reacciones del brillo y el momento en el que explota, pues la canción en el momento del drogo Me gustaría que en el tema de los colores por intensidad no fuese siempre la misma pareja de colores, sino que fuese de acuerdo a la carátula Ahora mismo lo tengo unos colores morados, azules, pero que difieren bastante de una carátula, digamos con unos colores más bien neutros, unos colores suaves o grises, sabes Entonces claro se pierde, se pierde un poco esa tonalidad, pero que la idea es que encontrar colores que ayuden a contrazar pero que sean similares. Busco que se sienta vivo el momento del drogo, o sea ahorita se siente bien, se ajusta el tema del delay y le ponemos algo como que cuando vaya eso, o sea suba el brillo de la pantalla, sería una genialidad además de agregar como luces, no se si vamos a entender como luces que salgan detrás de la carátula iluminando hacia los lados"
- L2 (2026-12-10): "Lo del tema de colores por intensidad podemos probar eso, que cuando estén lo bajito ... ese color es muy similares a la carátula. Y una vez vaya graduándose ... se note mucho más" · "Lo del tema de desplazar batería, pues eso ya es, si uno quiere quedarse viendo, pues obviamente uno notará eso." · immersive cover request (S5) · beams reference image ~/Downloads/images.jpeg, "quiero que sean luces blancas". Headphones vs speaker: user will test both.
- L3 (2026-12-10): Delay analysis: GlowSmoother attack 14/s (~165 ms to 90%), spectrum attack 30/s, drop start comes from the pre-computed energy map sections, live tap reads PCM before output (BT adds ~150–250 ms uncompensated).
- L4 (2026-12-10): User: "lo estoy probando con sinodífonos y si lo noto un poco ... tendríamos que revisar a ver si es el tema de que hay mucha carga y optimizarlo" · "hay parte en la que no está el drop y se nota más ese delay. Pero cuando está el drop y está bien escaneado, sí aparece" → delay is in the live path (pulse/spectrum), not the pre-analyzed drop. Also asked to prepare the design canvas to picture the changes.
- L5 (2026-12-10): Root cause of S1 measured on emulator: live pulse/spectrum were read when ExoPlayer *processed* PCM, 0.85–1.1 s before it is heard. Fix: LiveAudioPulse became a pass-through BaseAudioProcessor that stamps each FFT hop (~11.6 ms) with media time (StreamMetadata.positionOffsetUs + frames/sr) into LiveTimeline; the UI reads the frame for the extrapolated playback position. Glow attack 14→24/s. Gotcha: queueInput must return early on empty input (shared EMPTY_BUFFER → "source buffer is this buffer").
