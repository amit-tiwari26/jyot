package app.jyot.aod;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    static final String CHECK = "app.jyot.aod.CHECK";

    @Override public void onReceive(Context c, Intent i) {
        String a = i == null ? null : i.getAction();
        if (CHECK.equals(a)) { if (P.on() && !AodService.alive) { App.note("restarted after the phone closed it"); AodService.sync(c); } }
        else if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)
                || "android.intent.action.QUICKBOOT_POWERON".equals(a)) AodService.sync(c);
    }
}
