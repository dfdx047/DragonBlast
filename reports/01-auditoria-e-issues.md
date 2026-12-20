# Relatório de Auditoria — Fase 1 (DragonBlast RB1 + RB2)

Data: 2026-12-20  
Branch de trabalho: `dragonblast` (base `v0.3.2`, commit `0176b6f`)

---

## 1. Bancada Wi-Fi ADB (Fase 0)

| Aparelho-alvo | SoC / GPU | Wi-Fi ADB | `persist.adb.tcp.port` | Status |
| :--- | :--- | :--- | :---: | :--- |
| **Anbernic RG Cube** | Unisoc T820 / Mali-G57 MC4 (Vulkan 1.3) | `192.168.1.184:5555` | `5555` | Conectado, carregando (AC) |
| **AYN Odin 3** | Snapdragon 8 Elite / Adreno 830 (Vulkan 1.4) | `192.168.1.247:5555` | `5555` | Conectado, carregando (AC; aguardando desbloqueio de tela) |
| **Xiaomi Mi A3** | Snapdragon 665 (Armv8.0) / Adreno 610 | `192.168.1.136:5555` | `5555` | Conectado, carregando (AC) |

---

## 2. Auditoria de Issues do GitHub (`dfdx047/DragonBlast`)

| Issue | Estado | Título | Causa Raiz Identificada | Ação Planejada |
| :---: | :---: | :--- | :--- | :--- |
| **#3** | CLOSED (pendente de fix real) | Água não renderiza | Isolado 100% no **Renut** (Xenia renderiza normalmente). Varredura completa de todos os `.afs` do disco RB2 confirmou **538/538 shaders** presentes (0 shaders faltando); `swordman_renut_finite_constants` (`0216`) não resolveu. Causa ligada a estado de renderização / depth-resolve / alpha-blend / profundidade do shader de água no Renut (confirmado em captura real em Namek no RG Cube). | Capturar `frame_dump` em Namek (Renut vs Xenia), corrigir no Renut (`patches/renut/`) e validar visualmente nos 3 aparelhos (Fase 3). |
| **#9 / #11** | OPEN | Vibration (opção para desativar vibração in-game) | `DragonBlastHaptics.java` redireciona o rumble XInput do jogo para o motor de vibração do aparelho sem verificar nenhuma preferência (`haptics` controla apenas o toque dos botões na tela). | Adicionar opção `game_rumble` (Vibração do jogo) na launcher e no menu in-game, desligando o rumble ao vivo em `DragonBlastHaptics.java` (Fase 2/3). |
| **#10** | OPEN | Redmi 13 4G (Mali-G52) preso em "Downloading" | Na tela inicial / drivers ou inicialização com rede instável / driver Mali-G52, ausência de timeout/cancelamento claro ou stall de download/carregamento. | Adicionar timeouts/cancelamento robusto nos downloads da launcher e checar caminho Mali-G52 (`maxBoundDescriptorSets` / fallback seguro) (Fase 2/3). |
| **#13** | OPEN | Tecno Spark 40 Pro+ (Mali-G57 MC2, `maxBoundDescriptorSets = 4`) cai para Xenia a 5 FPS | Duas travas artificiais: (1) `renut_glue.cpp:399` exige `maxBoundDescriptorSets >= 5` para qualquer GPU não-Qualcomm; (2) `patches/renut/0109-qualcomm-driver-four-descriptor-sets.patch` ativa `DrawSetsMerged` (4 sets) apenas quando `qualcomm_driver == true`. | Generalizar `DrawSetsMerged` para qualquer driver Vulkan (exceto Turnip) com `maxBoundDescriptorSets < 5` e baixar o requisito em `renut_glue.cpp` para `>= 4` (Fase 3). |
| **#12** | OPEN | `ceruty` | Issue sem conteúdo técnico (spam). | Ignorar. |
| **#1, #2, #4** | CLOSED | Crash Adreno 640/650 stock + drivers/Xenia quebrados | Já corrigidos na v0.3.1 (`5daaa9b`). | Manter sem regressão. |
| **#5** | CLOSED | Uso alto de CPU vs Burst Limit | Já corrigido na v0.3.2 (`0176b6f`). | Manter sem regressão. |
| **#6** | CLOSED | Feedback gráfico S20 FE Turnip | Logs arquivados; corrigir artefatos residuais junto com Issue #3. | Validar nos 3 aparelhos. |
| **#7, #8** | CLOSED | D-Pad no editor e idioma do jogo Xbox 360 | Já implementados na v0.3.2. | Estender para RB1 também. |

---

## 3. Baseline de Desempenho (RB2 v0.3.2 — Pré-alterações)

| Aparelho | GPU / Driver | Config Baseline | FPS Menus | FPS Luta 3D (Namek) | GPU ms/frame | Render Thread ms | Evidência |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Anbernic RG Cube** | Mali-G57 (Sistema Vulkan 1.3) | Renut, 360p (0.5x) / 540p (0.75x) | 60.00 fps | **58.31 – 59.19 fps** | 12.63 – 14.67 ms | 6.27 – 7.31 ms | `dumps/imagens/baseline_rgcube_rb2.png` |
| **AYN Odin 3** | Adreno 830 (Vulkan 1.4) | Renut, 720p | *Pendente (tela bloqueada por PIN)* | *Pendente* | *Pendente* | *Pendente* | — |
| **Xiaomi Mi A3** | Adreno 610 (Armv8.0 + Turnip T30) | Renut, 360p Leve (`640x360`, 0.5x) | **59.74 – 60.00 fps** | *Verificação 3D na Fase 3/6 (~55–59 fps frio ref.)* | 7.08 – 7.50 ms (menus) | 0.97 – 1.36 ms | `dumps/imagens/baseline_mia3_rb2.png` |

---

## 4. Auditoria de Patches Locais e Projetos de Referência (`/home/dfdx047/AndroidStudioProjects`)

### 4.1 `Xbox360-Patches`
Patches validados mais relevantes para RB1/RB2 Android:
- **Mali / PanVK:** `X360-0304` (BC decode + compact sets), `X360-0334` (BC1→ASTC), `X360-0335` (AFRC), `X360-0338` (Mali cutoff/scissor), `X360-0339` (serial pipelines auto), `X360-0340` (compact vertex outputs), `X360-0345` (no point sprite GS on Mali), `X360-0353` (Mali robustness + ZeroFG pacing).
- **Adreno / Turnip:** `X360-0025` (RB2 Turnip switches), `X360-0361` / `X360-0371` (4-set merged layout / compact sets), `X360-0336` (FSR RCAS FP16).
- **Áudio / Vibração:** `X360-0186` (rumble max hold / AAudio xruns).

### 4.2 Projetos Irmãos (Somente Leitura)
- **`Xenaissance` (Xenolith):**
  - Commit `beceeca6f`: **ZeroFG v1.3.0** (`1e4b887c` + `2d15f6e9` fix Mali `sync_fd == -1`) + **`turnip_a8xx_preempt_guard`** em `vulkan_device.cc` para evitar GPU hang / KGSL preemption no Adreno 830 (Odin 3) com Turnip.
  - Shaders pré-compilados SPIR-V e fontes `zerofg` (HUD S.H.I.E.L.D., Motion R.A.N.G.E., Clean S.C.O.U.T., `inline_pacer.h`).
- **`ProjectSwordMan` (Zandatsu):**
  - Integração validada do ZeroFG dentro do **Renut** (`patches/renut/0066-plume-vulkan13-sync2-for-zerofg.patch`, `0067-renut-zerofg-framegen.patch`, `0069-fix-mali-robustness-zerofg-cutscene-pacing.patch`) com `Backend::kCompat` na Mali (`0x13B5`), anel de histórico de 3 slots, limite de 720p de trabalho e alternância ao vivo (`off` / `reallyzero` / `zero`).

---

## 5. Mapeamento dos Repositórios PC (`external/refs/`, ignorado no `.gitignore`)

### 5.1 `Castlesea/rb2-pc-port` + `Castlesea/rb2-mod-manager`
- **O que é:** `rb2-pc-port` publica apenas releases binárias Windows (até `v1.0.17`); `rb2-mod-manager` contém o código-fonte C# (`RB2ModCore/`) com a especificação completa do formato `.rb2mod` e mods de substituição (`Modloader/Characters/`, `.zpak`/`.pak`).
- **Portar para Android (100% Offline):**
  - Sistema de **Mods** na launcher + camada nativa de redirecionamento de arquivos/substituição (suporte a pacotes `.rb2mod` abertos e pastas de substituição `.zpak`/`.pak` isoladas em `files/mods_rb2/` sem alterar os arquivos do disco).
  - Recursos de qualidade de vida offline do RB2: escolha de **Save Completo (Unlock All)** vs **Novo Jogo** (com backup automático do `DB_SAVE`), **Tag Team / batalha em equipe** e melhorias de menu/controles (ícones PlayStation/Xbox/Nintendo, estilo BT3, filtro de textura / bloom suave).
- **Descartar (Regra 1 e 2):**
  - Launcher `.exe` Windows, DirectX 12, instruções AVX2, Proton/RecompLauncher desktop updater, protocolo `rb2mm:`, qualquer código de rede/online.

### 5.2 `LBFury/dbz4` (`rb1-recomp/`)
- **O que é:** Recompilação estática completa de **Dragon Ball: Raging Blast 1** no **ReXGlue SDK 0.10.0** (mesma versão do SDK do `DragonBlast`), voltada para a versão Europeia (PAL).
- **Descoberta Crítica:** A inspeção direta dos bytes da imagem PE da nossa ISO **RB1 USA (`4E4D0803`)** provou que os endereços virtuais da versão USA diferem da versão EU do `dbz4`. Portanto, o port Android do RB1 na Fase 4 fará codegen nativo a partir do `default.xex` **USA**, aproveitando a arquitetura do `dbz4` (hooks CRT heap, `Rb1GuestPollPause` contra spin-wait `db16cyc`, camada `virtual_afs` para mods/substituições de arquivos e suporte a troca de ícones).
- **Portar para Android (100% Offline):**
  - Arquitetura do `Rb1App` (ReXGlue 0.10.0), mapeamento de heap `rexcrt`, mitigação de spin-wait `db16cyc` (`Rb1GuestPollPause` adaptada para ARM64), sistema `virtual_afs` / overrides de mods, entrada P1+P2 local e renderização Renut/Vulkan + Xenia fallback.
- **Descartar (Regra 1 e 2):**
  - Steamworks SDK 1.65, multiplayer online / convites Steam, `discord_presence.cpp`, `online_texts.cpp`, launcher/auto-updater desktop Windows/SteamOS, Direct3D 12.

---

## 6. Validação das ISOs USA (Xbox 360)

Localizadas e verificadas (`unzip -t` OK) em `/home/dfdx047/Downloads/Minerva_Myrient/Redump/Microsoft - Xbox 360/`:

| Título | Região / Rev | Title ID | Media ID | Tamanho `default.xex` | SHA-256 `default.xex` | SHA-256 Imagem PE | Arquivos / Tamanho |
| :--- | :--- | :---: | :---: | :---: | :--- | :--- | :---: |
| **Dragon Ball: Raging Blast 1** | USA | `4E4D0803` | `27BD6978` | `7.512.064` bytes | `b013ce4a2671ec0c852af93fa6c99888893bb1c009127b521aff122bb7c6e6a1` | `eefc0dbea8551cd47b06b910597fb30b99dccfdf0a497a71bb09b06fc7baa261` | 13 arquivos · 3,20 GiB |
| **Dragon Ball: Raging Blast 2** | USA Rev 1 (v1.1) | `4E4D0826` | `45ACA4A0` | `7.151.616` bytes | `d0291e647c33a5837a5d3521198ecb67a4e8d9bee80bbf691254a234e3ee989c` | `331bd29227a6e1cf0b158ffe5fc8c511fcb006ec0fa8810d26017fe280a95fa3` | 23 arquivos · 5,31 GiB |
| **Dragon Ball: Raging Blast 2** *(aviso)* | USA Rev 0 (v1.0) | `4E4D0826` | — | — | Prefixo `a7008a47c69d5620` | — | Detectada para aviso claro não bloqueante no verificador |
