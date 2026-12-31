#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Copyright (c) 2026 DFD (dfdx047)
# Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

# Extract and recompile Dragon Ball: Raging Blast 1 (USA) Xenos shaders into build/renut_rb1/out/shader_cache.cpp.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"
GAME="${RB1_GAME:-build/game_rb1_full}"
OUT="build/renut_rb1/out"
XR="build/mgr-nx-deko/app/thirdparty/reblue-XenosRecomp"
BIN="build/renut/host/build/xr/XenosRecomp"

[ -x "$BIN" ] || { echo "Run tools/renut/shaders.sh first to build XenosRecomp" >&2; exit 1; }
rm -rf "$OUT/containers"
mkdir -p "$OUT/containers"
python3 -I tools/renut/extract_rb2_shaders.py "$GAME" "$OUT/containers"
"$BIN" "$OUT/containers" "$OUT/shader_cache.cpp" "$XR/XenosRecomp/shader_common.h" \
  > "$OUT/xenosrecomp.log" 2>&1 || { tail -30 "$OUT/xenosrecomp.log"; exit 1; }
echo "RB1 shaders ready: $(ls -lh "$OUT/shader_cache.cpp")"
