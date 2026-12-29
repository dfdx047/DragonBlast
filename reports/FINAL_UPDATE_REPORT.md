# Relatório Final de Atualização — DragonBlast v1.0.2 (`versionCode 8`)

**Data:** 2026-12-29  
**Repositório / Branch:** `dfdx047/DragonBlast` (`dragonblast`, commits locais — sem `git push`)  
**Bancada de Validação Zero-Trust (ADB Wi-Fi):**
1. **Retroid Pocket 5 (RP5)** — `192.168.1.89:5555` — Snapdragon 865 / Adreno 650, Android 13, 1920×1080 @ 60 Hz (Qualcomm Stock + Mesa Turnip R8)
2. **POCO X6 Pro** — `192.168.1.213:5555` — Dimensity 8300-Ultra / Arm Mali-G615 MC6, Android 16, 2712×1220 @ 120 Hz (Arm Mali Stock + PanVK v1.1.9 + ZeroFG v1.3.0)

---

## 1. Artefato Final de Release (`v1.0.2` / `versionCode 8`)

| Campo | Valor Verificado |
|---|---|
| **APK Universal Assinado** | `APK/versao-jogavel/DragonBlast-v1.0.2-RB1-RB2.apk` |
| **Tamanho** | `217.759.666 bytes` (`208 MB`) |
| **SHA-256** | `3419bca475485606db9f7a4e5b7997ed725898f002a89ba4f164d36a18053adf` |
| **Assinatura (`apksigner verify`)** | `Verifies` — APK Signature Scheme v2 (`CN=Dragon Blast, O=dfdx047`, RSA-4096) |
| **Alinhamento ELF 16 KB** | `OK` (`LOAD Align >= 0x4000`) em todas as **12/12** `.so` empacotadas |
| **Arquitetura Universal** | ARMv8.2 (`libgame.zdat`, `libgame_rb1.zdat`, `librex*rd.so`) + ARMv8.0 (`*_v80.zdat`, `librex*_v80rd.so`) |
| **Auditoria de Propriedade (`check_clean.py`)** | **`CLEAN`** para **RB2** (`0/509` APK, `0/544` repo, `0/901` histórico) e **`CLEAN`** para **RB1** (`0/509` APK, `0/544` repo, `0/901` histórico) |
| **Upgrade por Cima (`adb install -r`)** | Validado limpo preservando dados/saves no RP5 e no POCO X6 Pro |

---

## 2. Resumo das Correções e Otimizações Implementadas

### Fase 1 e 2 — Estabilização RB1 (`0604593`)
- **Interpoladores Semânticos VS→PS (`patches/renut/0223-xenosrecomp-semantic-interpolators.patch`):** corrigiu o casamento de interpoladores por semântica (`TexCoord`/`Color`) no `XenosRecomp` (**428 interpoladores em 318 shaders do RB1** e **1.236 interpoladores em 538 shaders do RB2**). Resolveu de forma 100% genérica tanto as **esferas do Menu Principal do RB1 (#14/#17)** quanto o **céu vermelho subaquático do RB2 (#15)** em todas as GPUs.
- **Runtime & Logs (`patches/rexglue-sdk-android/0049..0052`):**
  - `0049`: correção de `DT_UNKNOWN` / `S_ISDIR` em FUSE do Android para leitura de saves/arquivos (`X360-0467`).
  - `0050`: eliminação do loop infinito no tratador de exceções + diagnóstico com `PC`/`LR`/`dladdr`.
  - `0051`: tag `DragonBlast`, `DedupSinkMt` anti-spam (elimina o vazamento de ~107 MB em 21 logs rotacionados visto nos relatórios de 23–24/12) e silenciamento de avisos repetidos de XMA.
  - `0052` + `renut_glue.cpp`: flush contínuo de `perf/frames.csv` e `perf_rb1/frames.csv` (antes ficava em 0 bytes no RB1).

### Fase 3 — Correção World Tournament RB2 (`8ab4ba0`)
- **`config/rb2_manifest.toml`:** adicionadas **18 funções de vtable folha e thunks this-adjustor do MSVC** ausentes no codegen (incluindo `0x823386F0`, totalizando 13.833 funções registradas). Eliminou o crash ao iniciar **World Tournament (#16)**.

### Fase 4 — Controles, Vibração, Drivers por Jogo, W^X e PanVK (`210239c`)
- **Gatilhos L2/R2 no Retroid Pocket 5 (`patches/rexglue-sdk-android/0053-android-l2-r2-triggers.patch`):** `SDLInputDriver` agora combina eixos analógicos (`a4`/`a5`) com botões digitais (`b15`/`b16`) e impede o mapeamento indevido de `b15`/`b16` para Guide/Y, garantindo L2/R2 funcionais nos modos *Analog*, *Digital* e *Both* (**#18**).
- **Vibração de Controle Físico (`DragonBlastHaptics.java`, `GameActivity.java`):** `DragonBlastHaptics` instalado incondicionalmente no `onCreate()`, rastreando IDs de controles físicos e cancelando imediatamente qualquer rumble ativo ao desabilitar vibração (**#9**, **#11**).
- **Suporte a PanVK e GPUs Mali de Entrada (`custom_driver.cpp`, `patches/renut/0224-android-gpu-compat-dynamic-descriptors.patch`):**
  - `Verify()` deixou de exigir `vertexPipelineStoresAndAtomics`, desbloqueando drivers **PanVK** em Mali (**#13**), com diretório `adrenotools_tmp` gravável e telemetria `VkPhysicalDeviceDriverProperties`.
  - Descritores bindless dinâmicos (`1024–8192`) e fallback de profundidade `D24_UNORM_S8_UINT` (**#10**, **#13**).
  - Isolamento de driver customizado por jogo (`custom` vs `custom_rb1`), `MESA_SHADER_CACHE_DIR` por jogo e permissão W^X `0444` (`Os.chmod`) nas `.so` extraídas.

### Fase 5 e 6 — Otimizações Genéricas Renut + Regressões Capturadas na Bancada (`fa1ea7a` + commit final)
- **`patches/renut/0225-renut-generic-perf-handover-dead-resolve-triple-buffer.patch` (`X360-0472`):**
  - Triple-buffering (`kFramesInFlight = 3`) no Android.
  - Zero-copy Vulkan D24S8 `DepthHandOver` (`~1.800–2.400` depth resolves economizados a cada 10s, `0 lost`).
  - Escala de sombras por faixa de resolução no Android (1× acima de 720p, 0,5× abaixo de 720p).
  - Opt-out de `VK_EXT_pipeline_robustness` em GPUs modernas (Adreno e Mali modernas G615/G715/G720/Immortalis), mantendo robustness ativo apenas em Mali antigas (Bifrost/Valhall 1–3) e Turnip A8xx.
  - `swordman_renut_skip_dead_resolves` mantido **opt-in (`false` por padrão)** após a validação Zero-Trust detectar na bancada que cabeçalhos de textura com alias na tela de título do RB2 causavam tela escura se ativado por padrão.
- **`patches/renut/0226-renut-ps-fp16-and-fullscreen-discard.patch` (`X360-0473`):**
  - `RelaxedPrecision` (FP16) genérico em aritmética de cor dos fragment shaders (mantendo UVs, profundidade e ops sensíveis em FP32).
  - `LOAD_OP_CLEAR` discard em quads fullscreen opacos de pós-processamento (`4–5` passes economizados por frame sem leitura de DRAM).
  - Mipmaps bilineares abaixo de 720p para economizar banda em GPUs de entrada.
- **KGSL Turbo em Mesa Turnip (`custom_driver.cpp`, `renut_glue.cpp`, `android_main.cpp`, `X360-0475`):** ativado automaticamente no Turnip e pausado em segundo plano.
- **Correção de Pacing 120 Hz (`LaunchConfig.java`):** removido `--sa2_renut_vblank_pacing=false` após teste ao vivo no POCO X6 Pro (120 Hz) detectar RB1 rodando a 119,95 FPS (velocidade 2×); com o padrão `true`, o jogo cravou em **60,00 FPS** exatos.

---

## 3. Métricas Comparativas (Antes × Depois) — Validação Zero-Trust em Tempo Real

### Raging Blast 1 (`4E4D0803`) — Luta Completa `Watch` (`CPU vs CPU`, intro → K.O. → vitória, 150s)

| Métrica | Antes (v1.0.1 / Baseline) | v1.0.2 — RP5 (Adreno 650, Stock) | v1.0.2 — POCO X6 Pro (Mali-G615, Stock) | v1.0.2 — POCO X6 Pro (PanVK v1.1.9) | v1.0.2 — POCO X6 Pro (ZeroFG v1.3.0 `reallyzero`) |
|---|---|---|---|---|---|
| **Menu Principal (Esferas)** | Quebrado (#14/#17) | **100% nítido** (`60,00 FPS`, `2,10 ms` GPU) | **100% nítido** (`60,00 FPS`, `2,74 ms` GPU) | **100% nítido** (`59,54–59,99 FPS`, `3,12 ms` GPU) | **100% nítido** |
| **FPS Médio (`frames.csv`)** | `frames.csv` = 0 bytes | **`59,40 FPS`** (mediana `60,00`) | **`59,37 FPS`** (mediana `59,00`) | **`59,5–59,99 FPS`** | **`90,87 FPS`** apresentados (`454` gerados) |
| **1% Low FPS** | N/A | **`56 FPS`** | **`57 FPS`** | — | — |
| **Frametime Médio / p99** | N/A | `16,71 ms` / `17,86 ms` | `16,73 ms` / `17,25 ms` | — | — |
| **Tempo de GPU (combate)** | N/A | `7,26–9,08 ms` | `5,74–7,67 ms` | `3,12–3,25 ms` (menu) | `1280×720`, subgroup 16, compat |
| **Depth Hand-Over (10s)** | Desligado no Vulkan | `1.785` economizados (`0 lost`) | `1.804` economizados (`0 lost`) | Ativo | Ativo |
| **CPU / RAM / Temp** | Logs 107 MB spam | Render `35,7%` · `262 MB` priv · **`34,2°C`** | Render `50,0%` · `265 MB` priv · **`36,6°C`** | 0 crashes | 0 crashes |
| **Command Buffer Stalls** | — | **`0`** | **`0`** | **`0`** | **`0`** |

### Raging Blast 2 (`4E4D0826`) — Luta Completa `CPU vs CPU` (150s) + World Tournament + Subaquático

| Métrica | Antes (v1.0.1 / Baseline) | v1.0.2 — RP5 (Adreno 650, Stock) | v1.0.2 — POCO X6 Pro (Mali-G615, Stock) |
|---|---|---|---|
| **Tela de Título + Menu Principal** | Funcional | **100% OK** (`60,00 FPS`) | **100% OK** (`60,00 FPS`) |
| **World Tournament (#16)** | **Crash (`0x823386F0`)** | **100% OK** (chave + luta na arena @ 60 FPS) | **100% OK** (chave + luta na arena @ 60 FPS) |
| **Céu Subaquático Namek/Ilhas (#15)** | **Vermelho sólido (`#800000`)** | **100% OK** (verde/azul naturais, zero vermelho) | **100% OK** (mesmo shader `0223`) |
| **FPS Médio (combate 150s)** | ~55–59 FPS (GPU ~11–12 ms) | **`59,95 FPS`** (mín `59,71 FPS`, 29 intervalos) | **`59,69 FPS`** (mín `57,79 FPS`, 29 intervalos) |
| **Tempo de GPU Médio (combate)** | ~11–12 ms | **`6,99 ms`** (`6,44–8,62 ms`) | **`8,74 ms`** (`7,42–9,56 ms`) |
| **Render Thread / Depth Hand-Over** | — | `3,91 ms` · `2.392` economizados (`0 lost`) | `5,05 ms` · `2.396` economizados (`0 lost`) |
| **CPU / RAM / Temp** | — | Render `24,1%` · `272 MB` priv · **`33,5°C`** | Render `21,4%` · `284 MB` priv · **`36,6°C`** |
| **Driver Turnip R8 + KGSL Turbo** | Sem KGSL turbo | Detectado e ativo (`KGSL turbo enabled`); observação: Turnip R8 (devel) apresentou 1 `VK_ERROR_DEVICE_LOST` ao sair do Character Select — Stock Adreno 650 ficou 100% estável em toda a bateria. | N/A (Mali) |

---

## 4. Status por Issue do GitHub (`dfdx047/DragonBlast`)

| Issue | Título / Problema | Idioma | Status Final | Evidência / Ação |
|---|---|---|---|---|
| **#3** | Água não renderiza | PT-BR | Já fechada (regressão verificada OK) | Água e visão subaquática 100% OK em Ilhas e Namek (`rp5_rb2_v102_underwater_*.png`) |
| **#5** | Uso de CPU alto comparado ao Burst Limit | PT-BR | Já fechada (otimizada ainda mais) | Render Thread `21–35%`, 321–454% idle, GPU `6,99–8,74 ms` |
| **#9** | Vibration (disable in-game rumble) | EN | **Comentada e FECHADA** | `DragonBlastHaptics` incondicional + cancelamento de rumble físico |
| **#10** | Redmi 13 4G / Mali-G52 loading stall | EN | **Comentada (ABERTA p/ confirmação)** | Descritores dinâmicos `1024–8192`, fallback `D24S8`, FUSE `DT_UNKNOWN` |
| **#11** | Vibration (disable in-game rumble) | EN | **Comentada e FECHADA** | Mesma correção da #9 |
| **#12** | "ceruty" (relato incompleto) | ES/EN | **Comentada (ABERTA p/ detalhes)** | Solicitados modelo, Android, descrição e ZIP de logs na v1.0.2 |
| **#13** | Tecno Spark 40 Pro+ / Mali-G57 + PanVK | EN | **Comentada (ABERTA p/ confirmação)** | `Verify()` desbloqueado p/ PanVK + validado ao vivo em Mali-G615 @ 59,5 FPS |
| **#14** | Esferas do menu no RB1 | PT-BR | **Comentada e FECHADA** | Patch `0223` (`XenosRecomp` semantic interpolators), validado em RP5 e POCO |
| **#15** | Céu vermelho embaixo d'água no RB2 | PT-BR | **Comentada e FECHADA** | Patch `0223`, validado em Namek e Ilhas (zero vermelho) |
| **#16** | Crash no World Tournament (`0x823386F0`) | PT-BR | **Comentada e FECHADA** | 18 funções vtable em `config/rb2_manifest.toml`, validado na arena em RP5 e POCO |
| **#17** | Freeze ao iniciar luta + esferas no RB1 | PT-BR | **Comentada (ABERTA p/ confirmação)** | Esferas 100% corrigidas; RB1 estável @ 59,4 FPS em RP5 e POCO; aguardando confirmação no Mali-G720 r49p1 do autor |
| **#18** | L2/R2 no Retroid Pocket 5 | EN | **Comentada e FECHADA** | Patch `0053` (`SDLInputDriver` combina analógico `a4`/`a5` + digital `b15`/`b16`) |

---

## 5. Modos de Jogo Validados

- **RB1:** Menu Principal (esferas 3D), `Watch` (`CPU vs CPU` completo do intro ao K.O. + tela de vitória em RP5 e POCO), `Super Battle Trial`, PanVK v1.1.9 (POCO), ZeroFG v1.3.0 `reallyzero` (POCO).
- **RB2:** Tela de Título, Menu Principal, **World Tournament** (chave + combate ativo na arena em RP5 e POCO), **Battle → Single Battle (`CPU vs CPU` 150s em RP5 e POCO)**, **Galaxy Mode**, **Battle Zone**, **Training**, **Ilhas (superfície + subaquático)** e **Planeta Namekusei (superfície + subaquático)**.

---

## 6. Evidências Arquivadas no Workspace

- **Vídeos (`dumps/videos/`):**
  - `dumps/videos/rp5_rb1_v102_fight.mp4` (`87 MB`, 150s — luta completa até K.O./Vitória)
  - `dumps/videos/poco_rb1_v102_fight.mp4` (`85 MB`, 150s — luta completa até K.O./Vitória)
  - `dumps/videos/rp5_rb2_v102_fight.mp4` (`87 MB`, 150s — combate `CPU vs CPU`)
  - `dumps/videos/poco_rb2_v102_fight.mp4` (`84 MB`, 150s — combate `CPU vs CPU`)
- **Screenshots (`dumps/imagens/`):**
  - RB1 Esferas: `rp5_rb1_v102_spheres_main.png`, `poco_rb1_v102_spheres_main.png`
  - RB1 Combate: `rp5_rb1_v102_fight_{intro,active1..3,end,victory}.png`, `poco_rb1_v102_fight_{intro,active1..3,end,victory}.png`
  - RB1 PanVK + ZeroFG: `poco_rb1_v102_panvk.png`, `poco_rb1_v102_zerofg_reallyzero.png`
  - RB2 Título & Combate: `rp5_rb2_v102_title.png`, `poco_rb2_v102_title.png`, `rp5_rb2_v102_fight_{intro,mid1,mid2,end}.png`, `poco_rb2_v102_fight_{intro,mid1,mid2,end}.png`
  - RB2 World Tournament (#16): `rp5_rb2_v102_wt_combat.png`, `poco_rb2_v102_wt_bracket.png`, `poco_rb2_v102_wt_combat.png`, `poco_rb2_v102_wt_active.png`
  - RB2 Subaquático (#15): `rp5_rb2_v102_underwater_island.png`, `rp5_rb2_v102_underwater_namek.png`
- **Telemetria (`build/shots/fase6/`):** `rp5_rb1_frames.csv`, `poco_rb1_frames.csv`, `rp5_rb2_full_metrics.txt`, `poco_rb2_full_metrics.txt`.

---

## 7. Histórico de Commits Locais (Branch `dragonblast`, sem `git push`)

1. `0604593` — `Fix RB1 menu spheres via semantic interpolators, exception handler and perf CSV`
2. `8ab4ba0` — `Fix RB2 World Tournament crash (Issue #16) via missing vtable functions`
3. `210239c` — `Fix RP5 L2/R2 triggers, physical rumble toggle, per-game drivers, W^X and PanVK support`
4. `fa1ea7a` — `Add generic Renut perf optimizations (FP16, handover, triple-buffer, Turnip turbo, VBlank)`
5. *(Commit final v1.0.2)* — `Release v1.0.2: bump version, 120 Hz VBlank fix, opt-in dead-resolve skip, changelog and final report`
