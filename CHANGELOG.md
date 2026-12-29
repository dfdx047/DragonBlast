# Changelog

## 1.0.2 — 2026-12-29

### Português (BR)
- **Dragon Ball: Raging Blast 1 (`4E4D0803`) — Gráficos, estabilidade, 120 Hz e telemetria (#14, #17):**
  - **Esferas do Menu Principal corrigidas (#14, #17):** corrigida a ligação dos interpoladores VS → PS por semântica D3D9 (`TexCoord`/`Color`) no `XenosRecomp` (428 interpoladores em 318 shaders do RB1), restaurando a nave da Capsule Corp, Shenlong, Terra/Lua e todas as esferas no Renut.
  - **Estabilidade em combate, anti-spam de logs e `frames.csv`:** eliminado o loop infinito do tratador de exceções (que podia gerar ~107 MB em logs rotacionados), renomeada a tag do logcat para `DragonBlast`, adicionado rate-limiting/deduplicação no logger nativo e corrigida a gravação contínua de `perf_rb1/frames.csv` e `perf/frames.csv`.
  - **Pacing em telas de 120 Hz:** corrigida a aceleração para 120 FPS (2×) em painéis de 120 Hz (validado no POCO X6 Pro), cravando o RB1 em `60,00 FPS` exatos.
  - **Saves no FUSE / Android (`X360-0467`):** corrigida a detecção de diretórios `DT_UNKNOWN` em `ListFiles` via `stat`/`S_ISDIR` para carregamento confiável de saves no RB1 e RB2.
- **Dragon Ball: Raging Blast 2 (`4E4D0826`) — World Tournament, água e estabilidade (#16, #15, #3):**
  - **Crash no World Tournament corrigido (#16):** adicionadas 18 funções de vtable / thunks MSVC ausentes no `rb2_manifest.toml` (incluindo `0x823386F0`), validado entrando na chave e lutando na arena a 60 FPS no RP5 e no POCO X6 Pro.
  - **Céu vermelho embaixo d'água corrigido (#15) e água validada (#3):** a correção semântica de interpoladores no `XenosRecomp` (1.236 interpoladores em 538 shaders do RB2) restaurou a renderização natural em Planeta Namek e Ilhas.
  - **Tela de título preservada:** `swordman_renut_skip_dead_resolves` mantido como opt-in (`false` por padrão) para evitar tela escura em cabeçalhos de textura com alias na tela de título do RB2, mantendo todas as demais otimizações ativas.
- **Desempenho, Renut/Vulkan, Drivers e ZeroFG (#5, #13, #10):**
  - **Otimizações genéricas mobile no Renut (`X360-0472`, `X360-0473`, `X360-0475`):** `RelaxedPrecision` (FP16) em fragment shaders, `LOAD_OP_CLEAR` em passes fullscreen opacos, *depth hand-over* zero-copy em Vulkan D24S8, triple buffering (`kFramesInFlight = 3`), opt-out de `VK_EXT_pipeline_robustness` em GPUs Mali modernas (mantido em Mali legadas), mipmaps bilineares abaixo de 720p, turbo KGSL automático no Mesa Turnip e menor uso de CPU.
  - **Suporte a PanVK, GPUs Mali de entrada e W^X Android 14–16 (#13, #10):** `Verify()` não exige mais `vertexPipelineStoresAndAtomics` (validado ao vivo com **PanVK v1.1.9** em Mali-G615 a `59,5–60 FPS` / `3,12–3,25 ms` GPU), tabela bindless dinâmica (`1024–8192`) + fallback `D24_UNORM_S8_UINT`, isolamento de driver e `MESA_SHADER_CACHE_DIR` por jogo, `tmpLibDir` dedicado e permissão `0444` (W^X).
  - **ZeroFG v1.3.0 (`reallyzero`) em Mali:** validado no POCO X6 Pro sem crashes (`~90,87 FPS` apresentados).
- **Controles e Vibração (#18, #9, #11):**
  - **Gatilhos L2/R2 no Retroid Pocket 5 (#18):** combinação de eixos analógicos (`a4`/`a5`) e botões digitais (`b15`/`b16`) no `SDLInputDriver`, funcionando nos modos Analógico, Digital e Ambos sem disparar falsos cliques de Guide ou Y.
  - **Vibração em combate (`gameRumble`) (#9, #11):** `DragonBlastHaptics` instalado incondicionalmente na `GameActivity`, garantindo desligamento imediato tanto no aparelho quanto em controles físicos.

### English
- **Dragon Ball: Raging Blast 1 (`4E4D0803`) — Graphics, Stability, 120 Hz & Telemetry (#14, #17):**
  - **Main Menu spheres fixed (#14, #17):** fixed VS → PS interpolator linkage in `XenosRecomp` to match D3D9 semantics (`TexCoord`/`Color`, 428 interpolators across 318 RB1 shaders), restoring the Capsule Corp ship, Shenron, Earth/Moon and all spheres in Renut.
  - **Combat stability, log anti-spam & `frames.csv`:** removed the infinite spin loop in the exception handler (eliminating ~107 MB log spam), renamed the logcat tag to `DragonBlast`, added native log rate-limiting/deduplication, and fixed continuous `perf_rb1/frames.csv` and `perf/frames.csv` telemetry.
  - **120 Hz display pacing fix:** fixed RB1 speeding up to 120 FPS (2×) on 120 Hz displays (validated on POCO X6 Pro), locking cleanly to `60.00 FPS`.
  - **Android FUSE saves (`X360-0467`):** fixed `DT_UNKNOWN` directory detection in `ListFiles` via `stat`/`S_ISDIR` for reliable autosave loading in RB1 and RB2.
- **Dragon Ball: Raging Blast 2 (`4E4D0826`) — World Tournament, Water & Stability (#16, #15, #3):**
  - **World Tournament crash fixed (#16):** registered 18 missing vtable leaf methods and MSVC this-adjustor thunks in `rb2_manifest.toml` (including `0x823386F0`), validated live through the bracket and arena combat at 60 FPS on RP5 and POCO X6 Pro.
  - **Underwater red sky fixed (#15) & water verified (#3):** the semantic interpolator fix in `XenosRecomp` (1,236 interpolators across 538 RB2 shaders) restored natural underwater colors on Planet Namek and Island stages.
  - **Title screen preserved:** kept `swordman_renut_skip_dead_resolves` opt-in (`false` by default) to avoid dark-screen false positives on aliased texture headers in the RB2 title screen while keeping all other optimizations enabled.
- **Performance, Renut/Vulkan, Drivers & ZeroFG (#5, #13, #10):**
  - **Generic Renut mobile optimizations (`X360-0472`, `X360-0473`, `X360-0475`):** fragment shader `RelaxedPrecision` (FP16), `LOAD_OP_CLEAR` on opaque fullscreen passes, zero-copy Vulkan D24S8 `DepthHandOver`, triple buffering (`kFramesInFlight = 3`), `VK_EXT_pipeline_robustness` opt-out on modern Mali GPUs (kept on legacy Mali), bilinear mipmaps below 720p, automatic KGSL turbo on Mesa Turnip, and lower CPU usage.
  - **PanVK support, entry Mali GPUs & Android 14–16 W^X (#13, #10):** `Verify()` no longer requires `vertexPipelineStoresAndAtomics` (validated live with **PanVK v1.1.9** on Mali-G615 at `59.5–60 FPS` / `3.12–3.25 ms` GPU), dynamic bindless descriptor scaling (`1024–8192`) + `D24_UNORM_S8_UINT` fallback, per-game driver and `MESA_SHADER_CACHE_DIR` isolation, dedicated `tmpLibDir`, and read-only `0444` (W^X) permissions.
  - **ZeroFG v1.3.0 (`reallyzero`) on Mali:** validated on POCO X6 Pro with zero crashes (`~90.87` presented FPS).
- **Controls & Vibration (#18, #9, #11):**
  - **Retroid Pocket 5 L2/R2 triggers (#18):** combined analog trigger axes (`a4`/`a5`) and digital joystick buttons (`b15`/`b16`) in `SDLInputDriver`, working across Analog, Digital, and Both modes without falsely triggering Guide or Y.
  - **In-game combat rumble (`gameRumble`) (#9, #11):** `DragonBlastHaptics` is now installed unconditionally in `GameActivity`, immediately cancelling active rumble on both phone motors and physical controllers when disabled.

### Español
- **Dragon Ball: Raging Blast 1 (`4E4D0803`) — Gráficos, estabilidad, 120 Hz y telemetría (#14, #17):**
  - **Esferas del Menú Principal corregidas (#14, #17):** corregida la vinculación de interpoladores VS → PS por semántica D3D9 (`TexCoord`/`Color`, 428 interpoladores en 318 shaders de RB1), restaurando la nave de Capsule Corp, Shenlong, Tierra/Luna y todas las esferas en Renut.
  - **Estabilidad en combate, anti-spam de registros y `frames.csv`:** eliminado el bucle infinito del manejador de excepciones (evitando ~107 MB de registros repetidos), renombrada la etiqueta de logcat a `DragonBlast`, añadido rate-limiting/deduplicación nativa y corregida la escritura continua de `perf_rb1/frames.csv` y `perf/frames.csv`.
  - **Pacing en pantallas de 120 Hz:** corregida la aceleración a 120 FPS (2×) en pantallas de 120 Hz (validado en POCO X6 Pro), manteniendo el juego fijado en `60,00 FPS` exactos.
  - **Partidas en FUSE / Android (`X360-0467`):** corregida la detección de directorios `DT_UNKNOWN` en `ListFiles` mediante `stat`/`S_ISDIR` para una carga fiable de autoguardados en RB1 y RB2.
- **Dragon Ball: Raging Blast 2 (`4E4D0826`) — Torneo Mundial, agua y estabilidad (#16, #15, #3):**
  - **Cierre en el Torneo Mundial corregido (#16):** registradas 18 funciones de vtable / thunks MSVC faltantes en `rb2_manifest.toml` (incluida `0x823386F0`), validado en vivo entrando al cuadro y combatiendo en la arena a 60 FPS en RP5 y POCO X6 Pro.
  - **Cielo rojo bajo el agua corregido (#15) y agua validada (#3):** la corrección semántica de interpoladores en `XenosRecomp` (1.236 interpoladores en 538 shaders de RB2) restauró los colores naturales bajo el agua en Planeta Namek e Islas.
  - **Pantalla de título preservada:** `swordman_renut_skip_dead_resolves` queda como opt-in (`false` por defecto) para evitar pantalla oscura por alias de cabeceras de textura en la pantalla de título de RB2, conservando todas las demás optimizaciones activas.
- **Rendimiento, Renut/Vulkan, Drivers y ZeroFG (#5, #13, #10):**
  - **Optimizaciones genéricas móviles en Renut (`X360-0472`, `X360-0473`, `X360-0475`):** `RelaxedPrecision` (FP16) en fragment shaders, `LOAD_OP_CLEAR` en pases fullscreen opacos, *depth hand-over* zero-copy en Vulkan D24S8, triple buffering (`kFramesInFlight = 3`), opt-out de `VK_EXT_pipeline_robustness` en GPUs Mali modernas (mantenido en Mali antiguas), mipmaps bilineales por debajo de 720p, turbo KGSL automático en Mesa Turnip y menor uso de CPU.
  - **Soporte para PanVK, GPUs Mali de entrada y W^X Android 14–16 (#13, #10):** `Verify()` deja de exigir `vertexPipelineStoresAndAtomics` (validado en vivo con **PanVK v1.1.9** en Mali-G615 a `59,5–60 FPS` / `3,12–3,25 ms` GPU), tabla bindless dinámica (`1024–8192`) + fallback `D24_UNORM_S8_UINT`, aislamiento de driver y `MESA_SHADER_CACHE_DIR` por juego, `tmpLibDir` dedicado y permisos `0444` (W^X).
  - **ZeroFG v1.3.0 (`reallyzero`) en Mali:** validado en POCO X6 Pro sin cierres (`~90,87 FPS` presentados).
- **Controles y Vibración (#18, #9, #11):**
  - **Gatillos L2/R2 en Retroid Pocket 5 (#18):** combinación de ejes analógicos (`a4`/`a5`) y botones digitales (`b15`/`b16`) en `SDLInputDriver`, funcionando en modos Analógico, Digital y Ambos sin falsas pulsaciones de Guide o Y.
  - **Vibración en combate (`gameRumble`) (#9, #11):** `DragonBlastHaptics` instalado incondicionalmente en `GameActivity`, cancelando al instante la vibración tanto en el dispositivo como en mandos físicos al desactivarla.

## 1.0.1 — 2026-12-23

### Português (BR)
- **Dragon Ball: Raging Blast 1 (USA) — Port nativo ARM64 + Launcher unificado (RB1 + RB2):**
  - Seletor unificado de jogos com temas distintos (Solar Cobalt para RB1 e Ember para RB2) e isolamento completo de saves, configurações, controles, mods e cache por título.
  - Recompilação nativa ARM64 (Armv8.2 + Armv8.0 no mesmo APK universal), renderizador Vulkan Renut completo para RB1 (33 hooks D3D9 e 318 shaders SPIR-V) e correção da decodificação das cutscenes `.wmv` (abertura `op.wmv` e demais vídeos).
  - Detecção de estado de luta no RB1 (troca automática Menu ↔ Luta na tela, ativação automática do modo Tenkaichi 3 e remapeamento de controle físico).
  - Suporte automático a **microSD** para discos extraídos.
- **Controles dedicados do RB1 e Budokai Tenkaichi 3 (Físico + Toque):**
  - Esquemas Raging Blast, Moderno (com botão `RB+B` no RB1) e port completo do **Tenkaichi 3** no RB1 e RB2 (controle físico e tela: `L1` para Agarrão/Wall Crash, `LS ↓ + L1` para Ground Throw, `○ + LS ←/→` para Super Attack Deflect, `R3/L3` para transformação e toque rápido para desfazer transformação no RB1, `L2 + △` para carregar Super Attacks).
  - Guia de controles, editor de toque, perfis de remapeamento físico e menu in-game adaptados para RB1 e RB2.
- **ZeroFG v1.3.0 (até 120 FPS) e proteção Adreno 8xx Turnip:**
  - Geração de quadros integrada ao Renut com modos **Desligado**, **ReallyZero** e **Zero** (alteráveis ao vivo no menu in-game, troca automática para 120 Hz e 0% de impacto quando desligado).
  - Proteção `turnip_a8xx_preempt_guard` para Adreno 8xx com Mesa Turnip e modo de compatibilidade para GPUs Mali.
- **Multiplayer Local Independente (Offline P1 vs P2):**
  - Modos **Dois controles** e **Controle + Toque** com opção de inverter P1/P2 ao vivo no menu in-game, sem vazamento de comandos entre jogadores.
- **Correções de gráficos, estabilidade e issues:**
  - **Água invisível no Renut (#3):** corrigida a renderização de água no RB2 (Planeta Namek, Ilhas, Lagos).
  - **Estabilidade em GPUs Mali (#13, #10):** suporte ao limite de 4 descriptor sets, compilação serial automática de pipelines e desativação de point-sprite GS para evitar crashes no driver Mali.
  - **Travamento ao baixar drivers (#10):** corrigido travamento da interface na aba Drivers em caso de falha de rede/download.
  - **Vibração / Háptica (#9, #11):** opções dedicadas de vibração no controle e no celular.
- **Mods offline e verificador de ISO não-bloqueante:**
  - Overlay VFS de mods offline por jogo (`files/mods_rb1/` e `files/mods_rb2/`) sem modificar os arquivos originais do disco.
  - Verificador de ISO não-bloqueante com opção *"Continuar mesmo assim"* para backups ou ISOs modificadas.

### English
- **Dragon Ball: Raging Blast 1 (USA) — Native ARM64 port + Unified Launcher (RB1 + RB2):**
  - Unified game selector with distinct themes (Solar Cobalt for RB1, Ember for RB2) and full per-title isolation for saves, settings, controls, mods and cache.
  - Native ARM64 recompilation (universal Armv8.2 + Armv8.0 APK), full Renut Vulkan renderer for RB1 (33 D3D9 hooks and 318 SPIR-V shaders), and fixed `.wmv` cutscene decoding (opening `op.wmv` and in-game videos).
  - RB1 fight-state detection (automatic Menu ↔ Fight touch layout switching, automatic Tenkaichi 3 mode and physical controller remapping).
  - Automatic **microSD** storage discovery for extracted game discs.
- **Dedicated RB1 Controls & Budokai Tenkaichi 3 Port (Physical + Touch):**
  - Raging Blast, Modern (with dedicated `RB+B` button in RB1) and full **Tenkaichi 3** scheme across both RB1 and RB2 (physical pad and touch: `L1` for Throw/Wall Crash, `LS ↓ + L1` for Ground Throw, `○ + LS ←/→` for Super Attack Deflect, `R3/L3` hold for transformation diamond / quick tap to revert in RB1, `L2 + △` hold to charge Super Attacks).
  - Updated controls guide, touch editor, per-game physical remap profiles and in-game menu for RB1 and RB2.
- **ZeroFG v1.3.0 (up to 120 FPS) & Adreno 8xx Turnip Guard:**
  - Built-in Renut frame generation with **Off**, **ReallyZero** and **Zero** modes (live hot-reload in the in-game menu, automatic 120 Hz display switching, 0% overhead when off).
  - `turnip_a8xx_preempt_guard` for Adreno 8xx on Mesa Turnip and compatibility backend for Mali GPUs.
- **Independent Local Multiplayer (Offline P1 vs P2):**
  - **Two controllers** and **Controller + Touch** modes with live P1/P2 swap in the in-game menu and strict per-player input isolation.
- **Graphics, Stability & Issue Fixes:**
  - **Missing water in Renut (#3):** fixed water rendering in RB2 (Planet Namek, Islands, Lakes).
  - **Mali GPU stability (#13, #10):** 4-descriptor-set limit support, automatic serial pipeline compilation and disabled point-sprite GS to prevent Mali driver crashes.
  - **Driver download hang (#10):** fixed UI freeze in the Drivers tab on network/download errors.
  - **Rumble / Haptics (#9, #11):** dedicated controller and phone vibration toggles in Controls.
- **Offline Mods & Non-Blocking ISO Verifier:**
  - Per-title offline VFS mod overlay (`files/mods_rb1/` and `files/mods_rb2/`) without modifying original disc files.
  - Non-blocking ISO verifier with a *"Continue anyway"* option for alternative or modified ISOs.

### Español
- **Dragon Ball: Raging Blast 1 (USA) — Port nativo ARM64 + Launcher unificado (RB1 + RB2):**
  - Selector unificado de juegos con temas propios (Solar Cobalt para RB1 y Ember para RB2) y aislamiento total de partidas, ajustes, controles, mods y caché por título.
  - Recompilación nativa ARM64 (APK universal Armv8.2 + Armv8.0), renderizador Vulkan Renut completo para RB1 (33 hooks D3D9 y 318 shaders SPIR-V) y corrección de la decodificación de cinemáticas `.wmv` (intro `op.wmv` y demás vídeos).
  - Detección del estado de combate en RB1 (cambio automático Menú ↔ Combate en los controles táctiles, activación automática del modo Tenkaichi 3 y remapeo de mando físico).
  - Detección automática de almacenamiento **microSD** para discos extraídos.
- **Controles dedicados de RB1 y Budokai Tenkaichi 3 (Mando físico + Táctil):**
  - Esquemas Raging Blast, Moderno (con botón dedicado `RB+B` en RB1) y port completo de **Tenkaichi 3** en RB1 y RB2 (mando físico y táctil: `L1` para Agarre/Wall Crash, `LS ↓ + L1` para Ground Throw, `○ + LS ←/→` para Super Attack Deflect, `R3/L3` mantenido para transformaciones / toque rápido para revertir transformación en RB1, `L2 + △` para cargar Super Attacks).
  - Guía de controles, editor táctil, perfiles de remapeo físico y menú en juego adaptados para RB1 y RB2.
- **ZeroFG v1.3.0 (hasta 120 FPS) y protección Adreno 8xx Turnip:**
  - Generación de cuadros integrada en Renut con modos **Desactivado**, **ReallyZero** y **Zero** (ajustable en vivo desde el menú en juego, cambio automático a 120 Hz y 0% de carga cuando está desactivado).
  - Protección `turnip_a8xx_preempt_guard` para Adreno 8xx con Mesa Turnip y modo de compatibilidad para GPUs Mali.
- **Multijugador Local Independiente (Offline P1 vs P2):**
  - Modos **Dos mandos** y **Mando + Táctil** con intercambio en vivo de P1/P2 desde el menú en juego, sin interferencia cruzada entre jugadores.
- **Correcciones gráficas, estabilidad e incidencias:**
  - **Agua invisible en Renut (#3):** corregido el renderizado del agua en RB2 (Planeta Namek, Islas, Lagos).
  - **Estabilidad en GPUs Mali (#13, #10):** soporte al límite de 4 descriptor sets, compilación serial automática de pipelines y desactivación de point-sprite GS para evitar cierres en el driver Mali.
  - **Bloqueo al descargar drivers (#10):** corregido el bloqueo de la interfaz en la pestaña Drivers ante errores de red o descarga.
  - **Vibración / Háptica (#9, #11):** opciones dedicadas de vibración para el mando y el teléfono.
- **Mods offline y verificador de ISO no bloqueante:**
  - Capa VFS de mods offline por juego (`files/mods_rb1/` y `files/mods_rb2/`) sin modificar los archivos originales del disco.
  - Verificador de ISO no bloqueante con opción *"Continuar de todos modos"* para copias o ISOs modificadas.

## 0.3.2 — 2026-11-28

### Português (BR)
- **Idioma do jogo (sistema Xbox 360) (#8):** nova opção em **Mais → Sobre → Aplicativo → Idioma do jogo** (Celular/automático, Inglês, Espanhol, Francês, Alemão, Italiano e Japonês). O `XGetLanguage` no SDK agora respeita `--user_language` (antes ficava fixo em inglês), liberando o espanhol e o francês já presentes na ISO americana.
- **Editor de controles: D-Pad completo (#7):** adicionados os botões direcionais (`↑`, `↓`, `←`, `→`) em **Botões do controle** e `←`, `→`, `L3`, `R3` no editor de macros, permitindo adicionar D-Pad Esquerda/Direita diretamente para usar a fusão.
- **Otimização de CPU, pacing e temperatura (#5):**
  - Backoff cooperativo nos loops de espera em `NtYieldExecution` (`rb2_yield_backoff_us`, ajustável ao vivo), reduzindo o uso contínuo de 80–100% nos cores grandes e o aquecimento.
  - Fim do duplo pacing no Renut (`rb2_renut_skip_vsync_timer`): o timer antigo de vsync é desativado quando o Renut está ativo, deixando o ritmo dos quadros com o próprio Renut.
  - Afinidade de threads no Renut: chips com cores médios fortes (≥ 3,2 GHz) agora mantêm o jogo fora do prime core por padrão (como no modo 5), evitando picos de 100% e calor excessivo.

### English
- **Game language (Xbox 360 system language) (#8):** new option under **More → About → App → Game language** (Phone/auto, English, Spanish, French, German, Italian, Japanese). `XGetLanguage` in the SDK now returns `--user_language` instead of hardcoded English, unlocking Spanish and French built into the USA disc.
- **Controls editor: full D-Pad support (#7):** added D-Pad directions (`↑`, `↓`, `←`, `→`) under **Pad buttons** and `←`, `→`, `L3`, `R3` in the macro editor, making it easy to add D-Pad Left/Right for Fusion.
- **CPU, pacing and thermal optimizations (#5):**
  - Cooperative backoff on `NtYieldExecution` spin-wait loops (`rb2_yield_backoff_us`, hot-reloadable), cutting constant 80–100% big-core usage and heat.
  - Removed double pacing on Renut (`rb2_renut_skip_vsync_timer`): the legacy vsync timer is skipped when Renut is active so Renut paces swaps on its own grid.
  - Renut thread affinity: chips with strong mid cores (≥ 3.2 GHz) now keep the game off the prime core by default (matching mode 5) to prevent 100% prime-core spikes and thermal throttling.

### Español
- **Idioma del juego (sistema Xbox 360) (#8):** nueva opción en **Más → Acerca de → Aplicación → Idioma del juego** (Móvil/automático, Inglés, Español, Francés, Alemán, Italiano y Japonés). `XGetLanguage` en el SDK ahora respeta `--user_language` en lugar de quedarse fijo en inglés, desbloqueando el español y el francés incluidos en el disco USA.
- **Editor de controles: cruceta (D-Pad) completa (#7):** añadidos los botones direccionales (`↑`, `↓`, `←`, `→`) en **Botones del mando** y `←`, `→`, `L3`, `R3` en el editor de macros, permitiendo añadir D-Pad Izquierda/Derecha directamente para la fusión.
- **Optimizaciones de CPU, ritmo de cuadros y temperatura (#5):**
  - Espera cooperativa (backoff) en los bucles activos de `NtYieldExecution` (`rb2_yield_backoff_us`, ajustable en vivo), reduciendo el uso constante del 80–100% en los núcleos grandes y el calentamiento.
  - Eliminado el doble pacing en Renut (`rb2_renut_skip_vsync_timer`): el temporizador de vsync anterior se omite con Renut activo para que Renut controle el ritmo de los cuadros directamente.
  - Afinidad de hilos en Renut: los chips con núcleos medios potentes (≥ 3,2 GHz) mantienen el juego fuera del núcleo prime por defecto (como en el modo 5), evitando picos al 100% y sobrecalentamiento.

## 0.3.1 — 2026-11-19
Not tested on a device yet (none was free): built and checked on the PC only.

- **Game did not open (#1, #2, #4).**
  - Adreno 6xx on the phone's own driver (Snapdragon 860/865, Adreno 640/650) lacks what the Renut needs. The game
    closed; it now runs on Xenia instead, and Graphics → Renderer says why. A Turnip from the Drivers tab brings the
    Renut back.
  - Since 0.3.0 Xenia could not start on any phone ("GPU plugin 'xenos' not found"), and drivers from the Drivers tab
    (Turnip) failed to load ("the driver found no GPU"): both looked for their files next to the unpacked game instead
    of in the APK's library folder. Fixed.
- **Renut fixes from Zandatsu** (same renderer):
  - Mali-G710/G720/G925 (POCO X7 Pro, X8 Pro, Pixel 7, Dimensity 9000–9400): picture cut to a corner. Viewport and
    scissor are set again in each render pass, the screen output has its own command list, and each scissor change on
    three-digit Mali opens its own pass.
  - Mali-G615 crash while compiling shaders and PowerVR BXM crash at start: the shader the driver dies on is recorded,
    pipelines are then compiled one at a time, and one that kills the driver twice is skipped.
  - Infinite shader constants become the largest finite value (0 × inf = 0 as on the Xbox 360; black sky on Mali in
    Zandatsu). May also fix the missing water on Adreno (#3), still to confirm.
  - The log names the Vulkan driver and its version.
- **Xenia:** occlusion queries off outside Adreno (the Mali-G57 driver crashes in them).
- **Graphics → Renderer:** on Adreno without a Turnip driver, a warning says to use Turnip for the Renut, with a button to the Drivers tab.
- **Touch controls: swipe buttons.** Fewer buttons on screen: touch, slide towards a direction, lift.
  - Transform: holds RT (Tenkaichi 3: R3) and the slide picks the diamond slot (↑ Y/△, → B/○, ↓ A/✕, ← X/□).
  - Super Attacks (Tenkaichi 3: L2 + △): tap = Super Attack 1, slide ↑ = Ultimate, → / ↓ / ← = Super Attacks 2, 3, 4.
  - Guard (Tenkaichi 3: ○): hold to block, slide ↑ counter, → throw, ↓ vanishing, ← sway.
  - Flight: slide ↑ to ascend, ↓ to descend.
  - Raging Blast goes from 11 to 9 fight buttons, Tenkaichi 3 from 12 to 9 (the L1 that did nothing is gone).
  - Everything stays editable: the editor adds any swipe or one-tap button and sets what each direction, the tap and
    the hold do. Fight layouts saved by 0.3.0 are replaced by the new defaults once (menu layouts stay).
  - Tenkaichi 3 on a physical controller: with R3 held, ○ now picks the diamond's right slot (it was guard).

## 0.3.0 — 2026-11-15
First public release.

- **Universal APK.**
  - One APK for every ARM64 phone, with an Armv8.2 engine and an Armv8.0 engine (CPUs without LSE atomics, e.g.
    Snapdragon 665), picked at run time.
  - The recompiled game is encrypted with a key that comes from your own `default.xex`, and is unpacked on the first
    Play after you import your disc.
- **Updates.** The launcher looks for new versions on GitHub (More → About → Updates) and installs them over the old
  one, keeping the game, saves and settings.
- **Renderers.** Renut, the native Direct3D renderer, is the default; Xenia stays as an alternative.
  - Renut has a resolution choice from 360p to 4K, bilinear, FSR 1 and CAS filters, and bloom and shadow toggles.
  - The in-game menu changes all of them live.
- **Weak devices** start at 360p with bloom and shadows off: Adreno below 630, entry Mali (G51/G52/G57/G71/G72) and
  Armv8.0 CPUs. 120 FPS is hidden on 60 Hz screens.
- **Touch controls.**
  - Three fight schemes: Raging Blast, Modern and Tenkaichi 3.
  - Pro, Normal and Casual layouts, and an editor.
  - Switches automatically between the menu and fight layouts, also on the end-of-fight menu.
  - New default layouts: the shoulder actions sit in an arc around the four main buttons, and keep their shape on
    wide (20:9) and square (RG Cube) screens.
  - Controls → "How the controls work": every on-screen button of each scheme, numbered on a drawing.
- **Physical controller remap.** Controls → Physical controller → Remap buttons: a drawing of the pad, one profile for
  Raging Blast and one for Tenkaichi 3, swap A/B X/Y, defaults. It applies in fights only; menus keep the pad's own
  buttons, and the touch controls are never remapped.
- **Drivers.** No driver comes inside the APK any more. Download Turnip (Adreno) or PanVK (Mali) in the Drivers tab;
  Adreno 6xx phones such as the Mi A3 need a Turnip for Renut.
- **Launcher.** In Portuguese, English and Spanish, and fits square screens (RG Cube).
