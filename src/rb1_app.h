// rb1 - Dragon Ball: Raging Blast (USA, Title ID 4E4D0803), recompiled with ReXGlue (SDK 0.10).
#pragma once

#include <rex/cvar.h>
#include <rex/logging.h>
#include <rex/perf/counter.h>
#include <rex/rex_app.h>
#include "mod_overlay.h"
#include "local_mp_input.h"

#if defined(DB_RENUT)
#include "rb2_renut_app.h"
#endif

class Rb1App : public rex::ReXApp {
 public:
  using rex::ReXApp::ReXApp;

  static std::unique_ptr<rex::ui::WindowedApp> Create(rex::ui::WindowedAppContext& ctx) {
    return std::unique_ptr<Rb1App>(new Rb1App(ctx, "rb1", PPCImageConfig));
  }

#if defined(DB_RENUT)
  void OnPreSetup(rex::RuntimeConfig& config) override { Rb2RenutPreSetup(config); }

  std::optional<rex::PathConfig> OnFinalizePaths(const rex::PathConfig& defaults,
                                                 std::function<void(rex::PathConfig)> resume) override {
    Rb2RenutStart(app_context(), [this] { return imgui_drawer(); });
    return ReXApp::OnFinalizePaths(defaults, std::move(resume));
  }

  std::unique_ptr<rex::ui::ImmediateDrawer> OnCreateImmediateDrawer() override {
    if (banjo::renut_gpu::Active()) return renut::gpu::CreateOverlayDrawer();
    return ReXApp::OnCreateImmediateDrawer();
  }

  void OnWindowPixelSizeChanged(uint32_t width, uint32_t height) override {
    ReXApp::OnWindowPixelSizeChanged(width, height);
    if (banjo::renut_gpu::Active()) renut::gpu::OnWindowResized();
  }

  void OnShutdown() override {
    if (banjo::renut_gpu::Active()) renut::gpu::ShutdownRenderer();
  }
#endif

  void OnPostSetup() override {
    if (runtime()) {
      dragonblast::mods::InstallOverlay(*runtime(), game_data_root());
      dragonblast::input::InstallLocalMultiplayer(*runtime());
    }
    std::string csv_path = REXCVAR_QUERY(std::string, perf_log_csv);
    if (!csv_path.empty()) {
      rex::perf::SetCsvLogPath(csv_path);
      REXLOG_INFO("perf: csv -> {}", csv_path);
    }
  }
};
