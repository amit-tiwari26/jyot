package app.jyot.aod;

import android.content.Context;
import android.content.SharedPreferences;

/** Every user setting, in one place. */
final class P {
    static SharedPreferences sp;

    static void init(Context c) { sp = c.getSharedPreferences("jyot", Context.MODE_PRIVATE); }

    static final String ON = "on", FACE = "face", COLOR = "color", SIZE = "size", POS = "pos",
            DATE = "date", BATT = "batt", SECONDS = "seconds",
            CLOCK = "clock24", NAGARI = "nagari", TEXT = "text", BRIGHT = "bright", AUTODIM = "autodim",
            TIMER = "timer", CHARGE_ONLY = "chargeOnly", NIGHT = "night", NIGHT_FROM = "nightFrom",
            NIGHT_TO = "nightTo", MIN_BATT = "minBatt", POCKET = "pocket", WAKE = "wake", POWER = "power",
            THEME = "theme", GLASS = "glass", OEM_DONE = "oemDone", BLOCKED = "blocked",
            SLOW_LOCK = "slowLock", S_MIN = "sessMin", S_DROP = "sessDrop", SEEN = "seen",
            ROUTE = "route", FAILS = "fails", FAILED_AT = "failedAt", DARK = "dark", DIM_AFTER = "dimAfter", BRIGHT_OPEN = "brightOpen", WELCOMED = "welcomed",
            NOTES = "notes", INTRO = "intro", D_FONT = "depthFont", D_SIZE = "depthSize", D_Y = "depthY", D_BACK = "depthBack", D_CLOCK = "depthClock", D_DOWN = "depthDown";

    static boolean b(String k, boolean d) { return sp.getBoolean(k, d); }
    static int i(String k, int d) { return sp.getInt(k, d); }
    static String s(String k, String d) { return sp.getString(k, d); }
    static void set(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    static void set(String k, int v) { sp.edit().putInt(k, v).apply(); }
    static void set(String k, String v) { sp.edit().putString(k, v).apply(); }

    /** Off by default where budget phones often have a guessed, not real, proximity sensor. */
    static boolean pocket() { return b(POCKET, !Setup.guessesProximity()); }

    static boolean on() { return b(ON, false); }
    /** After dimming, and before it. */
    static int bright() { return i(BRIGHT, 12); }
    static int brightOpen() { return i(BRIGHT_OPEN, 65); }

    /** Seconds until the clock dims, matching the choices on the Home screen. Negative means never. */
    static final int[] DIM = {0, 30, 300, 600, -1};
    static int dimAfter() { return DIM[Math.max(0, Math.min(DIM.length - 1, i(DIM_AFTER, 1)))]; }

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
