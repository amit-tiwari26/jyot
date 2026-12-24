package app.jyot.aod;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/** The always-on clock itself: a black window above the lock screen at very low brightness. */
public class AodActivity extends Activity implements SensorEventListener {
    static final String PREVIEW = "preview";
    static AodActivity current;

    boolean preview, lit;
    /** True once the clock was really in front with the screen on, not merely created. */
    boolean seen;
    /** Whether a lock screen was underneath when the clock opened. */
    boolean overLock;
    private FaceView face;
    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager pm;
    private PowerManager.WakeLock pocket, awake;
    private float lux = -1;
    private GestureDetector taps;
    private SensorManager sensors;
    private float lightFactor = 1f;
    /** 0 while freshly opened and clear, 1 once dimmed. */
    private float dim;
    private ValueAnimator dimming;
    private long startAt;
    private int startBatt;
    private boolean plugged, stopped;

    @SuppressWarnings("deprecation")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        current = this;
        preview = getIntent().getBooleanExtra(PREVIEW, false);
        pm = (PowerManager) getSystemService(POWER_SERVICE);
        sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (App.simulateHidden() && Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(false); w.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED); }
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.buttonBrightness = 0f;
        lp.preferredRefreshRate = 60f; // no reason to run a clock at 90 or 120 Hz
        w.setAttributes(lp);
        overridePendingTransition(0, 0);

        face = new FaceView(this);
        face.live = true;
        setContentView(face);
        hideBars();

        taps = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent e) { if (preview || P.i(P.WAKE, 0) == 1) exit(); return true; }
            @Override public boolean onDoubleTap(MotionEvent e) { exit(); return true; }
            @Override public boolean onFling(MotionEvent a, MotionEvent e, float vx, float vy) {
                if (vy < -600 && Math.abs(vy) > Math.abs(vx)) { exit(); return true; }
                return false;
            }
        });
        face.setOnTouchListener((v, e) -> taps.onTouchEvent(e));

        face.setAlpha(0f);
        face.animate().alpha(1f).setDuration(420).start();
        begin();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        preview = i.getBooleanExtra(PREVIEW, false);
        begin();
    }

    /** Really on the screen, as opposed to created and stopped. */
    boolean up() { return !stopped && pm.isInteractive(); }

    /** Several makers time the screen out over the lock screen although the window asks them not to. This asks twice. */
    @SuppressWarnings("deprecation")
    private void awake(boolean on) {
        if (preview) return;
        try {
            if (on) {
                if (awake == null) { awake = pm.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK, "jyot:clock"); awake.setReferenceCounted(false); }
                awake.acquire(12 * 3600_000L);
            } else if (awake != null && awake.isHeld()) awake.release();
        } catch (RuntimeException e) { android.util.Log.w("Jyot", "no screen lock", e); }
    }

    private void begin() {
        overLock = ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked();
        App.log("clock shown preview=" + preview + " locked=" + overLock);
        lit = true;
        awake(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        startAt = SystemClock.elapsedRealtime();
        int[] bt = AodService.battery(this);
        startBatt = bt[0];
        plugged = bt[1] == 1;
        h.removeCallbacksAndMessages(null);
        if (dimming != null) dimming.cancel();
        int after = P.dimAfter();
        dim = after == 0 ? 1 : 0;
        bright();
        if (after > 0) h.postDelayed(this::fade, after * 1000L);
        int timer = P.i(P.TIMER, 0);
        if (!preview && timer > 0) h.postDelayed(() -> { P.set(P.DARK, true); sleep(); }, timer * 60_000L);
        AodService.clearShow(this);
        arrived();
    }

    /** A gentle curve: the lower half of the slider covers only the darkest levels. */
    static float level(int percent) { float x = percent / 100f; return Math.max(0.01f, x * x * 0.7f + 0.01f); }

    private void fade() {
        dimming = ValueAnimator.ofFloat(0, 1).setDuration(1600);
        dimming.addUpdateListener(v -> { dim = (float) v.getAnimatedValue(); if (lit) bright(); });
        dimming.start();
    }

    private void bright() {
        float want = level(P.brightOpen()) + (level(P.bright()) - level(P.brightOpen())) * dim;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = lit ? Math.max(0.01f, Math.min(1f, want * lightFactor)) : 0.01f;
        getWindow().setAttributes(lp);
    }

    @SuppressWarnings("deprecation")
    private void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else face.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) { hideBars(); arrived(); } }

    /** The window gains focus only when nothing, such as the lock screen, is in front of it. */
    private void arrived() {
        if (preview || current != this || !hasWindowFocus()) return;
        if (!pm.isInteractive()) { h.postDelayed(this::arrived, 250); return; } // the screen is still turning on
        seen = true;
        AodService.arrived();
        if (P.b(P.BLOCKED, false)) P.set(P.BLOCKED, false);
        if (!P.b(P.SEEN, false)) P.set(P.SEEN, true);
    }

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            face.refresh();
            if (preview) return;
            int[] b = AodService.battery(c);
            if ((b[1] == 1) != plugged) { record(); plugged = b[1] == 1; startBatt = b[0]; startAt = SystemClock.elapsedRealtime(); }
            if (lit && !AodService.shouldShow(c)) sleep();
        }
    };

    @Override protected void onStart() {
        super.onStart();
        stopped = false;
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(tick, f);
        Sensor l = sensors == null ? null : sensors.getDefaultSensor(Sensor.TYPE_LIGHT);
        if (l != null) sensors.registerListener(this, l, SensorManager.SENSOR_DELAY_NORMAL);
        face.refresh();
        if (lit) awake(true);
        if (!preview && P.pocket()) h.postDelayed(this::armPocket, 900);
    }

    /**
     * Lets the phone cut the backlight completely while something covers the proximity sensor. Only once that sensor
     * has said "clear", because on some phones it is a guess that can be stuck on "covered" and would black out the clock.
     */
    private void armPocket() {
        Sensor s = sensors == null ? null : sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if (stopped || s == null || !pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return;
        sensors.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
    }

    private void near(boolean covered) {
        if (stopped || preview) return;
        if (!covered) {
            h.removeCallbacks(doubt);
            if (pocket != null) return;
            pocket = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "jyot:pocket");
            pocket.setReferenceCounted(false);
            pocket.acquire(12 * 3600_000L);
        } else if (pocket != null) h.postDelayed(doubt, 2500);
    }

    /** "Covered" while light still reaches the front of the phone: the sensor is wrong, so stop trusting it. */
    private final Runnable doubt = () -> {
        if (stopped || pocket == null || lux < 12) return;
        App.note("proximity sensor is unreliable, no longer used");
        P.set(P.POCKET, false);
        if (pocket.isHeld()) pocket.release();
        pocket = null;
    };

    @Override protected void onStop() {
        super.onStop();
        stopped = true;
        try { unregisterReceiver(tick); } catch (IllegalArgumentException ignored) { }
        if (sensors != null) sensors.unregisterListener(this);
        h.removeCallbacks(doubt);
        if (pocket != null) { if (pocket.isHeld()) pocket.release(); pocket = null; }
        awake(false);
        // A call, an alarm or the camera has taken over. A brief stop while the screen is still
        // turning on is normal on some phones, so only leave if it lasts.
        h.postDelayed(() -> { if (stopped && pm.isInteractive()) leave(); }, 700);
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor.TYPE_PROXIMITY) { near(e.values[0] < Math.min(5f, e.sensor.getMaximumRange())); return; }
        lux = e.values[0];
        if (!P.b(P.AUTODIM, true)) return;
        float want = lux < 2 ? 0.45f : lux < 15 ? 0.75f : lux < 200 ? 1f : lux < 1500 ? 2f : 4f;
        if (want == lightFactor) return;
        lightFactor = want;
        if (lit) bright();
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }

    /** Timer, low battery or quiet hours: go dark and let the phone's normal timeout cut the screen. */
    private void sleep() {
        if (!lit) return;
        App.log("clock sleeps");
        lit = false;
        awake(false);
        face.animate().alpha(0f).setDuration(500).start();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        bright();
    }

    /** User asked for the phone back: finish, which reveals the lock screen underneath. */
    private void exit() {
        if (!lit && !preview) { // touched while dark: relight rather than jump to the lock screen
            face.animate().alpha(1f).setDuration(200).start();
            begin();
            return;
        }
        leave();
    }

    @SuppressWarnings("deprecation")
    void leave() {
        if (current == this) current = null;
        if (isFinishing()) return;
        App.log("clock leaves");
        if (!preview) record();
        if (dimming != null) dimming.cancel();
        h.removeCallbacksAndMessages(null);
        awake(false);
        finish();
        overridePendingTransition(0, 0);
    }

    /** Adds this stretch to the measured battery cost. Charging time says nothing, so it is skipped. */
    private void record() {
        int min = (int) ((SystemClock.elapsedRealtime() - startAt) / 60_000);
        if (plugged || min < 5) return;
        int drop = Math.max(0, startBatt - AodService.battery(this)[0]);
        int m = P.i(P.S_MIN, 0), d = P.i(P.S_DROP, 0);
        if (m > 3000) { m /= 2; d /= 2; } // keep the average recent
        P.set(P.S_MIN, m + min);
        P.set(P.S_DROP, d + drop);
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { exit(); }

    @Override protected void onDestroy() {
        if (current == this) current = null;
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
