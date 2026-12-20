# Dragon Blast v1.0.0 — Relatório Final de Engenharia (RB1 + RB2 Android ARM64)

- **Projeto:** Dragon Blast (Port nativo Android ARM64 de *Dragon Ball: Raging Blast* + *Dragon Ball: Raging Blast 2*)
- **Branch local:** `dragonblast` (base `v0.3.2` / `0176b6f`, commits locais apenas — sem `git push`)
- **Versão final:** `versionCode=6`, `versionName=1.0.0`
- **APK Final Assinado (Universal Armv8.2 + Armv8.0, RB1 + RB2):**
  - Caminho: [`APK/versao-jogavel/DragonBlast-v1.0.0-RB1-RB2.apk`](../APK/versao-jogavel/DragonBlast-v1.0.0-RB1-RB2.apk)
  - Tamanho: `208.521.010` bytes (`199 MB`)
  - SHA-256: `da04700c32eed8f326ba1ecc571374137672587c8ad028df67009fb41538b75a`
- **Verificação de Limpeza (`tools/check_clean.py`):**
  - **RB2 (`libgame.so` + `default.xex`):** **`CLEAN`** (0/509 arquivos no APK, 0/533 no repo, 0/852 blobs no histórico)
  - **RB1 (`libgame_rb1.so` + `default.xex`):** **`CLEAN`** (0/509 arquivos no APK, 0/533 no repo, 0/852 blobs no histórico)

---

## 1. Resumo das Entregas por Fase

| Fase | Commit local | Escopo Entregue |
| --- | --- | --- |
| **Fase 0 & 1** | `616b7bb` | Auditoria dos repositórios/issues GitHub, validação das ISOs USA RB1 (`4E4D0803`) e RB2 (`4E4D0826`), baselines nos 3 dispositivos alvo (`reports/01-auditoria-e-issues.md`). |
| **Fase 2** | `a14c1d0` | Launcher unificado RB1 + RB2 com seletor de jogos, temas distintos (RB1 Solar Cobalt / RB2 Ember), isolamento total de saves/settings/controls/mods por título, verificador de ISO não-bloqueante (*"Continuar mesmo assim"*), 100% paridade PT-BR/EN/ES (551 strings). |
| **Fase 3** | `a135961` | Correção da água invisível no Renut (Issue #3), correções de estabilidade Mali 4 descriptor sets / pipelines seriais / point-sprite GS (Issues #13 e #10), correção de travamento de download (Issue #10), overlay VFS offline de mods (`mod_overlay.{h,cpp}`). |
| **Fase 4** | `e87c25a` | Port completo nativo ARM64 de **Dragon Ball: Raging Blast 1 (USA, `4E4D0803`)**: recompilação PPC->ARM64 (`config/rb1_manifest.toml` com 190 vtables/thunks), **33/33** hooks D3D9 no Renut (`0221-rb1-layout-and-hooks.patch`), **318 shaders SPIR-V** (178 VS + 140 PS de 758 containers AFS), descoberta automática de microSD secundário (`getExternalFilesDirs`). |
| **Fase 5** | `4a452e8` | Integração **ZeroFG v1.3.0** (`third_party/zerofg/` + `0222-zerofg-v130-and-turnip-a8xx-guard.patch`: modos `off`/`reallyzero`/`zero` com HUD S.H.I.E.L.D. / Motion R.A.N.G.E. / Clean S.C.O.U.T. + `turnip_a8xx_preempt_guard` + negociação Vulkan 1.3), **Multiplayer Local Independente P1 vs P2** (`local_mp_input.{h,cpp}`, modos `off`/`two_pads`/`pad_touch` + swap P2), hot-reload ao vivo no `GameMenu` e troca automática de 120 Hz no `GameActivity`. |
| **Fase 6** | *(commit final)* | Bump `v1.0.0`, build release universal assinado em `APK/versao-jogavel/`, `tools/check_clean.py` duplo (`CLEAN`), testes de upgrade preservando saves + capturas de screenshots e vídeos reais nos 3 dispositivos e relatório final. |

---

## 2. Comparativo de Desempenho — Baseline vs Final (Nativo vs ZeroFG v1.3.0)

> Todos os testes foram realizados exclusivamente nos 3 dispositivos alvo via ADB Wi-Fi, sem regressão de FPS e mantendo os perfis originais de hardware (sem alteração de `fan_mode` no Odin 3).

| Dispositivo | GPU / Driver / Arquitetura | Jogo | Baseline (v0.3.2) | Final v1.0.0 Nativo (60 Hz) | Final v1.0.0 ZeroFG v1.3.0 | Observações |
| --- | --- | --- | --- | --- | --- | --- |
| **AYN Odin 3** (`1920x1080`, 120 Hz) | Adreno 830 — Stock Vulkan 1.4 (Armv8.2) | **RB2** | `60.00 fps` (GPU `0.80–0.83 ms`, RT `0.31 ms`) | `60.00 fps` (GPU `0.45 ms`, RT `0.18 ms`) | **`120.00 fps`** (`reallyzero` & `zero`: `60.00` jogo / `120.00` exibidos, 1% low `120`, GPU `26–31%` / `35–36°C`, `3.68 ms`) | ZeroFG `reallyzero` e `zero` hot-reload ao vivo sem crash; água de Namek corrigida. |
| **AYN Odin 3** (`1920x1080`, 120 Hz) | Adreno 830 — Stock Vulkan 1.4 & **Mesa Turnip 27.0.0-devel** (Armv8.2) | **RB1** | *(novo port)* | `60.00–60.03 fps` (GPU `1.22 ms`) | **`120.00 fps`** (`reallyzero` Stock: `120.00 fps`, 260k draws/10s, GPU `2.84–3.24 ms`; **Turnip Gen8**: `119.56 fps`, **`turnip_a8xx_preempt_guard active`**, 0 hangs) | 33/33 guards D3D9; `VK_EXT_pipeline_robustness` off-mode desativado no Turnip A8xx. |
| **Anbernic RG Cube** (`720x720`, 60 Hz) | Mali-G57 — Vulkan 1.3 (Armv8.2, Renut 540p) | **RB2** | `58.31–59.19 fps` em batalha 3D Namek (GPU `12.6–14.7 ms`) | **`59.60–60.00 fps`** (batalha Namek com água corrigida: **`59.60 fps`**; menus/seleção **`60.00 fps`**, GPU `2.4–3.9 ms`) | `Backend::kCompat` (subgroup 16) validado sem crash/flicker (`284/569` frames gerados com `force=true`); `off` com 0% overhead | Patch #3 melhorou FPS vs baseline; Mali serial pipelines + point GS disabled ativos. |
| **Anbernic RG Cube** (`720x720`, 60 Hz) | Mali-G57 — Vulkan 1.3 (Armv8.2, Renut 540p, disco em **microSD**) | **RB1** | *(novo port)* | **`59.64–60.00 fps`** (GPU `1.96–3.53 ms`, RT `5.31–5.55 ms`) | Compatível com `Backend::kCompat` | Auto-detecção de `files/game_rb1/` no microSD `/storage/6A55-7C3B/` preservando 3,9 GB livres internos. |
| **Xiaomi Mi A3** (`720x1560`, 60 Hz) | Adreno 610 — **PurpleVK T30** Vulkan 1.3 (**Armv8.0**, Renut 360p) | **RB2** | `59.74–60.00 fps` (GPU `7.08–7.50 ms`) | **`59.90 fps`** (GPU `7.32 ms`, RT `1.35 ms`) | N/A (painel 60 Hz) | Fallback automático para Xenia verificado no driver stock Vulkan 1.1; Renut 60 fps com PurpleVK T30. |
| **Xiaomi Mi A3** (`720x1560`, 60 Hz) | Adreno 610 — **PurpleVK T30** Vulkan 1.3 (**Armv8.0**, Renut 360p) | **RB1** | *(novo port)* | **`60.00 fps` travados** (GPU `9.78 ms`, RT `10.73 ms`, 0 frames atrasados) | N/A (painel 60 Hz) | Binário `libgame_rb1_v80.zdat` (Armv8.0 sem LSE/FP16) rodando a 60.00 fps constantes. |

---

## 3. Issues do GitHub e Correções Validadas

1. **Issue #3 — Água invisível no Renut (Planeta Namek / Ilhas / Lagos):**
   - **Causa raiz:** O jogo constrói um `D3DIndexBuffer` temporário na stack da thread guest durante `D3DDevice_DrawIndexedVertices` para desenhar a malha de água; quando a thread assíncrona de renderização do Renut lia o cabeçalho/índices mais tarde, a stack já havia sido sobrescrita.
   - **Solução:** [`patches/renut/0220-rb2-water-stack-index-buffer.patch`](../patches/renut/0220-rb2-water-stack-index-buffer.patch) captura o cabeçalho e os índices de forma síncrona no hook.
   - **Comprovação visual:** [`dumps/imagens/phase3_rgcube_namek_water_battle.png`](../dumps/imagens/phase3_rgcube_namek_water_battle.png) e [`dumps/imagens/phase3_rgcube_namek_water_fixed.png`](../dumps/imagens/phase3_rgcube_namek_water_fixed.png) no RG Cube a **59.60 fps** (acima do baseline de 58.31–59.19 fps).
2. **Issue #13 — GPUs Mali limitadas a 4 descriptor sets e crashes em `libGLES_mali.so`:**
   - **Soluções:** [`patches/renut/0217-mali-four-descriptor-sets.patch`](../patches/renut/0217-mali-four-descriptor-sets.patch), [`patches/renut/0218-mali-serial-pipelines-auto.patch`](../patches/renut/0218-mali-serial-pipelines-auto.patch), [`patches/renut/0219-mali-no-point-sprite-gs.patch`](../patches/renut/0219-mali-no-point-sprite-gs.patch) e desativação de `VK_EXT_pipeline_robustness` off-mode em Mali (`0x13B5`) e Adreno 8xx Turnip no patch [`0222`](../patches/renut/0222-zerofg-v130-and-turnip-a8xx-guard.patch).
   - **Comprovação em logcat (RG Cube Mali-G57):** `Mali: point_sprite_gs disabled`, `swordman_renut_serial_pipelines = auto: um pipeline de cada vez (Mali)`, `banjo_gpu_robustness_off: as the device has it`.
3. **Issue #10 — Travamento da UI ao baixar drivers (ex.: Redmi 13 / Mali-G52):**
   - **Solução:** Blindagem `catch (Throwable)` + `finally { busy = null }` em `LauncherViewModel.kt` e `try/finally { c.disconnect() }` em `Drivers.kt`.
4. **Issues #9 / #11 — Rumble / Háptica em controles e celular:**
   - **Solução:** Opções dedicadas de vibração no launcher (`DragonBlastHaptics.java`, `ControlsScreen.kt`) mantendo isolamento por jogador no `InputSystem::SetState()`.

---

## 4. Arquitetura Técnica dos Novos Subsistemas

### 4.1 Port Nativo de Dragon Ball: Raging Blast 1 (USA, `4E4D0803`)
- **Recompilação:** [`config/rb1_manifest.toml`](../config/rb1_manifest.toml) + [`tools/android/codegen_rb1.sh`](../tools/android/codegen_rb1.sh) cobrindo `70.712` funções/tabelas, incluindo `167` entradas de vtables em `.rdata` e `23` thunks MSVC (`vcall`/this-adjustor/getters) em `.text`.
- **Hooks de App & Sync:** [`src/rb1_app.h`](../src/rb1_app.h), [`src/rb1_hooks.h`](../src/rb1_hooks.h) (`Rb1GuestPollPause` em `0x8250F640`, pause SyncPI/bg em `sub_825144C8`, backoff `NtYieldExecution` em `sub_82446630`).
- **Renderer Renut Vulkan RB1:** [`patches/renut/0221-rb1-layout-and-hooks.patch`](../patches/renut/0221-rb1-layout-and-hooks.patch) (`33/33` guards D3D9 verificados em runtime para XDK ~9328) + [`tools/renut/shaders_rb1.sh`](../tools/renut/shaders_rb1.sh) extraindo **758 containers -> 318 shaders SPIR-V únicos (178 VS + 140 PS)** de `st_pack_game_pt_x360.afs`.
- **Armazenamento Externo (microSD):** Descoberta automática em `getExternalFilesDirs(null)` implementada em `GameFiles.kt` e `LaunchConfig.java`.

### 4.2 ZeroFG v1.3.0 + `turnip_a8xx_preempt_guard`
- **Engine:** [`third_party/zerofg/`](../third_party/zerofg/) (Apache-2.0, v1.3.0 com 65 shaders SPIR-V pré-compilados em `shaders/prebuilt/rc3/`, incluindo HUD S.H.I.E.L.D., Motion R.A.N.G.E., Clean S.C.O.U.T. e fix Mali `sync_fd == -1`).
- **Integração Renut:** [`patches/renut/0222-zerofg-v130-and-turnip-a8xx-guard.patch`](../patches/renut/0222-zerofg-v130-and-turnip-a8xx-guard.patch) com negociação Vulkan 1.3 (`synchronization2`, `maintenance4`, subgroups, fallback limpo para 1.2), seleção de `Backend::kCompat` em Mali/Qualcomm proprietário e `Backend::kAuto` em Turnip/PurpleVK, 0% overhead quando `swordman_zerofg_mode=off`, e hot-reload em tempo real no `GameMenu.kt` + troca automática para 120 Hz no `GameActivity.java`.
- **Proteção Adreno 8xx Turnip:** `turnip_a8xx_preempt_guard` detecta `vendorID == 0x5143 && (deviceID & 0xFF000000) == 0x44000000 && driverID == VK_DRIVER_ID_MESA_TURNIP`, mantendo prioridade padrão de fila/KGSL (validado em hardware real com Mesa `27.0.0-devel` no Odin 3 a `119.56 fps` sem hangs).

### 4.3 Multiplayer Local Independente (Offline P1 vs P2)
- **Implementação:** [`android/native/src/local_mp_input.h`](../android/native/src/local_mp_input.h) e [`android/native/src/local_mp_input.cpp`](../android/native/src/local_mp_input.cpp), instalado em `OnPostSetup()` de RB1 e RB2.
- **Modos hot-reloadable:**
  - `off`: single-player padrão (todos os controles + touch convergem para P1/porta 0).
  - `two_pads`: Controle físico 1 -> P1 (porta 0), Controle físico 2 -> P2 (porta 1), isolamento estrito sem vazamento cruzado (*zero cross-bleed*).
  - `pad_touch`: Touch virtual <-> P1/P2 e Controle físico <-> P2/P1 (invertível ao vivo com `--db_local_mp_touch_p2`), com `TouchOverlay.kt` mantido visível mesmo quando há controle físico conectado.
- **Zero recursos online:** Nenhum matchmaking, rede ou telemetria externa.

### 4.4 Overlay VFS Offline de Mods e Verificador de ISO Não-Bloqueante
- **Mods offline:** [`android/native/src/mod_overlay.cpp`](../android/native/src/mod_overlay.cpp) aplica overrides de arquivos soltos por título (`files/mods_rb1/` e `files/mods_rb2/`) sem jamais modificar os discos em `files/game/` ou `files/game_rb1/` (validado no RG Cube).
- **Verificador de ISO não-bloqueante:** Implementado em `GameFiles.kt` e `LauncherApp.kt` com diálogo de aviso e botão **"Continuar mesmo assim"** / **"Continue anyway"** / **"Continuar de todos modos"** para backups/ISOs alternativos ou modificados.

---

## 5. Validação de Upgrade, Troca de Jogo e Inventário de Mídia (`dumps/`)

- **Upgrade (`adb install -r`):** Validado nos 3 dispositivos (Odin 3, RG Cube, Mi A3) sobrescrevendo a versão anterior para `versionCode=6 / versionName=1.0.0` preservando 100% dos saves isolados (`files/saves/B13EBABEBABEBABE` e `files/saves_rb1/B13EBABEBABEBABE`), configurações e discos extraídos.
- **Troca de Jogo (RB1 <-> RB2):** Validado no Odin 3 e RG Cube alternando entre RB1 e RB2 via launcher sem crashes e sem cruzamento de saves/cache/logs.

### Capturas de Tela (`dumps/imagens/` — 27 imagens)
- **Finais v1.0.0:**
  - [`final_odin3_rb1_battle.png`](../dumps/imagens/final_odin3_rb1_battle.png) — Odin 3 RB1 3D Dragon Battle Collection (Saiyan Saga) a **120 FPS** (`8.3 ms`, 1% low `120`, ZeroFG `reallyzero`).
  - [`final_odin3_rb2_namek_zerofg.png`](../dumps/imagens/final_odin3_rb2_namek_zerofg.png) — Odin 3 RB2 a **120 FPS** (`8.3 ms`, 1% low `120`, ZeroFG `zero`).
  - [`final_rgcube_rb2_namek.png`](../dumps/imagens/final_rgcube_rb2_namek.png) — RG Cube Mali-G57 RB2 a **60 fps**.
  - [`final_rgcube_rb1_battle.png`](../dumps/imagens/final_rgcube_rb1_battle.png) — RG Cube Mali-G57 RB1 rodando do microSD a **60 fps**.
  - [`final_mia3_rb1.png`](../dumps/imagens/final_mia3_rb1.png) e [`final_mia3_rb2.png`](../dumps/imagens/final_mia3_rb2.png) — Mi A3 Armv8.0 + PurpleVK T30 (RB1 `60.00 fps`, RB2 `59.90 fps`).
- **Comprovações de Fases Anteriores:**
  - Água de Namek corrigida no Mali-G57: [`phase3_rgcube_namek_water_battle.png`](../dumps/imagens/phase3_rgcube_namek_water_battle.png), [`phase3_rgcube_namek_water_fixed.png`](../dumps/imagens/phase3_rgcube_namek_water_fixed.png).
  - RB1 3D Menu Shenron / Seleção de Personagens / Arena 3D: [`phase4_odin3_rb1_menu.png`](../dumps/imagens/phase4_odin3_rb1_menu.png), [`phase4_odin3_rb1_battle.png`](../dumps/imagens/phase4_odin3_rb1_battle.png), [`phase4_odin3_rb1_real_battle.png`](../dumps/imagens/phase4_odin3_rb1_real_battle.png).
  - ZeroFG `zero` em cena 3D e Turnip A8xx `turnip_a8xx_preempt_guard`: [`phase5_odin3_rb2_zerofg_zero.png`](../dumps/imagens/phase5_odin3_rb2_zerofg_zero.png), [`phase5_odin3_rb1_turnip_zerofg.png`](../dumps/imagens/phase5_odin3_rb1_turnip_zerofg.png).
  - Seletor unificado e temas distintos RB1/RB2: [`phase2_selector_rgcube.png`](../dumps/imagens/phase2_selector_rgcube.png), [`phase2_menu_rb1_rgcube.png`](../dumps/imagens/phase2_menu_rb1_rgcube.png), [`phase2_menu_rb2_rgcube.png`](../dumps/imagens/phase2_menu_rb2_rgcube.png).

### Vídeos de Gameplay (`dumps/videos/` — 4 vídeos, 29 MB)
- [`final_odin3_rb1_battle.mp4`](../dumps/videos/final_odin3_rb1_battle.mp4) (`6.1 MB` — Odin 3 RB1 120 FPS ZeroFG)
- [`final_odin3_rb2_zerofg.mp4`](../dumps/videos/final_odin3_rb2_zerofg.mp4) (`5.3 MB` — Odin 3 RB2 120 FPS ZeroFG `zero`)
- [`final_rgcube_rb2_namek.mp4`](../dumps/videos/final_rgcube_rb2_namek.mp4) (`9.4 MB` — RG Cube Mali-G57 RB2 60 FPS)
- [`final_rgcube_rb1_battle.mp4`](../dumps/videos/final_rgcube_rb1_battle.mp4) (`8.3 MB` — RG Cube Mali-G57 RB1 microSD 60 FPS)

---

## 6. Atualização v1.0.1 — Cutscene Inicial do RB1 + Controles Dedicados RB1 + BT3 (Físico e Touch)

- **APK Final Atualizado (`versionCode=7`, `versionName=1.0.1`):**
  - Caminho: [`APK/versao-jogavel/DragonBlast-v1.0.1-RB1-RB2.apk`](../APK/versao-jogavel/DragonBlast-v1.0.1-RB1-RB2.apk) (`208 MB`, universal Armv8.2 + Armv8.0, RB1 + RB2)
  - SHA-256: `3214e59c6c757d5217fd729d3c392cac399fd0a140a0b85b3015dd5275b637d2`
  - `tools/check_clean.py`: **`CLEAN`** para RB2 e **`CLEAN`** para RB1.
- **Correção da Cutscene Inicial do RB1 (`op.wmv` e demais `.wmv`):**
  - **Causa raiz:** As flags `skip_msr`, `ctr_as_local`, `xer_as_local`, `cr_as_local`, `non_argument_as_local` e `non_volatile_as_local` em `config/rb1_manifest.toml` faziam `__savegprlr_*`/`__restgprlr_*` e o decodificador WMV3/DXVA operarem em variáveis locais zeradas (gerando macroblocos verdes/magenta tanto no Renut quanto no Xenia).
  - **Correção:** Removidas as 6 flags (alinhado ao padrão limpo do RB2) e recompilado para Armv8.2 e Armv8.0.
  - **Comprovação visual nos 3 dispositivos:** [`final_odin3_rb1_cutscene_fixed.png`](../dumps/imagens/final_odin3_rb1_cutscene_fixed.png) (Odin 3, 60 FPS cristalino), [`final_rgcube_rb1_cutscene_fixed.png`](../dumps/imagens/final_rgcube_rb1_cutscene_fixed.png) (RG Cube Mali-G57), [`final_mia3_rb1_cutscene_fixed.png`](../dumps/imagens/final_mia3_rb1_cutscene_fixed.png) (Mi A3 Armv8.0 + PurpleVK T30).
- **Detecção de Estado de Luta no RB1 (`android/native/src/game_state_jni.cpp`):**
  - Mapeados os endereços estáticos verificados em 6 dumps reais de RAM do RB1 USA (`4E4D0803`): `0x826F559C` (`scene`: 2 menu / 3 luta), `0x826F56A8` (`fight_active`: 1 luta ativa / 0 menu, loading, pause), `0x826F56B0` (`running`: 1 rodando / 0 pausado).
  - Habilita automaticamente no RB1: troca automática de layout Menu <-> Luta no `TouchOverlay`, ativação/desativação automática do modo **Tenkaichi 3 (`bt3_controls.cpp`)** e do **remapeamento de controle físico (`pad_remap.cpp`)**.
- **Controles Nativos do RB1, Moderno e Port Completo do Budokai Tenkaichi 3 (Físico + Touch):**
  - Extraída diretamente do disco do RB1 (`entry 704`, Dojo & Skill List) toda a tabela oficial de comandos e diferenças em relação ao RB2 (sem Raging Soul; com High-Tension, Wall Crash `RB+B`, Ground Throw `LS ↓ + RB + B`, Super Attack Deflect `RB + LS ←/→`, Cancel com `B`, Super Dash `A, A`, Quick Ascend/Descend `LB/LT + A`, e toque rápido em `RT` para desfazer transformação).
  - **`bt3_controls.cpp` (Físico + Touch):** Portado para RB1 e RB2 com `L1 (LB)` mapeado para **Agarrão / Wall Crash (`RB+B`)** (e `LS ↓ + L1` = Ground Throw no RB1), `○ + LS ←/→` = Super Attack Deflect, `R3/L3` segurado = diamante de transformação / toque rápido = desfazer transformação no RB1, e `L2 + △` segurado para carregar Super Attacks.
  - **Touch, Guia, Editor, Remap e Menu In-Game:** `ControlModel.kt` (toque rápido `↩` em `swipeTransform`/`bt3SwipeTransform` no RB1, botão dedicado `RB+B` no Moderno do RB1, direção `→ L1` no swipe de defesa BT3 e helper `bt3_throw`), `PadRemap.kt` / `PadRemapActivity.kt` (perfis específicos RB1/RB2), `ControlsGuideActivity.kt` (guia completo específico do RB1 com tema Solar Cobalt — [`final_odin3_rb1_controls_guide.png`](../dumps/imagens/final_odin3_rb1_controls_guide.png)), `GameMenu.kt` (`"Raging Blast 1"` dinâmico) e 100% de paridade PT-BR/EN/ES (+25 strings).

