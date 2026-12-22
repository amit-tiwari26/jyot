package app.jyot.aod;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import java.io.File;
import java.util.List;

/** Draws one clock face with its date, battery and notification lines. Used by the real AOD and every preview. */
public class FaceView extends View {
    String fixed;          // a face id, or null for the user's current choice
    boolean live;          // true only on the real always-on screen
    boolean compact;       // gallery tiles: leave out the footer
    Moment at;             // tests can pin the time
    private final Pen pen = new Pen();
    private final Paint ph = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private static Bitmap photo;
    private static boolean photoRead;

    public FaceView(Context c) { super(c); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }

    void refresh() { removeCallbacks(second); invalidate(); }
    private final Runnable second = this::invalidate;

    static File photoFile(Context c) { return new File(c.getFilesDir(), "photo.jpg"); }
    static void photoChanged() { photo = null; photoRead = false; }
    static Bitmap photo(Context c) {
        if (!photoRead) {
            photoRead = true;
            File f = photoFile(c);
            if (f.exists()) photo = BitmapFactory.decodeFile(f.getPath());
        }
        return photo;
    }

    @Override protected void onDetachedFromWindow() { removeCallbacks(second); super.onDetachedFromWindow(); }

    @Override protected void onDraw(Canvas c) {
        Moment t = at != null ? at : Moment.now(getContext(), !live);
        Faces.Face f = Faces.byId(fixed != null ? fixed : P.s(P.FACE, "diya"));
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        c.drawColor(Color.BLACK);

        // Faces are designed on a 360-unit-wide sheet. Wide screens (tablets, foldables, landscape) scale by height.
        float k = Math.min(w / 360f, h / (compact ? 440f : 600f));
        float H = h / k, W = w / k;
        c.save();
        c.scale(k, k);
        pen.c = c; pen.t = t; pen.W = W; pen.H = H;
        pen.photo = "photo".equals(f.id) ? photo(getContext()) : null;
        if (f.back != null) { c.save(); f.back.draw(pen); c.restore(); }

        float foot = compact ? 0 : footer(t, f, false, 0);
        float gap = foot > 0 ? 34 : 0;
        float size = compact ? 1f : P.i(P.SIZE, 100) / 100f;
        size = Math.min(size, (H - 56 - foot - gap) / f.h);
        float total = f.h * size + gap + foot;
        int pos = P.i(P.POS, 1);
        float y = compact ? (H - total) / 2 : (H - total) * (pos == 0 ? 0.16f : pos == 1 ? 0.42f : 0.82f);
        y = Math.max(compact ? 0 : 28, Math.min(y, H - total - (compact ? 0 : 28)));
        float dx = 0;
        if (live) { // drift a little each minute so no pixel is lit all night
            dx = (float) Math.sin(t.m * 0.7) * 5;
            y += (float) Math.cos(t.m * 0.5) * 7;
        }
        c.translate((W - 360) / 2 + dx, 0);
        c.save();
        c.translate(180 * (1 - size), y);
        c.scale(size, size);
        f.body.draw(pen);
        c.restore();
        if (foot > 0) footer(t, f, true, y + f.h * size + gap);
        c.restore();

        if (live && t.seconds && f.seconds) {
            removeCallbacks(second);
            postDelayed(second, 1000 - System.currentTimeMillis() % 1000);
        }
    }

    /** Measures (draw=false) or draws the lines under the clock, returning their height. */
    private float footer(Moment t, Faces.Face f, boolean draw, float y) {
        float h = 0;
        Pen p = pen;
        int soft = 0xB3FFFFFF;
        if (t.showDate && !f.ownDate) {
            if (draw) p.fit(f.hindi || t.nagari ? t.dateHi : t.date, 180, y + 15, 17, 300, Type.medium, soft, Paint.Align.CENTER);
            h += 22;
        }
        if (t.showBatt && !f.ownBatt) {
            if (h > 0) h += 10;
            if (draw) battery(t, y + h);
            h += 16;
        }
        List<Drawable> ic = t.icons;
        if (ic != null && !ic.isEmpty()) {
            h += 18;
            int n = Math.min(6, ic.size());
            boolean more = ic.size() > 6;
            float x = 180 - (n * 18 + (n - 1) * 14 + (more ? 32 : 0)) / 2f;
            if (draw) {
                for (int i = 0; i < n; i++, x += 32) {
                    Drawable d = ic.get(i);
                    d.setColorFilter(new PorterDuffColorFilter(0xCCFFFFFF, PorterDuff.Mode.SRC_IN));
                    d.setBounds(Math.round(x), Math.round(y + h), Math.round(x) + 18, Math.round(y + h) + 18);
                    d.draw(p.c);
                }
                if (more) p.text("+" + (ic.size() - 6), x + 9, y + h + 14, 14, Type.medium, soft, Paint.Align.CENTER);
            }
            h += 18;
        }
        if (t.song != null) {
            h += 16;
            if (draw) p.clip("♪  " + t.song, 180, y + h + 13, 14, 270, Type.medium, soft);
            h += 18;
        }
        return h;
    }

    private void battery(Moment t, float y) {
        Pen p = pen;
        String s = t.d(t.batt + "%") + (t.charging ? "  charging" : "");
        float tw = p.width(s, 14, Type.medium), x = 180 - (tw + 30) / 2;
        int col = t.batt <= 15 && !t.charging ? 0xFFFF6B5E : t.charging ? t.a : 0xB3FFFFFF;
        p.stroke(col, 1.4f);
        p.c.drawRoundRect(new RectF(x, y + 3, x + 20, y + 13.5f), 3.2f, 3.2f, p.p);
        p.fill(col);
        p.c.drawRoundRect(new RectF(x + 21.4f, y + 6.4f, x + 23, y + 10), .8f, .8f, p.p);
        p.c.drawRoundRect(new RectF(x + 2.4f, y + 5.4f, x + 2.4f + 15.2f * Math.max(.08f, t.batt / 100f), y + 11.1f), 1.4f, 1.4f, p.p);
        p.text(s, x + 30, y + 13, 14, Type.medium, col, Paint.Align.LEFT);
    }

    static void cover(Canvas c, Bitmap b, float W, float H, Paint p) {
        float s = Math.max(W / b.getWidth(), H / b.getHeight());
        Matrix m = new Matrix();
        m.setScale(s, s);
        m.postTranslate((W - b.getWidth() * s) / 2, (H - b.getHeight() * s) / 2);
        c.drawBitmap(b, m, p);
    }
}
