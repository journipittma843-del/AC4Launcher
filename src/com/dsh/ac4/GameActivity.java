package com.dsh.ac4;

import android.app.NativeActivity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.FrameMetrics;
import android.view.Choreographer;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.view.*;

/** 原生宿主：钉 60Hz + 手柄接入时隐藏移植层触控按键 */
public class GameActivity extends NativeActivity implements InputManager.InputDeviceListener {
    InputManager im;
    TextView fpsView;
    long fpsFrames = 0, lastTick = 0;
    double fpsWindowMs = 0;
    long fpsWindowFrames = 0;
    volatile boolean fpsOn = true;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        pin(); immersive();
        fpsOn = getSharedPreferences("cfg", 0).getBoolean("fps_ui", true);
        if (fpsOn) setupFps();
        im = (InputManager) getSystemService(INPUT_SERVICE);
        if (im != null) im.registerInputDeviceListener(this, null);
        postHide();
    }

    android.view.WindowManager wm;
    View fpsRoot;

    /** 帧率叠加层（系统悬浮窗，才能盖在原生 surface 之上） */
    void setupFps() {
        wm = (android.view.WindowManager) getSystemService(WINDOW_SERVICE);
        try {
            fpsView = new TextView(this);
            fpsView.setTextColor(Color.WHITE);
            fpsView.setTextSize(11f);
            fpsView.setPadding(16, 8, 16, 8);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0x99000000);
            bg.setCornerRadius(14f);
            fpsView.setBackground(bg);
            fpsView.setText("-- fps");
        } catch (Throwable ignored) {}
        attachOverlay();

        try {
            getWindow().addOnFrameMetricsAvailableListener((w, metrics, drop) -> {
                long total = metrics.getMetric(FrameMetrics.TOTAL_DURATION);
                fpsWindowMs += total / 1_000_000.0;
                fpsWindowFrames++;
            }, new android.os.Handler(android.os.Looper.getMainLooper()));
        } catch (Throwable ignored) {}

        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            @Override public void doFrame(long ns) {
                tick();
                Choreographer.getInstance().postFrameCallback(this);
            }
        });
    }

    void attachOverlay() {
        try {
            if (fpsView == null) return;
            if (!android.provider.Settings.canDrawOverlays(this)) {
                android.util.Log.w("AC4", "无悬浮窗权限，帧率不可见");
                return;
            }
            android.view.WindowManager.LayoutParams lp = new android.view.WindowManager.LayoutParams(
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT,
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT,
                    android.os.Build.VERSION.SDK_INT >= 26
                            ? android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                            : android.view.WindowManager.LayoutParams.TYPE_PHONE,
                    android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    android.graphics.PixelFormat.TRANSLUCENT);
            lp.gravity = android.view.Gravity.TOP | android.view.Gravity.END;
            lp.x = 24; lp.y = 24;
            if (fpsRoot == null) fpsRoot = fpsView;
            wm.addView(fpsRoot, lp);
        } catch (Throwable t) {
            android.util.Log.w("AC4", "悬浮窗添加失败", t);
        }
    }

    void detachOverlay() {
        try { if (wm != null && fpsRoot != null) wm.removeView(fpsRoot); } catch (Throwable ignored) {}
    }

    @Override protected void onDestroy() {
        detachOverlay();
        super.onDestroy();
    }

    void tick() {
        long now = android.os.SystemClock.elapsedRealtime();
        if (lastTick == 0) { lastTick = now; fpsFrames = 0; return; }
        fpsFrames++;
        long dt = now - lastTick;
        if (dt >= 1000 && fpsView != null) {
            double fps = fpsFrames * 1000.0 / dt;
            String extra = "";
            if (fpsWindowFrames > 0) {
                double avg = fpsWindowMs / fpsWindowFrames;
                extra = "  |  " + String.format(java.util.Locale.US, "%.1f ms/frame", avg);
                fpsWindowMs = 0; fpsWindowFrames = 0;
            }
            fpsView.setText(String.format(java.util.Locale.US, "%.1f fps", fps) + extra);
            lastTick = now; fpsFrames = 0;
        }
    }

    void pin() {
        try {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.preferredRefreshRate = 60f;
            getWindow().setAttributes(lp);
            getWindow().getDecorView().setKeepScreenOn(true);
        } catch (Throwable ignored) {}
    }

    void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
              | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    static boolean padOn(InputManager im) {
        if (im == null) return false;
        for (int id : im.getInputDeviceIds()) {
            InputDevice d = im.getInputDevice(id);
            if (d == null || d.isVirtual()) continue;
            int s = d.getSources();
            if ((s & InputDevice.SOURCE_JOYSTICK) != 0) return true;
            if ((s & InputDevice.SOURCE_GAMEPAD) != 0) {
                try { if (d.getMotionRanges().size() > 0) return true; } catch (Throwable ignored) {}
            }
        }
        return false;
    }

    void apply() {
        boolean hide = padOn(im);
        walk(getWindow().getDecorView(), hide);
    }

    void walk(View v, boolean hide) {
        String cn = v.getClass().getName();
        if (cn.contains("BlackFlagTouch") || cn.contains("TouchOverlay") || cn.contains("Gamepad")) {
            v.setVisibility(hide ? View.GONE : View.VISIBLE);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), hide);
        }
    }

    void postHide() {
        View d = getWindow().getDecorView();
        for (int i = 1; i <= 10; i++) d.postDelayed(this::apply, i * 800L);
    }

    @Override public void onInputDeviceAdded(int id) { apply(); }
    @Override public void onInputDeviceRemoved(int id) { apply(); }
    @Override public void onInputDeviceChanged(int id) { apply(); }
}
