// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package org.libsdl.app;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/**
 * In-game vibration (rumble) handler for both the device motor (via DragonBlastPad) and physical
 * controllers. Respects the per-game "game_rumble" option (GitHub Issues #9 / #11) live.
 */
public final class DragonBlastHaptics extends SDLHapticHandler {
    private static volatile boolean sRumbleEnabled = true;
    private static volatile DragonBlastHaptics sInstance;
    private static final java.util.Set<Integer> sPhysicalDevices = new java.util.concurrent.CopyOnWriteArraySet<>();

    private final SDLHapticHandler mBase;
    private final Vibrator mVibrator;

    private DragonBlastHaptics(SDLHapticHandler base, Context context) {
        mBase = base;
        Vibrator v;
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            v = vm != null ? vm.getDefaultVibrator() : null;
        } else {
            v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }
        mVibrator = (v != null && v.hasVibrator()) ? v : null;
        String prefsName = com.dfdx047.dragonblast.data.GameTitle.activePrefsName(context);
        sRumbleEnabled = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).getBoolean("game_rumble", true);
    }

    /** Live toggle from the in-game menu or launcher. */
    public static void setEnabled(boolean enabled) {
        sRumbleEnabled = enabled;
        DragonBlastHaptics inst = sInstance;
        if (!enabled && inst != null) {
            if (inst.mVibrator != null) {
                try {
                    inst.mVibrator.cancel();
                } catch (Exception ignored) {
                }
            }
            for (Integer id : sPhysicalDevices) {
                try {
                    inst.mBase.stop(id);
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static synchronized void install(Context context) {
        if (context == null) {
            return;
        }
        if (SDLControllerManager.mHapticHandler instanceof DragonBlastHaptics) {
            String prefsName = com.dfdx047.dragonblast.data.GameTitle.activePrefsName(context);
            setEnabled(context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).getBoolean("game_rumble", true));
            return;
        }
        SDLHapticHandler base = SDLControllerManager.mHapticHandler;
        if (base == null) {
            base = Build.VERSION.SDK_INT >= 31 ? new SDLHapticHandler_API31() : new SDLHapticHandler_API26();
        }
        DragonBlastHaptics h = new DragonBlastHaptics(base, context.getApplicationContext());
        sInstance = h;
        SDLControllerManager.mHapticHandler = h;
    }

    private void vibrate(float intensity, int length) {
        if (mVibrator == null) {
            return;
        }
        if (!sRumbleEnabled || intensity <= 0.01f || length <= 0) {
            mVibrator.cancel();
            return;
        }
        int amp = Math.max(1, Math.min(255, Math.round(intensity * 255f)));
        try {
            mVibrator.vibrate(VibrationEffect.createOneShot(Math.min(length, 5000), amp));
        } catch (Exception ignored) {
        }
    }

    @Override
    void run(int device_id, float intensity, int length) {
        if (device_id != DragonBlastPad.DEVICE_ID) {
            sPhysicalDevices.add(device_id);
        }
        if (!sRumbleEnabled) {
            stop(device_id);
            return;
        }
        if (device_id == DragonBlastPad.DEVICE_ID) {
            vibrate(intensity, length);
        } else {
            mBase.run(device_id, intensity, length);
        }
    }

    @Override
    void rumble(int device_id, float low_frequency_intensity, float high_frequency_intensity, int length) {
        if (device_id != DragonBlastPad.DEVICE_ID) {
            sPhysicalDevices.add(device_id);
        }
        if (!sRumbleEnabled) {
            stop(device_id);
            return;
        }
        if (device_id == DragonBlastPad.DEVICE_ID) {
            vibrate(Math.max(low_frequency_intensity, high_frequency_intensity), length);
        } else {
            mBase.rumble(device_id, low_frequency_intensity, high_frequency_intensity, length);
        }
    }

    @Override
    void stop(int device_id) {
        if (device_id == DragonBlastPad.DEVICE_ID) {
            if (mVibrator != null) {
                mVibrator.cancel();
            }
        } else {
            mBase.stop(device_id);
        }
    }

    @Override
    synchronized void pollHapticDevices() {
        mBase.pollHapticDevices();
    }

    @Override
    synchronized protected SDLHaptic getHaptic(int device_id) {
        return mBase.getHaptic(device_id);
    }
}
