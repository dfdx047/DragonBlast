// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.data

import android.content.Context
import android.content.SharedPreferences

/** How the game window is held. */
enum class Orientation(val key: String) { LANDSCAPE("landscape"), PORTRAIT("portrait"), SENSOR("sensor") }

/** Frame rate modes, same numbers as LaunchConfig.fps_mode. */
enum class FpsMode(val code: Int) { SIXTY(2), SIXTY_FG(3) }

/** ZeroFG v1.3.0 optical-flow frame generation engine (off / reallyzero / zero). */
enum class ZeroFgMode(val key: String) { OFF("off"), REALLY_ZERO("reallyzero"), ZERO("zero") }

/** Local offline multiplayer mode (independent per game). */
enum class LocalMpMode(val key: String) {
    /** Single-player default (touch + physical pads merged to Player 1). */
    OFF("off"),
    /** Two physical USB/Bluetooth controllers: Pad 1 -> P1, Pad 2 -> P2. */
    TWO_PADS("two_pads"),
    /** On-screen touch controls -> P1, Physical controller -> P2 (or vice-versa). */
    PAD_PLUS_TOUCH("pad_touch"),
}

/** Scan-out filter; code = present_effect_live (1 bilinear, 2 FSR 1, 3 CAS). */
enum class Upscaler(val key: String, val code: Int) { BILINEAR("bilinear", 1), FSR("fsr", 2), CAS("cas", 3) }

/** How the 16:9 picture fills a wider phone screen: black side bars, or stretched to the whole width. */
enum class AspectMode(val key: String) { ORIGINAL("16:9"), STRETCH("stretch") }

enum class Renderer(val key: String) { XENIA("xenia"), RENUT("renut") }

enum class TouchMode(val key: String) { OFF("off"), AUTO("auto"), ALWAYS("always") }

/** The three ready-made on-screen controllers. */
enum class TouchPreset(val key: String) { PRO("pro"), NORMAL("normal"), CASUAL("casual") }

/** Look of the on-screen face buttons. */
enum class ButtonStyle(val key: String) { DRAGON("dragon"), XBOX("xbox"), PLAYSTATION("playstation"), NINTENDO("nintendo") }

/** Fight controls: Raging Blast's own, Modern one-tap, or Budokai Tenkaichi 3's layout. */
enum class ControlScheme(val key: String) { RAGING_BLAST("rb2"), MODERN("modern"), TENKAICHI("bt3") }

enum class StickMode(val key: String) { FIXED("fixed"), DYNAMIC("dynamic") }

enum class Haptics(val key: String) { OFF("off"), LIGHT("light"), STRONG("strong") }

/** App language: the phone's (pt -> Portuguese, es -> Spanish, anything else -> English) or a fixed one. */
enum class AppLanguage(val tag: String) { SYSTEM(""), EN("en"), PT("pt-BR"), ES("es") }

/** Xbox 360 system language passed to the game (--user_language, XLanguage enum). */
enum class GameLanguage(val key: String, val xlang: Int) {
    AUTO("auto", 0),
    EN("en", 1),
    ES("es", 5),
    FR("fr", 4),
    DE("de", 3),
    IT("it", 6),
    JA("ja", 2),
}

data class Settings(
    // Home
    val orientation: Orientation = Orientation.LANDSCAPE,
    // Graphics
    val renderHeight: Int = 720,
    val upscaler: Upscaler = Upscaler.BILINEAR,
    val fpsMode: FpsMode = FpsMode.SIXTY,
    val zeroFgMode: ZeroFgMode = ZeroFgMode.OFF,
    val renderer: Renderer = Renderer.RENUT,
    val aspect: AspectMode = AspectMode.ORIGINAL,
    val showFps: Boolean = false,
    // Renut effects
    val fxBloom: Boolean = true,
    val fxShadows: Boolean = true,
    val pauseInBackground: Boolean = true,
    val stereoAudio: Boolean = true,
    // Controls
    val touchMode: TouchMode = TouchMode.AUTO,
    val touchPreset: TouchPreset = TouchPreset.NORMAL,
    val buttonStyle: ButtonStyle = ButtonStyle.DRAGON,
    val controlScheme: ControlScheme = ControlScheme.RAGING_BLAST,
    val touchOpacity: Int = 70,
    val touchScale: Int = 100,
    val stickMode: StickMode = StickMode.DYNAMIC,
    val stickDeadZone: Int = 12,
    val swipeButtons: Boolean = false,
    val leftHanded: Boolean = false,
    val haptics: Haptics = Haptics.LIGHT,
    /** In-game controller/phone vibration (rumble) when landing or taking hits (Issues #9 / #11). */
    val gameRumble: Boolean = true,
    /** Local P1 vs P2 offline multiplayer (independent per title). */
    val localMpMode: LocalMpMode = LocalMpMode.OFF,
    /** Swap P1/P2 assignment in PAD_PLUS_TOUCH mode (false: Touch=P1 Pad=P2; true: Pad=P1 Touch=P2). */
    val localMpTouchIsP2: Boolean = false,
    // Mods & Game Extras (offline only, isolated per game)
    val modsEnabled: Boolean = true,
    val tagTeamEnhanced: Boolean = true,
    // Debug
    val verboseLog: Boolean = false,
    val gpuStats: Boolean = false,
    val extraArgs: String = "",
    // App
    val language: AppLanguage = AppLanguage.SYSTEM,
    val gameLanguage: GameLanguage = GameLanguage.AUTO,
    val autoUpdates: Boolean = true,
)

/**
 * Per-game SharedPreferences store:
 * - RB2 uses "options" (preserving all v0.3.x keys for seamless upgrades).
 * - RB1 uses "options_rb1" (fully independent graphics, ZeroFG, controls, local MP and mods).
 * App-wide language is mirrored to "options" so DragonBlastApp reads it on startup.
 */
class SettingsStore(context: Context, private val title: GameTitle = GameTitle.RB2) {
    private val app = context.applicationContext
    private val prefs: SharedPreferences = app.getSharedPreferences(title.prefsName, Context.MODE_PRIVATE)
    private val globalPrefs: SharedPreferences = app.getSharedPreferences(GameTitle.RB2.prefsName, Context.MODE_PRIVATE)

    fun load(): Settings {
        val d = Settings(renderHeight = defaultRenderHeight(), touchPreset = TouchPreset.NORMAL)
        fun <E : Enum<E>> e(p: SharedPreferences, key: String, values: Array<E>, def: E, keyOf: (E) -> String) =
            p.getString(key, null)?.let { s -> values.firstOrNull { keyOf(it) == s } } ?: def
        return Settings(
            orientation = e(prefs, "orientation", Orientation.entries.toTypedArray(), d.orientation) { it.key },
            renderHeight = storedRenderHeight(prefs, d.renderHeight),
            upscaler = prefs.getString("upscaler", null)?.let { k -> Upscaler.entries.firstOrNull { it.key == k } }
                ?: if (prefs.getBoolean("fsr", false)) Upscaler.FSR else Upscaler.BILINEAR,
            fpsMode = if (prefs.getInt("fps_mode", 2) == 3) FpsMode.SIXTY_FG else FpsMode.SIXTY,
            zeroFgMode = e(prefs, "zerofg_mode", ZeroFgMode.entries.toTypedArray(), d.zeroFgMode) { it.key },
            renderer = e(prefs, "renderer", Renderer.entries.toTypedArray(), d.renderer) { it.key },
            aspect = e(prefs, "aspect", AspectMode.entries.toTypedArray(), d.aspect) { it.key },
            showFps = prefs.getBoolean("show_fps", false),
            fxBloom = prefs.getBoolean("fx_bloom", !weak),
            fxShadows = prefs.getBoolean("fx_shadows", !weak),
            pauseInBackground = prefs.getBoolean("pause_background", true),
            autoUpdates = globalPrefs.getBoolean("auto_updates", true),
            stereoAudio = prefs.getBoolean("audio_stereo", true),
            touchMode = e(prefs, "touch_mode", TouchMode.entries.toTypedArray(), d.touchMode) { it.key },
            touchPreset = e(prefs, "touch_preset", TouchPreset.entries.toTypedArray(), d.touchPreset) { it.key },
            buttonStyle = e(prefs, "button_style", ButtonStyle.entries.toTypedArray(), d.buttonStyle) { it.key },
            controlScheme = e(prefs, "control_scheme", ControlScheme.entries.toTypedArray(), d.controlScheme) { it.key },
            touchOpacity = prefs.getInt("touch_opacity", d.touchOpacity),
            touchScale = prefs.getInt("touch_scale", d.touchScale),
            stickMode = e(prefs, "stick_mode", StickMode.entries.toTypedArray(), d.stickMode) { it.key },
            stickDeadZone = prefs.getInt("stick_dead_zone", d.stickDeadZone),
            swipeButtons = prefs.getBoolean("swipe_buttons", false),
            leftHanded = prefs.getBoolean("left_handed", false),
            haptics = e(prefs, "haptics", Haptics.entries.toTypedArray(), d.haptics) { it.key },
            gameRumble = prefs.getBoolean("game_rumble", true),
            localMpMode = e(prefs, "local_mp_mode", LocalMpMode.entries.toTypedArray(), d.localMpMode) { it.key },
            localMpTouchIsP2 = prefs.getBoolean("local_mp_touch_p2", false),
            modsEnabled = prefs.getBoolean("mods_enabled", true),
            tagTeamEnhanced = prefs.getBoolean("tag_team_enhanced", true),
            verboseLog = prefs.getBoolean("verbose_log", false),
            gpuStats = prefs.getBoolean("gpu_stats", false),
            extraArgs = prefs.getString("extra_args", "") ?: "",
            language = e(globalPrefs, "language", AppLanguage.entries.toTypedArray(), d.language) { it.name },
            gameLanguage = e(prefs, "game_language", GameLanguage.entries.toTypedArray(), d.gameLanguage) { it.key },
        )
    }

    fun save(s: Settings) {
        prefs.edit()
            .putString("orientation", s.orientation.key)
            .putInt("render_height", s.renderHeight)
            .putInt("render_scale", xeniaScale(s.renderHeight))
            .putString("upscaler", s.upscaler.key)
            .putBoolean("fsr", s.upscaler == Upscaler.FSR)
            .putInt("fps_mode", s.fpsMode.code)
            .putString("zerofg_mode", s.zeroFgMode.key)
            .putString("renderer", s.renderer.key)
            .putString("aspect", s.aspect.key)
            .putBoolean("show_fps", s.showFps)
            .putBoolean("fx_bloom", s.fxBloom)
            .putBoolean("fx_shadows", s.fxShadows)
            .putBoolean("pause_background", s.pauseInBackground)
            .putBoolean("audio_stereo", s.stereoAudio)
            .putString("touch_mode", s.touchMode.key)
            .putString("touch_preset", s.touchPreset.key)
            .putString("button_style", s.buttonStyle.key)
            .putString("control_scheme", s.controlScheme.key)
            .putInt("touch_opacity", s.touchOpacity)
            .putInt("touch_scale", s.touchScale)
            .putString("stick_mode", s.stickMode.key)
            .putInt("stick_dead_zone", s.stickDeadZone)
            .putBoolean("swipe_buttons", s.swipeButtons)
            .putBoolean("left_handed", s.leftHanded)
            .putString("haptics", s.haptics.key)
            .putBoolean("game_rumble", s.gameRumble)
            .putString("local_mp_mode", s.localMpMode.key)
            .putBoolean("local_mp_touch_p2", s.localMpTouchIsP2)
            .putBoolean("mods_enabled", s.modsEnabled)
            .putBoolean("tag_team_enhanced", s.tagTeamEnhanced)
            .putBoolean("verbose_log", s.verboseLog)
            .putBoolean("gpu_stats", s.gpuStats)
            .putString("extra_args", s.extraArgs)
            .putString("game_language", s.gameLanguage.key)
            .apply()
        globalPrefs.edit()
            .putString("language", s.language.name)
            .putBoolean("auto_updates", s.autoUpdates)
            .apply()
    }

    fun reset() {
        val keepLang = globalPrefs.getString("language", null)
        val keepDriver = prefs.getInt("gpu_driver", 0)
        val keepCustomName = prefs.getString("custom_driver_name", null)
        val keepCustomLib = prefs.getString("custom_driver_lib", null)
        val keepCustomStore = prefs.getString("custom_driver_store", null)
        prefs.edit().clear().apply()
        prefs.edit().apply {
            if (keepLang != null && title == GameTitle.RB2) putString("language", keepLang)
            putInt("gpu_driver", keepDriver)
            if (keepCustomName != null) putString("custom_driver_name", keepCustomName)
            if (keepCustomLib != null) putString("custom_driver_lib", keepCustomLib)
            if (keepCustomStore != null) putString("custom_driver_store", keepCustomStore)
        }.apply()
    }

    private fun defaultRenderHeight(): Int = org.rb2recomp.android.LaunchConfig.defaultRenderHeight(app)
    private val weak by lazy { org.rb2recomp.android.LaunchConfig.weakDevice(app) }

    companion object {
        val RENDER_HEIGHTS = listOf(360, 480, 540, 720, 1080, 1440, 2160)
        const val XENIA_MAX_HEIGHT = 720

        fun heightsFor(renderer: Renderer): List<Int> =
            if (renderer == Renderer.RENUT) RENDER_HEIGHTS else RENDER_HEIGHTS.filter { it <= XENIA_MAX_HEIGHT }

        fun effectiveHeight(renderer: Renderer, height: Int): Int =
            if (renderer == Renderer.RENUT) height else minOf(height, XENIA_MAX_HEIGHT)

        fun xeniaScale(height: Int): Int = (height * 100 / 720).coerceIn(50, 100)

        fun heightLabel(height: Int): String {
            val name = when (height) { 1440 -> "2K"; 2160 -> "4K"; else -> "${height}p" }
            return "$name · ${(height * 16 + 8) / 9}x$height"
        }

        fun storedRenderHeight(prefs: SharedPreferences, default: Int): Int {
            val h = prefs.getInt("render_height", 0)
            if (h in RENDER_HEIGHTS) return h
            if (!prefs.contains("render_scale")) return default
            val old = prefs.getInt("render_scale", 100) * 720 / 100
            return RENDER_HEIGHTS.filter { it <= XENIA_MAX_HEIGHT }.minBy { kotlin.math.abs(it - old) }
        }
    }
}

data class PresetTuning(
    val buttonHitScale: Float,
    val stickRadiusDp: Int,
    val stickMode: StickMode,
    val swipe: Boolean,
    val holdToCharge: Boolean,
)

fun TouchPreset.tuning(): PresetTuning = when (this) {
    TouchPreset.PRO -> PresetTuning(1.25f, 74, StickMode.DYNAMIC, swipe = true, holdToCharge = false)
    TouchPreset.NORMAL -> PresetTuning(1.10f, 70, StickMode.DYNAMIC, swipe = false, holdToCharge = false)
    TouchPreset.CASUAL -> PresetTuning(1.20f, 78, StickMode.FIXED, swipe = false, holdToCharge = true)
}

enum class FxPreset(val bloom: Boolean, val shadows: Boolean) {
    LIGHT(false, false), BALANCED(true, false), QUALITY(true, true);

    companion object {
        fun of(s: Settings): FxPreset? = entries.firstOrNull { it.bloom == s.fxBloom && it.shadows == s.fxShadows }
    }
}
