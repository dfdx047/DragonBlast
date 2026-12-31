// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

/**
 * @file        graphics/frame_pacing.h
 * @brief       Guest frame pacing controls for games (e.g. a frame rate option).
 *
 * @license     BSD 3-Clause License
 *              See LICENSE file in the project root for full license text.
 */
#pragma once

namespace rex::graphics {

// Rate of the guest's vertical blank interrupts in Hz, for games that pace
// their frames by it: 0 = as configured (the video mode's refresh with vsync
// on, 1000 with it off). Thread-safe, applies live.
void SetGuestVblankRate(double hz);
double GetGuestVblankRate();

}  // namespace rex::graphics
