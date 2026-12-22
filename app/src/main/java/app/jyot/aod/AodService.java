package app.jyot.aod;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.Calendar;

/**
 * Stays alive while always-on is enabled and opens the clock each time the screen goes off.
 *
 * Three routes are used because phone makers block different ones:
 *   1. startActivity(), allowed in the background by the "display over other apps" permission;
 *   2. a full-screen notification, the route alarm apps use;
 *   3. lighting the screen first and opening the clock then, for phones that refuse while it is off.
 * The third is remembered when it works. If none does, the block is recorded so the app can tell the user how to fix it.
 */
public class AodService extends Service {
    static final int ID_KEEP = 1, ID_SHOW = 2;
    private static final String CH_KEEP = "keep", CH_SHOW = "show";
    /** Longest wait for the phone's own lock to engage. */
    private static final long LOCK_WAIT = 35_000;

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager pm;
    private KeyguardManager km;
    private PowerManager.WakeLock cpu;
    private long offAt;
    /** True while we light the screen ourselves, so that is not mistaken for the user waking the phone. */
    private boolean lighting;

    static void sync(Context c) {
        Intent i = new Intent(c, AodService.class);
        try {
            if (!P.on()) c.stopService(i);
            else if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (RuntimeException e) {
            // Android refused a background start; opening the app starts the service again.
            android.util.Log.w("Jyot", "service start refused", e);
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        pm = (PowerManager) getSystemService(POWER_SERVICE);
        km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        cpu = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "jyot:launch");
        cpu.setReferenceCounted(false);
        channels();
        foreground();
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        f.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY - 1);
        registerReceiver(rx, f);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        foreground();
        if (!P.on()) { stopSelf(); return START_NOT_STICKY; }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        try { unregisterReceiver(rx); } catch (IllegalArgumentException ignored) { }
        if (cpu.isHeld()) cpu.release();
        super.onDestroy();
    }

    private void channels() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel k = new NotificationChannel(CH_KEEP, "Always-on is running", NotificationManager.IMPORTANCE_MIN);
        k.setShowBadge(false);
        NotificationChannel s = new NotificationChannel(CH_SHOW, "Show the clock", NotificationManager.IMPORTANCE_HIGH);
        s.setSound(null, null);
        s.enableVibration(false);
        s.setShowBadge(false);
        nm.createNotificationChannel(k);
        nm.createNotificationChannel(s);
    }

    @SuppressWarnings("deprecation")
    private Notification.Builder builder(String ch) {
        return Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch)
                : new Notification.Builder(this).setPriority(CH_KEEP.equals(ch) ? Notification.PRIORITY_MIN : Notification.PRIORITY_MAX);
    }

    static int immutable() { return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0; }

    private void foreground() {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), immutable());
        Notification n = builder(CH_KEEP).setSmallIcon(R.drawable.ic_flame).setContentTitle("Always-on is running")
                .setContentText("Your clock appears when the screen turns off").setContentIntent(open)
                .setOngoing(true).setShowWhen(false).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID_KEEP, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(ID_KEEP, n);
    }

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) screenOff();
            else if (Intent.ACTION_USER_PRESENT.equals(a)) {
                AodActivity v = AodActivity.current;
                // With no lock screen set, Android sends this every time the screen lights, including for us.
                if (v != null && !v.preview && v.overLock) v.leave();
            } else if (AodActivity.current == null && !lighting) cancelLaunch(); // the user woke the phone first
        }
    };

    private void cancelLaunch() {
        h.removeCallbacksAndMessages(null);
        clearShow();
        if (cpu.isHeld()) cpu.release();
    }

    private void screenOff() {
        App.log("screen off");
        AodActivity v = AodActivity.current;
        if (v != null) {
            boolean wasLit = v.lit && !v.preview;
            v.leave();
            // Power pressed on top of the clock: behave like a real always-on display and open the
            // lock screen, unless the user prefers that press to switch the screen fully off.
            if (wasLit && P.i(P.POWER, 0) == 0) {
                cpu.acquire(3000); // or the processor may sleep before the wake below runs
                h.postDelayed(this::wake, 120);
            }
            return;
        }
        if (lighting) return; // the check that follows lighting decides
        if (!shouldShow(this)) { App.log("not now: a rule says no"); return; }
        cancelLaunch();
        offAt = SystemClock.elapsedRealtime();
        cpu.acquire(LOCK_WAIT + 10_000);
        h.postDelayed(waitForLock, 150);
    }

    /**
     * Turning the screen on again before the phone has locked itself would cancel that lock and
     * leave the phone open behind the clock. So a phone with a PIN is always allowed to lock first.
     */
    private final Runnable waitForLock = new Runnable() {
        @Override public void run() {
            App.log("check interactive=" + pm.isInteractive() + " secure=" + secure() + " locked=" + km.isKeyguardLocked());
            if (pm.isInteractive()) { cancelLaunch(); return; }
            if (secure() && !km.isKeyguardLocked()) {
                if (SystemClock.elapsedRealtime() - offAt > LOCK_WAIT) {
                    App.log("gave up waiting for lock");
                    P.set(P.SLOW_LOCK, true);
                    cancelLaunch();
                } else h.postDelayed(this, 200);
                return;
            }
            P.set(P.SLOW_LOCK, false);
            launch();
        }
    };

    private boolean secure() { return Build.VERSION.SDK_INT >= 23 ? km.isDeviceSecure() : km.isKeyguardSecure(); }

    static boolean canOverlay(Context c) { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c); }

    static boolean canFullScreen(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled()) return false;
        return Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent();
    }

    static Intent aod(Context c) {
        return new Intent(c, AodActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_NO_USER_ACTION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
    }

    private void launch() {
        App.log("launching");
        if (P.b(P.WAKE_FIRST, false)) { wakeThenOpen(); return; }
        if (canOverlay(this)) {
            direct();
            h.postDelayed(() -> { if (missing()) { fullScreen(); verdict(); } else done(); }, 1800);
        } else {
            fullScreen();
            verdict();
        }
    }

    private void direct() {
        if (App.simulateBlock() && !pm.isInteractive()) return;
        try { startActivity(aod(this)); } catch (RuntimeException e) { android.util.Log.w("Jyot", "direct launch failed", e); }
    }

    /** Nothing on screen, whether the clock never opened or opened behind a dark screen. */
    private boolean missing() {
        AodActivity v = AodActivity.current;
        return !pm.isInteractive() && (v == null || v.lit);
    }

    private void verdict() {
        h.postDelayed(() -> {
            if (!missing()) done();
            // After one failure this route rests until the user changes a setting, so a phone
            // that blocks everything does not light up for nothing at every lock.
            else if (P.b(P.WAKE_FAILED, false)) { App.log("blocked"); P.set(P.BLOCKED, true); done(); }
            else wakeThenOpen();
        }, 1800);
    }

    @SuppressWarnings("deprecation")
    private void wakeThenOpen() {
        App.log("lighting the screen first");
        clearShow();
        lighting = true;
        try {
            pm.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "jyot:open").acquire(2500);
        } catch (RuntimeException e) { android.util.Log.w("Jyot", "wake failed", e); }
        h.postDelayed(() -> { if (AodActivity.current == null) direct(); }, 250);
        h.postDelayed(() -> {
            lighting = false;
            boolean ok = AodActivity.current != null;
            App.log("after lighting: " + (ok ? "clock is up" : "blocked"));
            P.set(P.WAKE_FIRST, ok);
            P.set(P.WAKE_FAILED, !ok);
            P.set(P.BLOCKED, !ok);
            done();
        }, 2200);
    }

    private void done() {
        clearShow();
        if (cpu.isHeld()) cpu.release();
    }

    private void fullScreen() {
        App.log("full-screen route");
        if (!canFullScreen(this) || App.simulateBlock()) return;
        PendingIntent pi = PendingIntent.getActivity(this, 1, aod(this), immutable() | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = builder(CH_SHOW).setSmallIcon(R.drawable.ic_flame).setContentTitle("Always-on clock")
                .setCategory(Notification.CATEGORY_ALARM).setFullScreenIntent(pi, true).setAutoCancel(true).build();
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(ID_SHOW, n);
    }

    private void clearShow() { clearShow(this); }
    static void clearShow(Context c) { ((NotificationManager) c.getSystemService(NOTIFICATION_SERVICE)).cancel(ID_SHOW); }

    @SuppressWarnings("deprecation")
    private void wake() {
        App.log("wake to lock screen");
        try {
            pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "jyot:wake").acquire(800);
        } catch (RuntimeException e) { android.util.Log.w("Jyot", "wake failed", e); }
    }

    /** All the reasons not to light the screen right now. Also re-checked every minute while it is lit. */
    static boolean shouldShow(Context c) {
        if (!P.on()) return false;
        AudioManager am = (AudioManager) c.getSystemService(AUDIO_SERVICE);
        if (am != null && am.getMode() != AudioManager.MODE_NORMAL) return false; // ringing or in a call
        Calendar n = Calendar.getInstance();
        if (P.inNight(n.get(Calendar.HOUR_OF_DAY) * 60 + n.get(Calendar.MINUTE))) return false;
        int[] b = battery(c);
        if (b[1] == 1) return true;
        return !P.b(P.CHARGE_ONLY, false) && b[0] > P.i(P.MIN_BATT, 15);
    }

    /** {percent, plugged in ? 1 : 0} */
    static int[] battery(Context c) {
        Intent i = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return new int[]{100, 0};
        int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 100), s = Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
        return new int[]{Math.round(l * 100f / s), i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 ? 1 : 0};
    }
}
