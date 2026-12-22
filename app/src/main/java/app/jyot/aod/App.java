package app.jyot.aod;

import android.app.Application;

public class App extends Application {
    /** Debug builds can pretend to be a phone that refuses to open apps while its screen is off. */
    static boolean simulateBlock() { return BuildConfig.DEBUG && P.b("simBlock", false); }
    static void log(String s) { if (BuildConfig.DEBUG) android.util.Log.i("JYOT", s); }

    @Override public void onCreate() {
        super.onCreate();
        P.init(this);
        Type.init(this);
    }
}
