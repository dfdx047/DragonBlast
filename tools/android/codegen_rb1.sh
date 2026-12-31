#!/usr/bin/env bash
# SPDX-License-Identifier: BSD-3-Clause
# Copyright (c) 2026 DFD (dfdx047)

# Generate Raging Blast 1 (USA, Title ID 4E4D0803) C++ for Android from YOUR default.xex.
#
#   tools/android/codegen_rb1.sh <dir containing RB1 default.xex> [SDK_DIR]
#
# Output (git-ignored, never commit): android/codegen/generated-android-rb1/default
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO="$(cd "$HERE/../.." && pwd)"
GAME_ROOT="$(cd "${1:?usage: codegen_rb1.sh <dir containing RB1 default.xex> [SDK_DIR]}" && pwd)"
SDK="${2:-$REPO/build/rexglue-sdk-android}"
CLI="$SDK/out/linux-amd64/Release/rexglue"
OUT="$REPO/android/codegen"

[ -f "$GAME_ROOT/default.xex" ] || { echo "no default.xex in $GAME_ROOT"; exit 1; }
[ -x "$CLI" ] || { echo "build the Android-tree CLI first (tools/android/build_host_cli.sh)"; exit 1; }

mkdir -p "$OUT"
MANIFEST="$OUT/rb1_manifest.local.toml"
sed -e "s#REPLACE_ME#$GAME_ROOT#g" \
    -e 's#^out_directory_path = ".*"#out_directory_path = "generated-android-rb1/default"#' \
    "$REPO/config/rb1_manifest.toml" > "$MANIFEST"

cd "$OUT"
LD_LIBRARY_PATH="$SDK/out/linux-amd64/Release/lib:${LD_LIBRARY_PATH:-}" "$CLI" codegen rb1_manifest.local.toml
echo "generated: $(ls generated-android-rb1/default/*.cpp | wc -l) .cpp files in $OUT/generated-android-rb1/default"
