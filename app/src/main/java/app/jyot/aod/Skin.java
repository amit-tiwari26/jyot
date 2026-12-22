package app.jyot.aod;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.PowerManager;

/** The app's own colours (not the clock's) and how much glass this phone can afford. */
final class Skin {
    final String name;
    final int base, ink, accent, onAccent;
    final int[] pools;
    final boolean light;

    Skin(String name, boolean light, int base, int ink, int accent, int onAccent, int... pools) {
        this.name = name; this.light = light; this.base = base; this.ink = ink; this.accent = accent; this.onAccent = onAccent; this.pools = pools;
    }

    static final Skin[] ALL = {
            new Skin("Diya", false, 0xFF2A0E1D, 0xFFFFF3E6, 0xFFFFB13D, 0xFF3A1206, 0xFFE8641E, 0xFFB3203A, 0xFF6A1650, 0xFF0F5E63, 0xFFF29A2E),
            new Skin("Monsoon", false, 0xFF052B2C, 0xFFEFFBF3, 0xFFCDEB5A, 0xFF10300F, 0xFF12867C, 0xFF0B4F7A, 0xFF5E9B3A, 0xFF083B52, 0xFF3FC2A0),
            new Skin("Neel", false, 0xFF0D1244, 0xFFF0F3FF, 0xFFFFC75A, 0xFF2B1B00, 0xFF2D49D8, 0xFF5C8DF5, 0xFF1A1F78, 0xFF7A3FC4, 0xFF1C7FC9),
            new Skin("Gulaal", false, 0xFF3D0A2E, 0xFFFFF0F6, 0xFFFF9CC4, 0xFF43001F, 0xFFE0287A, 0xFFF0713F, 0xFF7A1C8F, 0xFF4A1277, 0xFFFF5E8E),
            new Skin("Chandni", true, 0xFFD5E0E6, 0xFF13242E, 0xFF0F6C8C, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF9CC7DE, 0xFFF3D3B8, 0xFFB9CFE8, 0xFFE9F3F5),
            new Skin("Kulfi", true, 0xFFF4DEBB, 0xFF33190E, 0xFFB83A24, 0xFFFFFFFF, 0xFFFFC4B0, 0xFFBEE0BC, 0xFFFFE08A, 0xFFF7A8A0, 0xFFFFF3DC),
            new Skin("Slate", false, 0xFF1B1F24, 0xFFF1F3F5, 0xFFE4E8EC, 0xFF15181B, 0xFF3C454F, 0xFF56616C, 0xFF262C33, 0xFF46505A, 0xFF6C7883),
    };

    static Skin s = ALL[0];
    static int tier; // 0 lite, 1 balanced, 2 full
    static void load(Context c) {
        s = ALL[Math.max(0, Math.min(ALL.length - 1, P.i(P.THEME, 0)))];
        int g = P.i(P.GLASS, 0);
        tier = g == 0 ? auto(c) : g - 1;
        if (tier == 2 && Build.VERSION.SDK_INT < 31) tier = 1;
    }

    /** Entry-level phones get still glass, mid-range ones moving glass, strong ones true refraction. */
    static int auto(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        double gb = mi.totalMem / 1e9;
        if (am.isLowRamDevice() || gb < 2.6 || pm.isPowerSaveMode()) return 0;
        return Build.VERSION.SDK_INT >= 33 && gb > 5.2 ? 2 : 1;
    }

    static int ink(float a) { return Pen.alpha(s.ink, a); }
}
