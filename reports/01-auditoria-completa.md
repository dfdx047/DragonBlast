# Auditoria Completa — DragonBlast (v1.0.1 → v1.0.2)

Data: 2026-12-28
Escopo: Auditoria integral de todas as issues abertas (`dfdx047/DragonBlast`), autópsia dos logs reais de usuários (`20261223` e `20261224`), análise do pacote PanVK (`panvk_faux123_v1.1.9.adpkg.zip`), revisão direta do código-fonte (core C/C++ RB1/RB2, Renut/Vulkan, ReXGlue SDK, Launcher Kotlin/Java) e cruzamento com `Xbox360-Patches` (X360-0467 a X360-0478).

---

## 1. Status da Fase 0 (Bancada Wi-Fi & ISOs)

| Aparelho | Serial Wi-Fi | GPU / Android | Espaço Livre | Baseline v1.0.1 | ISOs RB1/RB2 |
|---|---|---|---|---|---|
| **Retroid Pocket 5** | `192.168.1.89:5555` | Adreno 650 / Android 13 | 51 GB | Instalado (`adb install -r` OK) | RB1 (`4E4D0803`) + RB2 (`4E4D0826`) transferidos |
| **POCO X6 Pro** | `192.168.1.213:5555` | Mali-G615 MC6 / Android 16 | 322 GB | Aguardando confirmação `AdbInstallActivity` do HyperOS (`INSTALL_FAILED_USER_RESTRICTED`) | Pendente após instalação |

- **ISOs Redump validadas (XEX2):**
  - **RB1 USA:** `TitleID = 4E4D0803`, `MediaID = 27BD6978`, `default.xex` = 7.512.064 bytes (`sha256=b013ce4a2671ec0c...`), 3,3 GB extraídos.
  - **RB2 USA Rev 1:** `TitleID = 4E4D0826`, `MediaID = 45ACA4A0`, `default.xex` = 7.151.616 bytes (`sha256=d0291e647c33a583...`), 5,4 GB extraídos.
- **Segurança Git:** `android/keystore.properties` confirmado no `.gitignore` e **não rastreado** (`git ls-files android/keystore.properties` vazio).

---

## 2. Autópsia dos Logs Reais de Usuários (RB1 — 23/12 e 24/12)

Ambos os pacotes vieram de um **Xiaomi 2412DPC0AG (rodin, Dimensity 8400 / MT6899 / Mali-G720 MC7, Android 17 / API 37, Vulkan 1.3)** rodando RB1 (`4E4D0803`) no **Renut**:

1. **Explosão de 107 MB em 21 arquivos rotacionados (`rb1.log`..`rb1.20.log`, 24/12):**
   - **Linha exata (99,99% do arquivo):**
     `[error] [sys] [t22711] Unhandled guest access violation: read of guest 0x00000008 (host 0x0000000100000008) on thread 0xF800009C`
   - **Causa raiz #1 (Loop infinito de SIGSEGV no SDK):** em `build/rexglue-sdk-android/src/core/exception_handler_posix.cpp` (fim de `ExceptionHandlerCallback`), quando nenhum handler trata o `SIGSEGV` (`MMIOHandler::ExceptionCallback` → `Memory::AccessViolationCallback` retorna `false`), o signal handler **retorna normalmente sem restaurar o handler original nem abortar**. No ARM64/Linux isso faz a CPU re-executar infinitamente a mesma instrução de load em `0x00000008`, congelando a thread guest e disparando milhões de logs/segundo (107 MB em disco).
   - **Causa raiz #2 (Ausência de anti-spam no logger):** `build/rexglue-sdk-android/src/core/logging.cpp` não possui rate-limiting/deduplicação nem no sink de arquivo nem no `AndroidLogSinkMt` (que inclusive ainda usa tag `"dantes_inferno"`). Além disso, no log de 23/12 (`verboseLog=true`), `XMA: Write to unknown register (0601): 00000002/00000003` emitiu 24.197 linhas repetidas em segundos.
   - **Causa raiz #3 (`perf_rb1/frames.csv` = 0 bytes):** `rex::perf::SetCsvLogPath()` abre o arquivo e escreve o header sem `fflush()`, e o `fflush()` só ocorre após 60 chamadas a `rex::perf::WriteCsvFrame()`. Porém, no modo **Renut** (`android/native/src/renut/renut_glue.cpp`), **ninguém chama `rex::perf::WriteCsvFrame()`** — apenas `ResetFrameCounters()` a cada 30 VBlanks! Resultado: `frames.csv` permanece com **0 bytes** tanto em RB1 quanto em RB2 no Renut.
   - **Causa raiz #4 (Freeze ao iniciar luta no RB1 / `DrawVertices 0` no log de 23/12):** No log de 23/12, após `Swap 0..2`, o jogo apresentou `DrawVertices 12` e entrou em 0 draws/s indefinidamente (enquanto áudio continuou a 188 dispatches/s), e no log de 24/12 a thread `0xF800009C` dereferenciou ponteiro nulo (`NULL + 0x8`). Será reproduzido ao vivo no Retroid Pocket 5 e POCO X6 Pro na Fase 2 para capturar o PC exato da thread guest e corrigir a causa raiz no RB1/Renut.

---

## 3. Auditoria de Todas as Issues Abertas (`dfdx047/DragonBlast`)

| # | Estado | Autor | Resumo | Causa Raiz Identificada | Tipo de Correção |
|---|---|---|---|---|---|
| **#18** | OPEN | `amcspworld-dev` | Botões L2 e R2 não funcionam no Retroid Pocket 5 | No RP5 (`VID 0x2022 PID 0x3002`, `Vendor_2022_Product_3002.kl`), o hardware tem `trigger_input_mode` (Analog / Digital / Both) com `KEYCODE_BUTTON_L2`/`R2` (`b15`/`b16`) e `AXIS_LTRIGGER`/`AXIS_RTRIGGER` (`a4`/`a5`, 0..32767). O `SDL_CreateMappingForAndroidGamepad` (`SDL_gamepad.c`) **nunca** mapeia `b15`/`b16` (`KEYCODE_BUTTON_L2`/`R2`) para `lefttrigger`/`righttrigger`, então no modo Digital (ou controles sem eixos analógicos) L2/R2 são descartados; e `SDLInputDriver::OnControllerDeviceButtonChangedLocked` mapeia `button 15 -> GUIDE` e `button 16 -> Y`! Além disso, precisamos verificar a normalização/eixo de `AXIS_LTRIGGER`/`AXIS_RTRIGGER` no RP5 ao vivo. | **Genérica** (Android/SDL3 + `SDLInputDriver`: suporte unificado a gatilhos analógicos + fallback/or digital `BUTTON_L2`/`R2` sem conflito) |
| **#17** | OPEN | `espirrocareca` | RB1 congela ao iniciar luta + esferas do menu principal corrompidas | Freeze confirmado nos logs de 23/12 e 24/12 (`DrawVertices 0` / `read of guest 0x00000008` + loop SIGSEGV infinito em `exception_handler_posix.cpp`). Esferas do menu principal: artefato no Renut (Xenia renderiza normal). | **Genérica** (corrigir causa raiz no RB1/Renut + fix SIGSEGV handler + anti-spam logger) |
| **#16** | OPEN | `739388A` | RB2 crash no World Tournament (`0x823386F0`) | **Confirmado em `rb2.bin` e `rb2_manifest.toml`:** `0x82337BF8 (size 0xAF8)` termina exatamente em `0x823386F0`, e a função seguinte descoberta é `0x82338710`. Entre `0x823386F0..0x8233870C` existe uma função virtual real de 7 instruções (`lwz r9, 0x3C(r3); ...; stw r11, 0xB0(r9); stw r11, 0x5C(r10); blr`) referenciada pela vtable em `0x820D982C`, ausente do manifesto de codegen. Varredura em `.rdata` também identificou thunks `this-adjustor` (`0x823FBDC0`, `0x82402530`, etc.) a auditar. | **Genérica** (adicionar `0x823386F0` + demais funções/thunks válidos em `config/rb2_manifest.toml` e regenerar codegen ARMv8.2 + `_v80`) |
| **#15** | OPEN | `739388A` | Céu fica vermelho embaixo d'água no RB2 (no Renut; não ocorre no RB1) | Reproduzir ao vivo no RP5 e POCO X6 Pro com captura de frame/dump Renut vs Xenia para isolar o passe/shader/estado (blend, clear color, fog, depth handover ou `0216-finite-shader-constants`). | **Genérica** no Renut |
| **#14** | OPEN | `739388A` | Esferas do menu principal não renderizam direito no RB1 (Renut; Xenia normal) | Mesmo bug visual da #17. Auditar via `frame_dump` Renut vs Xenia no menu principal do RB1 (render target, blend, eDRAM resolve, shader ou formato de textura). | **Genérica** no Renut |
| **#13** | OPEN | `Doomz79` | Helio G200 / Mali-G57 MC2: `maxBoundDescriptorSets = 4` + PanVK rejeitado por `lacks a required feature` | 1) O layout de 4 descriptor sets já foi adicionado (`0217-mali-four-descriptor-sets`), mas falta tabela bindless dinâmica `1024..8192` e fallback `D24S8` (`X360-0474`). 2) **BUG ENCONTRADO em `android/native/src/custom_driver.cpp:140`**: `Verify()` exige `features.vertexPipelineStoresAndAtomics`, rejeitando drivers PanVK em GPUs Mali onde o Renut funciona perfeitamente sem essa feature! | **Genérica** (`custom_driver.cpp` + `renut_glue.cpp` + `X360-0474`) |
| **#12** | OPEN | `layygarcia40-spec` | Título/corpo apenas `"ceruty"` (sem descrição/log) | Issue sem informações técnicas; responder educadamente pedindo detalhes (dispositivo, jogo, log) ou orientando como reportar. | Triagem / resposta |
| **#11** | OPEN | `jalalhardo` | Pedir opção para desativar vibração in-game ao acertar/levar golpes | Opção `game_rumble` + `DragonBlastHaptics.java` já foi implementada na v1.0.0/v1.0.1, mas precisa validação em combate real no RP5 e POCO X6 Pro (verificar também se `DragonBlastHaptics.install()` é chamado quando controles touch estão ocultos/desligados e só há controle físico!). **BUG POTENCIAL ENCONTRADO:** `DragonBlastHaptics.install()` só é chamado dentro de `DragonBlastPad.attach()` — se `touchMode == OFF` ou pad virtual não anexar, `DragonBlastHaptics` nunca é instalado e `game_rumble = false` não desliga a vibração de controles físicos! | **Genérica** (instalar `DragonBlastHaptics` incondicionalmente em `GameActivity` / `SDLControllerManager` + validar em combate real) |
| **#10** | OPEN | `GMUAGMUA` | Redmi 13 4G (Helio G91 Ultra / Mali-G52, Android 16) trava em "Downloading" (Now Loading) no menu inicial | Mali-G52 tem `maxBoundDescriptorSets = 4` e driver legado (Bifrost) que falha/trava sem `4-descriptor-sets` (`0217`), tabela bindless adaptativa (`1024..8192`), `D24S8` fallback e `pipelineRobustness` mantido ligado (`X360-0474`/`X360-0475`), além de W^X `0444` no Android 16. | **Genérica** + `GpuQuirk` isolado para Mali legada (robustness) |
| **#9** | OPEN | `xhero3997-jpg` | Mesmo pedido da #11 (opção para desativar vibração in-game) | Mesmo achado da #11 (`DragonBlastHaptics.install()` precisa rodar sempre, não só quando `DragonBlastPad.attach()` roda). | **Genérica** |
| **#3** | CLOSED (auditar) | `829278` | Água não renderiza no RB2 (Renut) | Patch `0220-rb2-water-stack-index-buffer.patch` já está aplicado. Validar em gameplay real no RP5 e POCO X6 Pro garantindo que não regride nem causa a #15. | Validação real |
| **#5** | CLOSED (auditar) | `829278` | Uso de CPU alto comparado ao Burst Limit | `rb2_yield_backoff_us` e `rb2_renut_skip_vsync_timer` já existem, mas falta portar **`X360-0475`** (`sa2_renut_vblank_pacing = false`, unpin big.LITTLE, handshake 2ms) e **`X360-0472`/`X360-0473`** (triple buffering, Vulkan DepthHandOver, FP16, LOAD_OP_CLEAR) para reduzir ainda mais CPU/GPU/temperatura. | **Genérica** (Fase 5) |

---

## 4. Auditoria de Drivers Customizados (`Drivers.kt`, `LaunchConfig.java`, `custom_driver.cpp`, `GameLib.kt`)

Bugs concretos encontrados no disco:
1. **`custom_driver.cpp:253`:** passa `tmpLibDir = nullptr` em `adrenotools_open_libvulkan(...)` → falha em Android 14/15/16 com W^X; precisa de `tmpLibDir` gravável em `codeCacheDir`!
2. **`custom_driver.cpp:140`:** `Verify()` exige `vertexPipelineStoresAndAtomics`, bloqueando PanVK em Mali (`panvk_faux123_v1.1.9.adpkg.zip` e `FristOneRR`). Deve verificar apenas as features realmente obrigatórias para o renderizador ativo (e logar `VkPhysicalDeviceDriverProperties` — `driverID`, `driverName`, `driverInfo`).
3. **`Drivers.kt` e `LaunchConfig.java`:** drivers customizados usam `SharedPreferences("options")` e `files/drivers/custom` **compartilhados** entre RB1 e RB2 (alterar/falhar o driver no RB1 afeta o RB2!). Precisa isolamento por jogo (`options_rb1` / `options`, `drivers/custom_rb1` / `drivers/custom`, `.failed_*`, `last_driver_rb1.txt` / `last_driver.txt`) e `MESA_SHADER_CACHE_DIR` isolado por `driver + jogo`.
4. **W^X Android 14/15/16 (`0444`):** `GameLib.kt` e `Drivers.kt`/`GameActivity.java` não aplicam `setReadOnly()` (`0444`) nos `.so` extraídos (`libgame*.so` e `.so` de drivers customizados), violando DCL W^X em Android 14+.

---

## 5. Cruzamento com `Xbox360-Patches` (X360-0467 a X360-0475)

| Patch | Descrição | Estado no DragonBlast | Ação Planejada |
|---|---|---|---|
| **X360-0467** | POSIX `ListFiles` `DT_UNKNOWN` (saves em Android FUSE) | **Ausente** (`filesystem_posix.cpp:305`) | Portar (Fase 2/4) |
| **X360-0468** | Isolamento `REXGLUE_OUTPUT_DIR` ARMv8.2/v8.0 | Coberto por `REXGLUE_OUT_SUFFIX` (`0045`) | Auditar binários `_v80` sem LSE |
| **X360-0469** | 4 descriptor sets Mali (`maxBoundDescriptorSets < 5`) | **Aplicado** (`0217`) | Manter + validar |
| **X360-0470** | Escala 900p no Renut | Ausente | Avaliar (requer rebuild de shader cache se alterar tabela) |
| **X360-0471** | ZeroFG v1.3.0 + `turnipA8xxPreemptGuard` + Mali `sync_fd == -1` | **Aplicado** (`0222`) | Validar 60/120 Hz no POCO + RP5 |
| **X360-0472** | Triple buffering (`kFramesInFlight=3`), Vulkan `DepthHandOver` D24S8, dead resolve elision, shadow scaling | **Ausente** | Portar na Fase 5 (validando água/subaquático RB2 e menu RB1) |
| **X360-0473** | FP16 (`swordman_renut_ps_fp16`), `LOAD_OP_CLEAR` fullscreen discard, low-res trilinear/aniso | **Ausente** | Portar na Fase 5 |
| **X360-0474** | W^X `0444` (`GameLib.kt`), detecção fallback silencioso Turnip, tabela bindless `1024..8192`, `D24S8` fallback | **Ausente** | Portar na Fase 4 |
| **X360-0475** | Remover duplo pacing VBlank (`sa2_renut_vblank_pacing=false`), unpin big.LITTLE, KGSL turbo Turnip, `GpuQuirk` Mali legada | **Ausente** | Portar na Fase 5 |
