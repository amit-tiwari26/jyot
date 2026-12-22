package app.jyot.aod;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The permissions a phone needs before the clock can appear, including each maker's hidden switches. */
final class Setup {
    static final class Step {
        final String title, why;
        final boolean done, needed;
        final Runnable go;
        Step(String title, String why, boolean done, boolean needed, Runnable go) { this.title = title; this.why = why; this.done = done; this.needed = needed; this.go = go; }
    }

    static List<Step> steps(Activity a) {
        List<Step> l = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 23)
            l.add(new Step("Display over other apps", Build.VERSION.SDK_INT >= 33
                    ? "Lets the clock open when the screen turns off. If the switch is greyed out: open App info, tap ⋮ at the top, then Allow restricted settings."
                    : "Lets the clock open when the screen turns off.",
                    AodService.canOverlay(a), true, () -> open(a, new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg(a)), new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))));
        if (Build.VERSION.SDK_INT >= 33)
            l.add(new Step("Notifications", "Keeps Jyot running, and gives it a second way to show the clock.", notifs(a), true, () -> {
                if (P.b("askedNotif", false)) open(a, new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName()));
                else { P.set("askedNotif", true); a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1); }
            }));
        if (Build.VERSION.SDK_INT >= 23)
            l.add(new Step("Run without battery limits", "Stops the phone from closing Jyot overnight.", unlimited(a), true, () -> battery(a)));
        String[] m = maker();
        if (m != null) l.add(new Step(m[0], m[1], P.b(P.OEM_DONE, false), false, () -> { P.set(P.OEM_DONE, true); maker(a); }));
        return l;
    }

    static boolean ready(Activity a) {
        for (Step s : steps(a)) if (s.needed && !s.done) return false;
        return true;
    }

    static boolean notifs(Context c) {
        return Build.VERSION.SDK_INT < 24 || ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).areNotificationsEnabled();
    }

    static boolean unlimited(Context c) {
        return Build.VERSION.SDK_INT < 23 || ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(c.getPackageName());
    }

    @SuppressLint("BatteryLife")
    private static void battery(Activity a) {
        open(a, new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg(a)), new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
    }

    static Uri pkg(Context c) { return Uri.parse("package:" + c.getPackageName()); }

    private static String brand() { return (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(Locale.ROOT); }
    private static boolean is(String... n) { String b = brand(); for (String s : n) if (b.contains(s)) return true; return false; }

    /** {title, instructions} for makers that add their own switches, otherwise null. */
    static String[] maker() {
        if (is("xiaomi", "redmi", "poco")) return new String[]{"Xiaomi, Redmi and POCO switches", "Under Other permissions, allow \"Show on Lock screen\" and \"Display pop-up windows while running in the background\". Also turn on Autostart."};
        if (is("vivo", "iqoo")) return new String[]{"vivo and iQOO switches", "In Permissions, allow \"Display on lock screen\", \"Background pop-ups\" and Autostart."};
        if (is("oppo", "realme", "oneplus")) return new String[]{"OPPO, realme and OnePlus switches", "In App info, turn on Auto launch. Under Battery usage, allow background activity."};
        if (is("tecno", "infinix", "itel")) return new String[]{"Tecno, Infinix and itel switches", "Turn on Auto-start for Jyot in Phone Master, and allow it to run in the background."};
        if (is("samsung")) return new String[]{"Samsung sleeping apps", "Under Battery, Background usage limits, add Jyot to \"Never auto sleeping apps\"."};
        if (is("huawei", "honor")) return new String[]{"Huawei and HONOR switches", "In App launch, manage Jyot manually and allow all three options."};
        if (is("asus", "lava", "micromax", "lenovo", "meizu", "nubia", "zte")) return new String[]{"Auto-start", "If your phone has an Auto-start list, turn Jyot on in it."};
        return null;
    }

    private static Intent comp(String p, String c) { return new Intent().setComponent(new ComponentName(p, c)); }

    private static void maker(Activity a) {
        Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg(a));
        if (is("xiaomi", "redmi", "poco"))
            open(a, new Intent("miui.intent.action.APP_PERM_EDITOR").setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity").putExtra("extra_pkgname", a.getPackageName()),
                    new Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", a.getPackageName()), info);
        else if (is("vivo", "iqoo"))
            open(a, comp("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity").setAction("secure.intent.action.softPermissionDetail").putExtra("packagename", a.getPackageName()),
                    comp("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"), info);
        else if (is("tecno", "infinix", "itel"))
            open(a, comp("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"), info);
        else if (is("huawei", "honor"))
            open(a, comp("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                    comp("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"), info);
        else open(a, info);
    }

    /** Tries each screen in turn; makers move and lock these between versions. */
    static void open(Activity a, Intent... tries) {
        for (Intent i : tries) try { a.startActivity(i); return; } catch (RuntimeException ignored) { }
        try { a.startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (RuntimeException ignored) { }
    }
}
