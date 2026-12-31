// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

#pragma once

#include <filesystem>

namespace rex {
class Runtime;
}

namespace dragonblast::mods {

// Installs the offline mod VFS overlay over \Device\Harddisk0\Partition1 when
// --db_mods_enabled=true and --db_mods_manifest points to a non-empty manifest
// (one enabled mod folder path per line). Extracted disc files are never touched.
// Returns true if an overlay was installed (or false when no active overrides).
bool InstallOverlay(rex::Runtime& runtime, const std::filesystem::path& game_root);

}  // namespace dragonblast::mods
