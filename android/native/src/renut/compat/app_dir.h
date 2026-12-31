// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

// The app's files folder on Android (the fork's rex::GetAndroidAppDirectory()), for the Renut's diagnostics.
#pragma once
#include <filesystem>
namespace dragonblast {
inline std::filesystem::path AppDirectory() {
  return std::filesystem::path("/sdcard/Android/data/com.dfdx047.dragonblast/files");
}
}  // namespace dragonblast
