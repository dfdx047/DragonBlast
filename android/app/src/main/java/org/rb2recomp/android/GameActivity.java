package org.rb2recomp.android;

import android.content.Context;
import android.graphics.Rect;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.util.TypedValue;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.Arrays;

import org.libsdl.app.SDLActivity;

/**
 * The game's window. SDL3's SDLActivity loads the native libraries and runs SDL_main (native/src/
 * android_main.cpp) on its own thread.
 *
 * Runs in its own process (":game", see the manifest): native libraries cannot be reloaded inside a
 * process, so every game session must start from a clean one.
 */
public class GameActivity extends SDLActivity {

    // SDL3 itself is linked statically into librexruntime.so, and its JNI methods live there, so the
    // runtime has to be loaded explicitly; the last entry is the library holding SDL_main.
    /**
     * Custom GPU drivers (Mesa Turnip folders) are put by the user into files/drivers/<name>/ of the
     * external app folder; a library can only be dlopen'd from internal storage, so copy them over
     * (when missing or a different size) before the native side starts.
     */
    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        // The launcher decrypts the game before starting this window (GameLib); if it is not there (an update
        // brought another one, or the window was restored on its own), go back to the launcher, which does it.
        if (!com.dfdx047.dragonblast.data.GameLib.ready(this)) {
            super.onCreate(savedInstanceState);   // loadLibraries() fails: SDL's broken-libraries path, no game thread
            startActivity(new android.content.Intent(this, com.dfdx047.dragonblast.LauncherActivity.class)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
            return;
        }
        android.content.SharedPreferences opts = LaunchConfig.gamePrefs(this);
        // SDL reads its hints from the environment too: keep running in the background when the
        // player turned "pause in background" off (set before SDL loads).
        if (!opts.getBoolean("pause_background", true)) {
            try {
                android.system.Os.setenv("SDL_ANDROID_BLOCK_ON_PAUSE", "0", true);
            } catch (Exception ignored) {
            }
        }
        // Screen orientation chosen in the launcher (Home tab). SDL sets the orientation again when it
        // creates its window, from the SDL_ORIENTATIONS hint, so give it the same choice.
        String orientation = opts.getString("orientation", "landscape");
        try {
            android.system.Os.setenv("SDL_ORIENTATIONS",
                    "portrait".equals(orientation) ? "Portrait PortraitUpsideDown"
                            : "sensor".equals(orientation) ? "LandscapeLeft LandscapeRight Portrait PortraitUpsideDown"
                            : "LandscapeLeft LandscapeRight", true);
        } catch (Exception ignored) {
        }
        // Per-game Mesa shader cache directory (Turnip / PanVK) so RB1 and RB2 shader caches stay isolated.
        try {
            java.io.File mesaCache = new java.io.File(
                    LaunchConfig.dir(this, com.dfdx047.dragonblast.data.GameTitle.activeCacheDirName(this)),
                    "mesa_shaders");
            //noinspection ResultOfMethodCallIgnored
            mesaCache.mkdirs();
            android.system.Os.setenv("MESA_SHADER_CACHE_DIR", mesaCache.getAbsolutePath(), true);
        } catch (Exception ignored) {
        }
        applyOrientation(orientation);
        try {
            // Drivers bundled in the APK (assets/drivers/<name>/<file>).
            android.content.res.AssetManager assets = getAssets();
            String[] bundled = assets.list("drivers");
            // Copies left by an earlier APK that bundled a driver this one does not carry.
            for (String old : new String[] {"turnip", "turnip8"}) {
                if (!LaunchConfig.bundled(this, old)) {
                    java.io.File dir = new java.io.File(getFilesDir(), "drivers/" + old);
                    java.io.File[] left = dir.listFiles();
                    if (left != null) {
                        for (java.io.File f : left) {
                            //noinspection ResultOfMethodCallIgnored
                            f.delete();
                        }
                        //noinspection ResultOfMethodCallIgnored
                        dir.delete();
                        android.util.Log.i("rb2", "removed driver copy no longer in the APK: " + dir);
                    }
                }
            }
            if (bundled != null) {
                for (String name : bundled) {
                    String[] files = assets.list("drivers/" + name);
                    if (files == null) {
                        continue;
                    }
                    java.io.File dst = new java.io.File(getFilesDir(), "drivers/" + name);
                    //noinspection ResultOfMethodCallIgnored
                    dst.mkdirs();
                    // The files are compressed in the APK (no length without reading them): copied once per
                    // installed APK, stamped with its install time.
                    String apkStamp = String.valueOf(getPackageManager().getPackageInfo(getPackageName(), 0).lastUpdateTime);
                    java.io.File stampFile = new java.io.File(dst, ".apk_stamp");
                    boolean fresh = false;
                    try {
                        fresh = apkStamp.equals(new String(java.nio.file.Files.readAllBytes(stampFile.toPath())));
                    } catch (java.io.IOException ignored) {
                    }
                    if (fresh) {
                        continue;
                    }
                    for (String file : files) {
                        java.io.File out = new java.io.File(dst, file);
                        if (out.exists()) {
                            //noinspection ResultOfMethodCallIgnored
                            out.setWritable(true);
                            //noinspection ResultOfMethodCallIgnored
                            out.delete();
                        }
                        try (java.io.InputStream in = assets.open("drivers/" + name + "/" + file);
                             java.io.OutputStream os = new java.io.FileOutputStream(out)) {
                            byte[] buf = new byte[1 << 16];
                            int n;
                            while ((n = in.read(buf)) > 0) {
                                os.write(buf, 0, n);
                            }
                        }
                        if (file.endsWith(".so")) {
                            try {
                                android.system.Os.chmod(out.getAbsolutePath(), 0444);
                            } catch (Throwable ignored) {
                                //noinspection ResultOfMethodCallIgnored
                                out.setReadOnly();
                            }
                        }
                        android.util.Log.i("rb2", "bundled driver file copied: " + out);
                        // A new copy of a driver gets another chance after earlier failures.
                        //noinspection ResultOfMethodCallIgnored
                        new java.io.File(getFilesDir(), "drivers/.failed_" + name).delete();
                    }
                    java.nio.file.Files.write(stampFile.toPath(), apkStamp.getBytes());
                }
            }
        } catch (Throwable t) {
            android.util.Log.w("rb2", "bundled driver copy failed", t);
        }
        try {
            java.io.File src = new java.io.File(LaunchConfig.root(this), "drivers");
            java.io.File[] folders = src.listFiles();
            if (folders != null) {
                for (java.io.File folder : folders) {
                    java.io.File[] files = folder.listFiles();
                    if (files == null) {
                        continue;
                    }
                    java.io.File dst = new java.io.File(getFilesDir(), "drivers/" + folder.getName());
                    //noinspection ResultOfMethodCallIgnored
                    dst.mkdirs();
                    for (java.io.File f : files) {
                        java.io.File out = new java.io.File(dst, f.getName());
                        if (!f.isFile() || (out.isFile() && out.length() == f.length())) {
                            if (out.isFile() && out.getName().endsWith(".so") && out.canWrite()) {
                                try {
                                    android.system.Os.chmod(out.getAbsolutePath(), 0444);
                                } catch (Throwable ignored) {
                                    //noinspection ResultOfMethodCallIgnored
                                    out.setReadOnly();
                                }
                            }
                            continue;
                        }
                        if (out.exists()) {
                            //noinspection ResultOfMethodCallIgnored
                            out.setWritable(true);
                            //noinspection ResultOfMethodCallIgnored
                            out.delete();
                        }
                        try (java.io.InputStream in = new java.io.FileInputStream(f);
                             java.io.OutputStream os = new java.io.FileOutputStream(out)) {
                            byte[] buf = new byte[1 << 16];
                            int n;
                            while ((n = in.read(buf)) > 0) {
                                os.write(buf, 0, n);
                            }
                        }
                        if (out.getName().endsWith(".so")) {
                            try {
                                android.system.Os.chmod(out.getAbsolutePath(), 0444);
                            } catch (Throwable ignored) {
                                //noinspection ResultOfMethodCallIgnored
                                out.setReadOnly();
                            }
                        }
                        android.util.Log.i("rb2", "driver file copied: " + out);
                        //noinspection ResultOfMethodCallIgnored
                        new java.io.File(getFilesDir(), "drivers/.failed_" + folder.getName()).delete();
                    }
                }
            }
        } catch (Throwable t) {
            android.util.Log.w("rb2", "driver copy failed", t);
        }
        super.onCreate(savedInstanceState);
        if (mLayout != null && !mBrokenLibraries) {
            // Install in-game rumble handler unconditionally so game_rumble works even with touch controls OFF
            // (physical controllers only, Issues #9 / #11).
            org.libsdl.app.DragonBlastHaptics.install(this);
            touch = new com.dfdx047.dragonblast.game.TouchOverlay(this, mLayout);
            touch.onCreate();
            menu = new com.dfdx047.dragonblast.game.GameMenu(this, mLayout, new MenuHost(), touch);
            // Let the edge swipes through to the app instead of the system back gesture (Android
            // allows up to 200 dp per edge; elsewhere the back gesture opens the menu too).
            final View decor = getWindow().getDecorView();
            // An edge swipe also reveals the system bars, and they stayed (shrinking the picture):
            // hide them again shortly after they appear.
            decor.setOnSystemUiVisibilityChangeListener(visibility -> {
                if ((visibility & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0) {
                    decor.postDelayed(this::hideSystemBars, 1500);
                }
            });
            decor.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                int w = r - l, h = b - t, band = dp(200), edge = dp(EDGE_DP);
                int top = Math.max(0, h / 2 - band / 2);
                v.setSystemGestureExclusionRects(Arrays.asList(
                        new Rect(0, top, edge, top + band), new Rect(w - edge, top, w, top + band)));
            });
        }
    }

    // --- in-game menu ------------------------------------------------------------------------------

    /** Sets an engine setting by name while the game runs (android/native/src/live_settings.cpp). */
    static native boolean nativeSetCvar(String name, String value);

    /** Tells the game the Xbox Guide opened / closed (it pauses gameplay). */
    static native void nativeSystemUi(boolean open);

    /** The same full-screen flags SDL sets (SDLActivity COMMAND_CHANGE_WINDOW_STYLE). */
    private void hideSystemBars() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(android.view.WindowInsets.Type.systemBars());
            }
        }
    }

    private static final int EDGE_DP = 36;      // a swipe must start this close to the left/right edge
    private static final int SWIPE_DP = 48;     // ... and travel this far inwards
    private com.dfdx047.dragonblast.game.GameMenu menu;
    /** Dragon Blast on-screen controls (com.dfdx047.dragonblast.game). */
    private com.dfdx047.dragonblast.game.TouchOverlay touch;
    private boolean edgeTracking, edgeFromRight, swallowGesture;
    private float edgeDownX, edgeDownY;

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    private void openMenu(boolean fromRight) {
        // The panel always comes in from the left, whichever edge was swiped.
        if (menu != null && !menu.isOpen()) {
            menu.open();
        }
    }

    /** What the in-game menu (com.dfdx047.dragonblast.game.GameMenu) asks of this window. */
    private final class MenuHost implements com.dfdx047.dragonblast.game.GameMenuHost {
        @Override
        public boolean setCvar(String name, String value) {
            try {
                return nativeSetCvar(name, value);
            } catch (UnsatisfiedLinkError e) {
                return false;  // native side not loaded yet
            }
        }

        @Override
        public void menuShown(boolean open) {
            try {
                nativeSystemUi(open);
            } catch (UnsatisfiedLinkError ignored) {
            }
            hideSystemBars();
            if (touch != null) {
                touch.setSideMenuOpen(open);
            }
            if (!open && mSurface != null) {
                mSurface.requestFocus();
            }
        }

        @Override
        public void fpsModeChanged(int mode) {
            requestDisplayRate(mode == 3 || !"off".equals(LaunchConfig.zeroFgMode(GameActivity.this)));
            getWindow().getDecorView().postDelayed(GameActivity.this::hideSystemBars, 800);
        }

        @Override
        public void zeroFgModeChanged(String mode) {
            requestDisplayRate(LaunchConfig.fpsMode(GameActivity.this) == 3 || !"off".equals(mode));
            getWindow().getDecorView().postDelayed(GameActivity.this::hideSystemBars, 800);
        }

        @Override
        public void orientationChanged(String key) {
            applyOrientation(key);
        }

        @Override
        public void restartGame() {
            leave(true);
        }

        @Override
        public void exitToLauncher() {
            leave(false);
        }

        @Override
        public void openControlsEditor(boolean menuLayout) {
            startActivity(new android.content.Intent(GameActivity.this,
                    com.dfdx047.dragonblast.controls.ControlsEditorActivity.class)
                    .putExtra(com.dfdx047.dragonblast.controls.ControlsEditorActivity.EXTRA_MENU, menuLayout));
        }

        @Override
        public void exportLogs() {
            try {
                startActivity(com.dfdx047.dragonblast.data.Diagnostics.INSTANCE.exportLogs(GameActivity.this,
                        new com.dfdx047.dragonblast.data.SettingsStore(
                                GameActivity.this,
                                com.dfdx047.dragonblast.data.GameTitle.active(GameActivity.this)).load()));
            } catch (Throwable t) {
                android.util.Log.w("rb2", "log export failed", t);
            }
        }

        @Override
        public java.util.List<String> sessionInfo() {
            java.util.List<String> lines = new java.util.ArrayList<>();
            android.content.SharedPreferences opts = LaunchConfig.gamePrefs(GameActivity.this);
            lines.add(getString(com.dfdx047.dragonblast.R.string.menu_info_renderer,
                    LaunchConfig.renut(GameActivity.this) ? "Renut" : "Xenia"));
            lines.add(getString(com.dfdx047.dragonblast.R.string.menu_info_gpu, LaunchConfig.gpuName(GameActivity.this)));
            lines.add(getString(com.dfdx047.dragonblast.R.string.menu_info_driver, LaunchConfig.driverLabel(GameActivity.this)));
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            lines.add(getString(com.dfdx047.dragonblast.R.string.menu_info_render,
                    LaunchConfig.renderSizeOfHeight(LaunchConfig.renderHeight(GameActivity.this)),
                    Math.max(dm.widthPixels, dm.heightPixels) + "x" + Math.min(dm.widthPixels, dm.heightPixels)));
            return lines;
        }
    }

    /** Ends this game process: back to the launcher, which starts the game again when [play]. */
    private void leave(boolean play) {
        android.content.Intent intent = new android.content.Intent()
                .setClassName(this, "com.dfdx047.dragonblast.LauncherActivity");
        if (play) {
            intent.putExtra("play", true);
        }
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
        // The game process cannot unload its native libraries: end it; the launcher starts a new one.
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    private void applyOrientation(String orientation) {
        switch (orientation) {
            case "portrait":
                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
                break;
            case "sensor":
                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
                break;
            default:
                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        }
    }

    private void closeMenuIfOpen() {
        if (menu != null && menu.isOpen()) {
            menu.close();
        }
        if (mSurface != null) {
            mSurface.requestFocus();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (menu == null) {
            return super.dispatchTouchEvent(ev);
        }
        final int action = ev.getActionMasked();
        if (swallowGesture) {
            // The rest of the swipe that opened the menu.
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                swallowGesture = false;
            }
            return true;
        }
        if (menu.isOpen()) {
            boolean handled = super.dispatchTouchEvent(ev);
            if (!menu.isOpen() && mSurface != null) {
                mSurface.requestFocus();
            }
            return handled;
        }
        if (touch != null && touch.onScreenTouch(ev)) {
            return true;
        }
        if (action == MotionEvent.ACTION_DOWN) {
            int width = getWindow().getDecorView().getWidth();
            float x = ev.getX();
            edgeTracking = x < dp(EDGE_DP) || x > width - dp(EDGE_DP);
            edgeFromRight = x > width / 2f;
            edgeDownX = x;
            edgeDownY = ev.getY();
        } else if (action == MotionEvent.ACTION_MOVE && edgeTracking) {
            float dx = edgeFromRight ? edgeDownX - ev.getX() : ev.getX() - edgeDownX;
            float dy = Math.abs(ev.getY() - edgeDownY);
            if (dx > dp(SWIPE_DP) && dx > dy) {
                edgeTracking = false;
                MotionEvent cancel = MotionEvent.obtain(ev);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                swallowGesture = true;
                openMenu(edgeFromRight);
                return true;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            edgeTracking = false;
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        // The system back (key or edge gesture, which HyperOS and others deliver as KEYCODE_BACK) and the
        // controller's Guide button open the menu. SDL would otherwise take BACK for the game. The Back / View
        // button of a real controller also reports KEYCODE_BACK: that one stays the game's.
        if (menu != null && !menu.isOpen()) {
            int code = event.getKeyCode();
            InputDevice dev = event.getDevice();
            boolean fromPad = dev != null && !dev.isVirtual()
                    && (event.getSource() & (InputDevice.SOURCE_GAMEPAD | InputDevice.SOURCE_JOYSTICK)) != 0;
            if ((code == KeyEvent.KEYCODE_BACK && !fromPad) || code == KeyEvent.KEYCODE_BUTTON_MODE) {
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    openMenu(false);
                }
                return true;
            }
        }
        if (touch != null) {
            touch.onPhysicalInput(event);
        }
        if (menu != null && menu.isOpen()) {
            // Everything goes to the menu, never to the game.
            menu.onKey(event);
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        if (touch != null) {
            touch.onPhysicalInput(ev);
        }
        if (menu != null && menu.isOpen()) {
            // Sticks and the d-pad (hat) move through the menu, never reach the game.
            menu.onMotion(ev);
            return true;
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    @Override
    public void onBackPressed() {
        // The system back gesture is a swipe in from either edge too: it opens / closes the menu
        // instead of leaving the game.
        if (menu == null) {
            super.onBackPressed();
        } else if (menu.isOpen()) {
            closeMenuIfOpen();
        } else {
            openMenu(false);
        }
    }

    @Override
    protected String[] getLibraries() {
        return new String[] {runtimeLibraryName(this), "game"};
    }

    /**
     * The runtime of this CPU's set (CpuSet: librexruntime*.so or, on Armv8.0, librexruntime_v80*.so), then the game
     * the launcher decrypted into the private files folder (GameLib: it never ships in the clear).
     */
    @Override
    public void loadLibraries() {
        if (!com.dfdx047.dragonblast.data.GameLib.ready(this)) {
            throw new UnsatisfiedLinkError("the game is not unpacked yet (the launcher does it)");
        }
        System.loadLibrary(runtimeLibraryName(this));
        System.load(com.dfdx047.dragonblast.data.GameLib.file(this).getAbsolutePath());
    }

    @Override
    protected String getMainSharedObject() {
        return com.dfdx047.dragonblast.data.GameLib.file(this).getAbsolutePath();
    }

    /**
     * The SDK suffixes its library names with the build configuration ("rexruntimerd" for a RelWithDebInfo build,
     * plain "rexruntime" for Release); the Armv8.0 set adds "_v80" before it. Use whichever was packaged.
     */
    static String runtimeLibraryName(Context context) {
        String set = com.dfdx047.dragonblast.data.CpuSet.getSuffix();
        java.io.File dir = new java.io.File(context.getApplicationInfo().nativeLibraryDir);
        java.io.File[] found = dir.listFiles((d, name) -> name.startsWith("librexruntime" + set) && name.endsWith(".so")
                && (!set.isEmpty() || !name.contains("_v80")));
        if (found != null && found.length > 0) {
            String name = found[0].getName();
            return name.substring(3, name.length() - 3);   // strip "lib" and ".so"
        }
        return "rexruntime" + set;
    }

    @Override
    protected String[] getArguments() {
        return LaunchConfig.buildArguments(this);
    }

    /**
     * Experiment: when files/highrefresh.txt exists, ask for the display's fastest mode at the
     * current resolution (the Thor's panel runs 60 Hz unless the app asks for 120).
     */
    /**
     * Writes the current display refresh rate (rounded Hz) to files/display_hz.txt; frame generation
     * reads it to show 2 frames per guest frame at 60 Hz and 4 at 120 Hz.
     */
    private void writeDisplayHz() {
        try {
            float hz = getWindowManager().getDefaultDisplay().getRefreshRate();
            java.io.File f = new java.io.File(LaunchConfig.root(this), "display_hz.txt");
            try (java.io.FileWriter w = new java.io.FileWriter(f)) {
                w.write(Integer.toString(Math.round(hz)));
            }
        } catch (Throwable t) {
            android.util.Log.w("rb2", "display_hz failed", t);
        }
    }

    private android.hardware.display.DisplayManager.DisplayListener displayListener;

    @Override
    protected void onResume() {
        super.onResume();
        writeDisplayHz();
        if (displayListener == null) {
            displayListener = new android.hardware.display.DisplayManager.DisplayListener() {
                @Override public void onDisplayAdded(int displayId) {}
                @Override public void onDisplayRemoved(int displayId) {}
                @Override public void onDisplayChanged(int displayId) { writeDisplayHz(); }
            };
            ((android.hardware.display.DisplayManager) getSystemService(DISPLAY_SERVICE))
                    .registerDisplayListener(displayListener, null);
        }
        // Back from the controls editor (or the launcher): read the settings and layouts again.
        if (touch != null) {
            touch.reload();
        }
        if (menu != null) {
            menu.refresh();
        }
        requestDisplayRate(LaunchConfig.fpsMode(this) == 3
                || !"off".equals(LaunchConfig.zeroFgMode(this))
                || new java.io.File(LaunchConfig.root(this), "highrefresh.txt").exists());
        // A display mode switch can bring the system bars back: hide them again once it settled.
        getWindow().getDecorView().postDelayed(this::hideSystemBars, 800);
    }

    @Override
    protected void onPause() {
        if (touch != null) {
            touch.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (touch != null) {
            touch.onDestroy();
            touch = null;
        }
        if (menu != null) {
            menu.destroy();
        }
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && menu != null) {
            hideSystemBars();
        }
    }

    /**
     * Asks for the display's 120 Hz mode (60 fps + frame generation shows 120) or its 60 Hz mode
     * (everything else: no point refreshing faster than the frames, and it costs power). The
     * system's peak refresh rate setting still caps what is granted.
     */
    private void requestDisplayRate(boolean high) {
        try {
            android.view.Display display = getWindowManager().getDefaultDisplay();
            android.view.Display.Mode current = display.getMode();
            float want = high ? 120f : 60f;
            int best = current.getModeId();
            float bestDiff = Float.MAX_VALUE;
            for (android.view.Display.Mode m : display.getSupportedModes()) {
                if (m.getPhysicalWidth() == current.getPhysicalWidth()
                        && m.getPhysicalHeight() == current.getPhysicalHeight()
                        && Math.abs(m.getRefreshRate() - want) < bestDiff) {
                    best = m.getModeId();
                    bestDiff = Math.abs(m.getRefreshRate() - want);
                }
            }
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            if (lp.preferredDisplayModeId != best) {
                lp.preferredDisplayModeId = best;
                getWindow().setAttributes(lp);
                android.util.Log.i("rb2", "preferred display mode " + best + " (" + want + " Hz wanted)");
            }
        } catch (Throwable t) {
            android.util.Log.w("rb2", "display rate request failed", t);
        }
    }

    /**
     * Called from native code (the SDK's Android runtime resolves this exact name and signature when
     * it starts, and refuses to start without it). Opens a content:// document and hands back its
     * file descriptor. Not used while the game is read from an extracted folder, but required.
     */
    public static ParcelFileDescriptor openContentFd(String uri, String mode) {
        try {
            Context context = SDLActivity.getContext();
            return context.getContentResolver().openFileDescriptor(Uri.parse(uri), mode);
        } catch (Exception e) {
            android.util.Log.e("rb2", "openContentFd failed for " + uri, e);
            return null;
        }
    }
}
