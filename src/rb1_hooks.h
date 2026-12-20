// Dragon Ball: Raging Blast 1 (USA, Title ID 4E4D0803) game hooks — 100% offline Android build.
// No Steamworks, no Discord, no online matchmaking.
#pragma once

#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstdint>
#include <thread>

#include <rex/cvar.h>
#include <rex/hook.h>
#include <rex/logging.h>

// Keep the same cvar names as RB2 so LaunchConfig.java, live_settings.cpp and rb2_renut_app.h
// work identically for both RB1 and RB2 without unknown-cvar warnings.
REXCVAR_DEFINE_BOOL(rb2_vsync_timer, true, "RB1",
                    "Pace D3DDevice_SynchronizeToPresentationInterval on Xenia fallback");
REXCVAR_DEFINE_UINT32(rb2_vsync_hz, 60, "RB1", "Tick rate of the replaced vsync wait");
REXCVAR_DEFINE_BOOL(rb2_renut_skip_vsync_timer, true, "RB1",
                    "Renut: skip the vsync timer sleep (Renut paces Swap itself)")
    .lifecycle(rex::cvar::Lifecycle::kHotReload);
REXCVAR_DEFINE_UINT32(rb2_yield_backoff_us, 50, "RB1",
                      "Backoff sleep in microseconds when a guest thread spins in NtYieldExecution")
    .range(0, 1000)
    .lifecycle(rex::cvar::Lifecycle::kHotReload);
REXCVAR_DEFINE_BOOL(rb2_yield_stats, false, "RB1",
                    "Log NtYieldExecution spin-wait counts every 5 s (diagnostic)")
    .lifecycle(rex::cvar::Lifecycle::kHotReload);
REXCVAR_DEFINE_INT32(rb2_render_scale, 100, "RB1",
                     "Internal render scale on Xenia fallback (50-100 %)")
    .range(50, 100);
REXCVAR_DEFINE_BOOL(rb2_tag_team_enhanced, false, "RB1",
                    "Offline Team Battle QoL setting (compat cvar)");

extern "C" REX_FUNC(__imp__sub_825144C8);  // D3DDevice_SynchronizeToPresentationInterval public wrapper
extern "C" REX_FUNC(__imp__sub_82446630);  // NtYieldExecution guest wrapper

#if defined(__ANDROID__)
extern "C" void rex_wait_while_in_background();
#endif

#if defined(DB_RENUT)
#include "renut_engine/gpu/banjo_renut_select.h"
#endif

// Mid-ASM hook at 0x8250F640 (CBlocker_Check spin loop `db16cyc` x8): avoid burning CPU on ARM64.
void Rb1GuestPollPause() {
#if defined(__aarch64__)
  asm volatile("yield" ::: "memory");
#else
  std::this_thread::yield();
#endif
}

// D3DDevice_SynchronizeToPresentationInterval public wrapper (0x825144C8)
REX_HOOK_RAW(sub_825144C8) {
  REX_FUNC_PROLOGUE();
#if defined(__ANDROID__)
  rex_wait_while_in_background();
#endif
#if defined(DB_RENUT)
  if (banjo::renut_gpu::Active() && REXCVAR_GET(rb2_renut_skip_vsync_timer)) {
    return;
  }
#endif
  if (!REXCVAR_GET(rb2_vsync_timer)) {
    __imp__sub_825144C8(ctx, base);
    return;
  }
  const uint32_t hz = REXCVAR_GET(rb2_vsync_hz) ? REXCVAR_GET(rb2_vsync_hz) : 60;
  const auto interval = std::chrono::nanoseconds(1000000000LL / hz);
  const auto now = std::chrono::steady_clock::now();
  std::this_thread::sleep_until(now + (interval - now.time_since_epoch() % interval));
}

// Guest NtYieldExecution wrapper (0x82446630): progressive backoff prevents tight spin-wait heat.
REX_HOOK_RAW(sub_82446630) {
  REX_FUNC_PROLOGUE();
  const uint32_t backoff_us = REXCVAR_GET(rb2_yield_backoff_us);
  if (backoff_us == 0) {
    __imp__sub_82446630(ctx, base);
    return;
  }
  using clock = std::chrono::steady_clock;
  thread_local clock::time_point last_yield{};
  thread_local uint32_t spin_streak = 0;
  const auto now = clock::now();
  const auto dt_us = std::chrono::duration_cast<std::chrono::microseconds>(now - last_yield).count();
  if (dt_us >= 0 && dt_us <= 200) {
    ++spin_streak;
  } else {
    spin_streak = 0;
  }
  if (spin_streak >= 4) {
    const uint32_t shift = spin_streak >= 32 ? 2u : (spin_streak >= 12 ? 1u : 0u);
    const uint32_t sleep_us = std::min<uint32_t>(backoff_us << shift, 400u);
    std::this_thread::sleep_for(std::chrono::microseconds(sleep_us));
    ctx.r3.u64 = 1;
  } else {
    __imp__sub_82446630(ctx, base);
  }
  last_yield = clock::now();
}
