package app.jyot.aod;

import android.content.Context;
import android.content.SharedPreferences;

/** Every user setting, in one place. */
final class P {
    static SharedPreferences sp;

    static void init(Context c) { sp = c.getSharedPreferences("jyot", Context.MODE_PRIVATE); }

    static final String ON = "on", FACE = "face", COLOR = "color", SIZE = "size", POS = "pos",
            DATE = "date", BATT = "batt", NOTIF = "notif", MUSIC = "music", SECONDS = "seconds",
            CLOCK = "clock24", NAGARI = "nagari", TEXT = "text", BRIGHT = "bright", AUTODIM = "autodim",
            TIMER = "timer", CHARGE_ONLY = "chargeOnly", NIGHT = "night", NIGHT_FROM = "nightFrom",
            NIGHT_TO = "nightTo", MIN_BATT = "minBatt", POCKET = "pocket", WAKE = "wake", POWER = "power",
            THEME = "theme", GLASS = "glass", OEM_DONE = "oemDone", BLOCKED = "blocked",
            SLOW_LOCK = "slowLock", S_MIN = "sessMin", S_DROP = "sessDrop", SEEN = "seen", WELCOMED = "welcomed";

    static boolean b(String k, boolean d) { return sp.getBoolean(k, d); }
    static int i(String k, int d) { return sp.getInt(k, d); }
    static String s(String k, String d) { return sp.getString(k, d); }
    static void set(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    static void set(String k, int v) { sp.edit().putInt(k, v).apply(); }
    static void set(String k, String v) { sp.edit().putString(k, v).apply(); }

    static boolean on() { return b(ON, false); }
    static int bright() { return i(BRIGHT, 12); }

    /** True while the quiet hours the user picked are running. Handles ranges that cross midnight. */
    static boolean inNight(int minuteOfDay) {
        if (!b(NIGHT, false)) return false;
        return inRange(minuteOfDay, i(NIGHT_FROM, 23 * 60 + 30), i(NIGHT_TO, 6 * 60));
    }

    static boolean inRange(int m, int from, int to) {
        if (from == to) return false;
        return from < to ? m >= from && m < to : m >= from || m < to;
    }
}
