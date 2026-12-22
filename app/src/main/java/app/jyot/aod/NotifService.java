package app.jyot.aod;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Build;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Optional. Reads only which apps have notifications (their small icon) and the playing song's title. */
public class NotifService extends NotificationListenerService {
    static volatile List<Drawable> icons = new ArrayList<>();
    static volatile String song;
    static Runnable watch;

    static boolean allowed(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(new ComponentName(c, NotifService.class).flattenToString());
    }

    @Override public void onListenerConnected() { read(); }
    @Override public void onNotificationPosted(StatusBarNotification n) { read(); }
    @Override public void onNotificationRemoved(StatusBarNotification n) { read(); }
    @Override public void onListenerDisconnected() { icons = new ArrayList<>(); song = null; }

    @SuppressWarnings("deprecation")
    private void read() {
        List<Drawable> out = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        try {
            StatusBarNotification[] all = getActiveNotifications();
            if (all != null) for (StatusBarNotification s : all) {
                Notification n = s.getNotification();
                if (!s.isClearable() || getPackageName().equals(s.getPackageName()) || !seen.add(s.getPackageName())) continue;
                Drawable d = null;
                try {
                    if (Build.VERSION.SDK_INT >= 23) d = n.getSmallIcon() == null ? null : n.getSmallIcon().loadDrawable(this);
                    else d = createPackageContext(s.getPackageName(), 0).getResources().getDrawable(n.icon);
                } catch (Exception ignored) { }
                if (d != null) out.add(d.mutate());
            }
        } catch (RuntimeException ignored) { } // the system can drop the connection mid-call
        icons = out;
        song = playing();
        if (watch != null) watch.run();
    }

    private String playing() {
        try {
            MediaSessionManager m = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
            for (MediaController c : m.getActiveSessions(new ComponentName(this, NotifService.class))) {
                PlaybackState st = c.getPlaybackState();
                MediaMetadata md = c.getMetadata();
                if (st == null || md == null || st.getState() != PlaybackState.STATE_PLAYING) continue;
                String t = md.getString(MediaMetadata.METADATA_KEY_TITLE), a = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                if (t != null && !t.isEmpty()) return a == null || a.isEmpty() ? t : t + "  ·  " + a;
            }
        } catch (RuntimeException ignored) { }
        return null;
    }
}
