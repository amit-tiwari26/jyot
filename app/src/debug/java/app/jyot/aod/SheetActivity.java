package app.jyot.aod;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;

/** Debug builds only: renders every clock face to PNG files for checking. Extras: h, m, w, ht, color, nagari. */
public class SheetActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int w = getIntent().getIntExtra("w", 360), h = getIntent().getIntExtra("ht", 780), n = Faces.ALL.length, cols = getIntent().getIntExtra("cols", 8);
        String name = getIntent().getStringExtra("name");
        Calendar k = Calendar.getInstance();
        k.set(2026, Calendar.DECEMBER, 22, getIntent().getIntExtra("h", 10), getIntent().getIntExtra("m", 45), 32);
        boolean nag = P.b(P.NAGARI, false);
        P.set(P.NAGARI, getIntent().getBooleanExtra("nagari", false));
        Bitmap all = Bitmap.createBitmap(cols * (w + 10), (n + cols - 1) / cols * (h + 10), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(all);
        c.drawColor(Color.DKGRAY);
        for (int i = 0; i < n; i++) {
            FaceView f = new FaceView(this);
            f.fixed = Faces.ALL[i].id;
            f.at = Moment.at(this, k, true);
            int[] p = Faces.COLORS[getIntent().getIntExtra("color", -1) < 0 ? i % Faces.COLORS.length : getIntent().getIntExtra("color", 0)];
            f.at.a = p[0]; f.at.b = p[1];
            f.at.batt = getIntent().getIntExtra("batt", 72); f.at.charging = false;
            f.at.song = i == 0 ? "Sample song title  ·  Sample artist name" : null;
            f.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            f.layout(0, 0, w, h);
            c.save();
            c.translate(i % cols * (w + 10), i / cols * (h + 10));
            c.clipRect(0, 0, w, h);
            f.draw(c);
            c.restore();
        }
        String file = name == null ? "sheet" : name;
        Bitmap icon = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888);
        Canvas q = new Canvas(icon);
        android.graphics.Path round = new android.graphics.Path();
        round.addRoundRect(new android.graphics.RectF(16, 16, 496, 496), 118, 118, android.graphics.Path.Direction.CW);
        q.clipPath(round);
        for (int r : new int[]{R.drawable.ic_bg, R.drawable.ic_fg}) {
            android.graphics.drawable.Drawable d = getDrawable(r);
            d.setBounds(-104, -104, 616, 616); // the visible middle of the adaptive icon
            d.draw(q);
        }
        new Thread(() -> { save(all, file); save(icon, "icon"); android.util.Log.i("Jyot", "sheet done"); }).start();
        P.set(P.NAGARI, nag);
        finish();
    }

    private void save(Bitmap b, String name) {
        try (FileOutputStream o = new FileOutputStream(new File(getExternalFilesDir(null), name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        catch (java.io.IOException e) { throw new RuntimeException(e); }
    }
}
