package app.jyot.aod;

import android.app.Application;

public class App extends Application {
    static void log(String s) { if (BuildConfig.DEBUG) android.util.Log.i("JYOT", s); }

    @Override public void onCreate() {
        super.onCreate();
        P.init(this);
        Type.init(this);
    }
}
