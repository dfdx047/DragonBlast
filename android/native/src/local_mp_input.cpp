// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

#include "local_mp_input.h"

#include <memory>
#include <mutex>
#include <string>
#include <vector>

#include <rex/cvar.h>
#include <rex/input/device_assignment.h>
#include <rex/input/input_system.h>
#include <rex/logging.h>
#include <rex/runtime.h>

REXCVAR_DEFINE_STRING(db_local_mp_mode, "off", "DragonBlast",
                      "Offline Local Multiplayer (P1 vs P2): off, two_pads, or pad_touch")
    .allowed({"off", "two_pads", "pad_touch"})
    .lifecycle(rex::cvar::Lifecycle::kHotReload);

REXCVAR_DEFINE_BOOL(db_local_mp_touch_p2, false, "DragonBlast",
                    "In pad_touch mode: false = Touch is P1 & Pad is P2; true = Pad is P1 & Touch is P2")
    .lifecycle(rex::cvar::Lifecycle::kHotReload);

namespace dragonblast::input {
namespace {

class LocalMpDeviceAssignment final : public rex::input::DeviceAssignment {
 public:
  void OnDevicesChanged(const std::vector<rex::input::DeviceInfo>& devices) override {
    std::lock_guard<std::mutex> lock(mutex_);
    physical_.clear();
    synthetic_.clear();
    for (const auto& d : devices) {
      if (d.synthetic) {
        synthetic_.push_back(d.id);
      } else {
        physical_.push_back(d.id);
      }
    }
    const std::string mode = REXCVAR_GET(db_local_mp_mode);
    const bool touch_p2 = REXCVAR_GET(db_local_mp_touch_p2);
    REXLOG_INFO("local_mp: devices updated ({} physical, {} touch/synthetic), mode={}, touch_p2={}",
                physical_.size(), synthetic_.size(), mode, touch_p2);
  }

  void DevicesForUser(uint32_t user_index, std::vector<rex::input::DeviceId>& out) const override {
    out.clear();
    std::lock_guard<std::mutex> lock(mutex_);
    const std::string mode = REXCVAR_GET(db_local_mp_mode);

    if (mode == "pad_touch") {
      const bool touch_p2 = REXCVAR_GET(db_local_mp_touch_p2);
      const uint32_t touch_slot = touch_p2 ? 1u : 0u;
      const uint32_t pad_slot = touch_p2 ? 0u : 1u;
      if (user_index == touch_slot) {
        // Touch-only slot: strictly synthetic virtual pad, zero physical pad bleed.
        out.insert(out.end(), synthetic_.begin(), synthetic_.end());
      } else if (user_index == pad_slot) {
        // Physical pad slot: strictly physical controller #0, zero touch bleed.
        if (!physical_.empty()) {
          out.push_back(physical_[0]);
        }
      } else if (user_index >= 2 && (user_index - 1) < physical_.size()) {
        out.push_back(physical_[user_index - 1]);
      }
      return;
    }

    if (mode == "two_pads") {
      if (user_index == 0) {
        if (!physical_.empty()) {
          out.push_back(physical_[0]);
        } else {
          // Keep touch usable for menu navigation until a physical pad connects.
          out.insert(out.end(), synthetic_.begin(), synthetic_.end());
        }
      } else if (user_index < physical_.size()) {
        // Strictly independent physical pad N -> XInput port N (zero P1 bleed).
        out.push_back(physical_[user_index]);
      }
      return;
    }

    // Default single-player ("off"): all physical + touch devices drive Player 1 (port 0).
    if (user_index == 0) {
      out.insert(out.end(), physical_.begin(), physical_.end());
      out.insert(out.end(), synthetic_.begin(), synthetic_.end());
    }
  }

 private:
  mutable std::mutex mutex_;
  std::vector<rex::input::DeviceId> physical_;
  std::vector<rex::input::DeviceId> synthetic_;
};

}  // namespace

void InstallLocalMultiplayer(rex::Runtime& runtime) {
  auto* input = static_cast<rex::input::InputSystem*>(runtime.input_system());
  if (!input) return;
  input->SetDeviceAssignment(std::make_unique<LocalMpDeviceAssignment>());
  REXLOG_INFO("local_mp: DeviceAssignment active (mode={}, touch_p2={})",
              REXCVAR_GET(db_local_mp_mode), REXCVAR_GET(db_local_mp_touch_p2));
}

}  // namespace dragonblast::input
