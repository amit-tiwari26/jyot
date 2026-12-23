package app.jyot.aod;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.service.dreams.DreamService;

/** Jyot as the phone's screen saver: Android itself opens it, over the lock screen, while charging or docked. */
public class Saver extends DreamService {
    private FaceView face;
    private final BroadcastReceiver tick = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { face.refresh(); } };

    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setScreenBright(false);
        face = new FaceView(this);
        face.live = true;
        setContentView(face);
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(tick, f);
    }

    @Override public void onDetachedFromWindow() {
        try { unregisterReceiver(tick); } catch (IllegalArgumentException ignored) { }
        super.onDetachedFromWindow();
    }
}
