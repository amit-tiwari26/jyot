package app.jyot.aod;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.format.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Everything a clock face may show at one instant, plus the user's style. */
final class Moment {
    Calendar cal;
    int h, m, s, batt;
    boolean charging, h24, nagari, seconds;
    String hh, mm, ss, date, dateHi, song, text;
    List<Drawable> icons = new ArrayList<>();
    int a, b; // accent pair
    boolean showDate, showBatt;

    static Moment now(Context c, boolean sample) {
        Calendar k = Calendar.getInstance();
        return at(c, k, sample);
    }

    static Moment at(Context c, Calendar k, boolean sample) {
        Moment t = new Moment();
        t.cal = k;
        t.h = k.get(Calendar.HOUR_OF_DAY); t.m = k.get(Calendar.MINUTE); t.s = k.get(Calendar.SECOND);
        int mode = P.i(P.CLOCK, 0);
        t.h24 = mode == 2 || mode == 0 && DateFormat.is24HourFormat(c);
        t.nagari = P.b(P.NAGARI, false);
        t.seconds = P.b(P.SECONDS, false);
        int hr = t.h24 ? t.h : t.h % 12 == 0 ? 12 : t.h % 12;
        t.hh = t.d(two(hr)); t.mm = t.d(two(t.m)); t.ss = t.d(two(t.s));
        Date d = k.getTime();
        t.date = new SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH).format(d);
        t.dateHi = Words.nagari(new SimpleDateFormat("EEEE, d MMMM", new Locale("hi", "IN")).format(d));
        int[] b = AodService.battery(c);
        t.batt = b[0]; t.charging = b[1] == 1;
        t.showDate = P.b(P.DATE, true); t.showBatt = P.b(P.BATT, true);
        t.text = P.s(P.TEXT, "");
        int[] pair = Faces.COLORS[Math.max(0, Math.min(Faces.COLORS.length - 1, P.i(P.COLOR, 0)))];
        t.a = pair[0]; t.b = pair[1];
        if (!sample) {
            if (P.b(P.NOTIF, true)) t.icons = NotifService.icons;
            if (P.b(P.MUSIC, true)) t.song = NotifService.song;
        }
        return t;
    }

    static String two(int n) { return n < 10 ? "0" + n : String.valueOf(n); }
    String d(String s) { return nagari ? Words.nagari(s) : s; }

    /** 0 new moon, 0.5 full moon. Mean synodic month from the new moon of 6 Jan 2000, 18:14 UTC. */
    static double moon(long ms) {
        double days = (ms - 947182440000L) / 86400000.0;
        double p = days / 29.530588853 % 1;
        return p < 0 ? p + 1 : p;
    }
}
