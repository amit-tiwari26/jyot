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
        if (getIntent().hasExtra("intro")) { intro(); finish(); return; }
        int w = getIntent().getIntExtra("w", 360), h = getIntent().getIntExtra("ht", 780), cols = getIntent().getIntExtra("cols", 8);
        String tag = getIntent().getStringExtra("tag");
        java.util.List<Faces.Face> list = new java.util.ArrayList<>();
        for (Faces.Face f : Faces.ALL) if (tag == null || f.tag.equals(tag)) list.add(f);
        int n = list.size();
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
            f.fixed = list.get(i).id;
            f.compact = getIntent().getBooleanExtra("compact", false);
            f.at = Moment.at(this, k, true);
            int[] p = Faces.COLORS[getIntent().getIntExtra("color", -1) < 0 ? i % Faces.COLORS.length : getIntent().getIntExtra("color", 0)];
            f.at.a = p[0]; f.at.b = p[1];
            f.at.batt = getIntent().getIntExtra("batt", 72); f.at.charging = false;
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

    /** The three pictures the opening uses: twelve clocks, the hero, and his lit hands close up. */
    private void intro() {
        String[] ids = {"samar", "diya", "chandrika", "kamal", "vajra", "outline", "ghat", "gopu", "ghadi", "agnika", "rangoli", "megh"};
        int w = 240, h = 312;
        Bitmap all = Bitmap.createBitmap(w * 3, h * 4, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(all);
        Calendar k = Calendar.getInstance();
        k.set(2026, Calendar.DECEMBER, 22, 10, 45, 32);
        for (int i = 0; i < 12; i++) {
            FaceView f = new FaceView(this);
            f.fixed = ids[i]; f.compact = true; f.at = Moment.at(this, k, true);
            int[] p = Faces.COLORS[i % 3 == 0 ? 0 : i % Faces.COLORS.length];
            f.at.a = p[0]; f.at.b = p[1]; f.at.batt = 72;
            f.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            f.layout(0, 0, w, h);
            c.save(); c.translate(i % 3 * w, i / 3 * h); c.clipRect(0, 0, w, h); f.draw(c); c.restore();
        }
        save(all, "clocks");
        Pen p = new Pen();
        Bitmap hero = Bitmap.createBitmap(864, 1476, Bitmap.Config.ARGB_8888);
        p.c = new Canvas(hero); p.c.scale(3.6f, 3.6f); p.c.translate(120, 118);
        Anime.hero(p, .12f);
        save(hero, "hero");
        Bitmap hands = Bitmap.createBitmap(1120, 800, Bitmap.Config.ARGB_8888);
        p.c = new Canvas(hands); p.c.scale(8, 8); p.c.translate(70, -118);
        Anime.hands(p, 1);
        save(hands, "hands");
        android.util.Log.i("Jyot", "sheet done");
    }

    private void save(Bitmap b, String name) {
        try (FileOutputStream o = new FileOutputStream(new File(getExternalFilesDir(null), name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        catch (java.io.IOException e) { throw new RuntimeException(e); }
    }
}
