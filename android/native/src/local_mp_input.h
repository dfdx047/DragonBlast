// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

#pragma once

namespace rex {
class Runtime;
}

namespace dragonblast::input {

// Installs the hot-reloadable Local Multiplayer (Offline P1 vs P2) DeviceAssignment
// on runtime.input_system(). Supports:
//   --db_local_mp_mode=off       (Single-player: all controllers merged on XInput port 0)
//   --db_local_mp_mode=two_pads  (Pad 1 -> P1/port 0, Pad 2 -> P2/port 1, zero cross-bleed)
//   --db_local_mp_mode=pad_touch (Touch <-> P1/P2 & Physical Pad <-> P2/P1, swappable via --db_local_mp_touch_p2)
void InstallLocalMultiplayer(rex::Runtime& runtime);

}  // namespace dragonblast::input
