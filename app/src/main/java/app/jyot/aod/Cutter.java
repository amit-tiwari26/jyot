package app.jyot.aod;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import com.google.android.gms.common.moduleinstall.InstallStatusListener;
import com.google.android.gms.common.moduleinstall.ModuleInstall;
import com.google.android.gms.common.moduleinstall.ModuleInstallClient;
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest;
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState;
import com.google.mlkit.common.MlKit;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;

/**
 * Finds the subject of a photo with the model in Google Play services. The photo never leaves the phone:
 * Play services fetches the model once, and Jyot itself still has no internet permission.
 */
@TargetApi(24)
final class Cutter {
    interface Done { void result(Bitmap cut, float share, String problem); }
    interface Busy { void say(String s); }

    private static boolean ready;
    private final Context c;
    private SubjectSegmenter seg;
    private ModuleInstallClient mods;
    private InstallStatusListener ear;
    private boolean closed, ran;

    Cutter(Context c) { this.c = c.getApplicationContext(); }

    static boolean possible() { return Build.VERSION.SDK_INT >= 24; }

    void run(Bitmap src, Busy busy, Done done) {
        try {
            if (!ready) { MlKit.initialize(c); ready = true; }
            if (seg == null) seg = SubjectSegmentation.getClient(new SubjectSegmenterOptions.Builder().enableForegroundConfidenceMask().build());
            mods = ModuleInstall.getClient(c);
            ran = false;
            mods.areModulesAvailable(seg).addOnSuccessListener(r -> {
                if (closed) return;
                if (r.areModulesAvailable()) { cut(src, busy, done); return; }
                busy.say("Google Play services is fetching the cutout tool. This happens once.");
                ear = u -> {
                    if (closed) return;
                    if (u.getInstallState() == InstallState.STATE_COMPLETED) { quiet(); cut(src, busy, done); }
                    else if (u.getInstallState() == InstallState.STATE_FAILED || u.getInstallState() == InstallState.STATE_CANCELED) { quiet(); done.result(null, 0, "The cutout tool could not be fetched. Check your internet and try again, or paint the subject yourself."); }
                };
                mods.installModules(ModuleInstallRequest.newBuilder().addApi(seg).setListener(ear).build())
                        .addOnSuccessListener(x -> { if (x.areModulesAlreadyInstalled()) { quiet(); cut(src, busy, done); } })
                        .addOnFailureListener(e -> { quiet(); fail(e, done); });
            }).addOnFailureListener(e -> fail(e, done));
        } catch (RuntimeException | LinkageError e) { fail(e, done); }
    }

    private void cut(Bitmap src, Busy busy, Done done) {
        if (closed || ran) return;
        ran = true;
        busy.say("Finding the subject…");
        seg.process(InputImage.fromBitmap(src, 0)).addOnSuccessListener(r -> new Thread(() -> {
            float[] share = {0};
            Bitmap b = null;
            try { if (r.getForegroundConfidenceMask() != null) b = Depth.cutOut(src, r.getForegroundConfidenceMask(), share); }
            catch (RuntimeException | OutOfMemoryError e) { android.util.Log.w("Jyot", "cutout failed", e); }
            Bitmap k = b;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> { if (!closed) done.result(k, share[0], k == null ? "The subject could not be found. Paint it yourself with Add." : null); });
        }).start()).addOnFailureListener(e -> fail(e, done));
    }

    private void fail(Throwable e, Done done) {
        android.util.Log.w("Jyot", "cutout unavailable", e);
        if (!closed) done.result(null, 0, "Automatic cutout is not available on this phone. Paint the subject yourself with Add.");
    }

    private void quiet() { if (ear != null) { mods.unregisterListener(ear); ear = null; } }

    void close() {
        closed = true;
        quiet();
        if (seg != null) seg.close();
    }
}
