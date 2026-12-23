package app.jyot.aod;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Clocks with something standing in front of the time: painted scenes, or the user's own photo cut into two layers. */
final class Depth {
    static Bitmap photo, cut; // the whole picture, and only its subject
    private static boolean read;

    static File photoFile(Context c) { return new File(c.getFilesDir(), "depth.jpg"); }
    static File cutFile(Context c) { return new File(c.getFilesDir(), "depth_cut.png"); }

    static synchronized void load(Context c) {
        if (read) return;
        read = true;
        try {
            if (!photoFile(c).exists()) return;
            photo = BitmapFactory.decodeFile(photoFile(c).getPath());
            if (cutFile(c).exists()) cut = BitmapFactory.decodeFile(cutFile(c).getPath());
        } catch (OutOfMemoryError e) { photo = cut = null; }
    }

    static synchronized void put(Bitmap p, Bitmap k) { photo = p; cut = k; read = true; }

    static boolean save(Context c, Bitmap p, Bitmap k) {
        try (FileOutputStream a = new FileOutputStream(photoFile(c)); FileOutputStream b = new FileOutputStream(cutFile(c))) {
            return p.compress(Bitmap.CompressFormat.JPEG, 92, a) && k.compress(Bitmap.CompressFormat.PNG, 100, b);
        } catch (IOException e) { return false; }
    }

    static final String[] FONTS = {"Bold", "Tall", "Rozha", "Light"};
    static Typeface font(int i) { return i == 1 ? Type.tower : i == 2 ? Type.rozha : i == 3 ? Type.thin : Type.bold; }

    /** The time and date, between the two layers. top is in sheet units from the top of the screen. */
    private static void clock(Pen p, float top, float cap, Typeface f, boolean stacked, int a, int b) {
        Moment t = p.t;
        float cx = p.W / 2 + p.dx;
        top += p.dy;
        if (p.full && (t.showDate || t.showBatt)) {
            String s = (t.showDate ? t.nagari ? t.dateHi : t.date : "") + (t.showDate && t.showBatt ? "    " : "") + (t.showBatt ? t.d(t.batt + "%") : "");
            p.fit(s, cx, top - 16, 16.5f, 320, Type.medium, 0xE6FFFFFF, Paint.Align.CENTER);
        }
        if (stacked) {
            p.num(t.hh, cx, top, cap, 340, f, a, Paint.Align.CENTER, p.grad(0, top, 0, top + cap, a, b), 0);
            p.num(t.mm, cx, top + cap * 1.12f, cap, 340, f, a, Paint.Align.CENTER, p.grad(0, top + cap, 0, top + cap * 2.1f, a, b), 0);
        } else p.num(t.hh + ":" + t.mm, cx, top, cap, 340, f, a, Paint.Align.CENTER, p.grad(0, top, 0, top + cap, a, b), 0);
    }

    // ---- the user's photo --------------------------------------------------------------------

    /** Where the subject is, as a coarse grid of how solid it is. Rebuilt after every change to the cutout. */
    private static float[] solid;
    private static int gw, gh;
    private static Bitmap solidOf;

    static synchronized void changed() { solidOf = null; }

    private static synchronized void measure() {
        if (cut == null || solidOf == cut) return;
        gw = 40; gh = Math.max(1, Math.round(40f * cut.getHeight() / cut.getWidth()));
        Bitmap s = Bitmap.createScaledBitmap(cut, gw, gh, true);
        int[] q = new int[gw * gh];
        s.getPixels(q, 0, gw, 0, 0, gw, gh);
        solid = new float[q.length];
        for (int i = 0; i < q.length; i++) solid[i] = (q[i] >>> 24) / 255f;
        solidOf = cut;
    }

    /** The photo fills the screen, then slides down by the share the user (or Jyot) chose. */
    static Matrix place(Bitmap b, float W, float H) { return place(b, W, H, P.i(P.D_DOWN, 0) / 100f); }
    private static Matrix place(Bitmap b, float W, float H, float down) { Matrix m = cover(b, W, H); m.postTranslate(0, H * down); return m; }

    /** How much of the time the subject hides, 0 to 1. */
    private static float hidden(float W, float H, float top, float cap, boolean st, float down) {
        measure();
        if (cut == null || solid == null) return 0;
        Matrix inv = new Matrix();
        place(cut, W, H, down).invert(inv);
        float half = Math.min(170, cap * (st ? .72f : 1.55f)), tall = st ? cap * 2.12f : cap, sum = 0;
        float[] q = new float[2];
        for (int i = 0; i < 12; i++) for (int j = 0; j < 8; j++) {
            q[0] = W / 2 - half + 2 * half * (i + .5f) / 12; q[1] = top + tall * (j + .5f) / 8;
            inv.mapPoints(q);
            int x = (int) (q[0] * gw / cut.getWidth()), y = (int) (q[1] * gh / cut.getHeight());
            if (x >= 0 && x < gw && y >= 0 && y < gh) sum += solid[y * gw + x];
        }
        return sum / 96;
    }

    private static float cap() { return (P.i(P.D_CLOCK, 0) == 1 ? 128 : 96) * P.i(P.D_SIZE, 100) / 100f; }
    private static float top(float H, int y) { return H * (.09f + .56f * y / 100f); }

    /** Picks a height, and if needed slides the photo, so the subject overlaps the time without swallowing it. */
    static void arrange(float W, float H) {
        boolean st = P.i(P.D_CLOCK, 0) == 1;
        float best = 9;
        int by = 18, bd = 0;
        for (int d = 0; d <= 40; d += 4) for (int y = 4; y <= 60; y += 4) {
            float s = Math.abs(hidden(W, H, top(H, y), cap(), st, d / 100f) - .22f) + d * .006f + Math.abs(y - 16) * .003f;
            if (s < best) { best = s; by = y; bd = d; }
        }
        P.set(P.D_Y, by); P.set(P.D_DOWN, bd);
    }

    static void own(Pen p) {
        Bitmap ph = photo, k = cut;
        boolean black = P.i(P.D_BACK, 0) == 1;
        boolean st = P.i(P.D_CLOCK, 0) == 1;
        float cap = cap(), top = top(p.H, P.i(P.D_Y, 18));
        if (ph == null) {
            clock(p, p.H * .30f, 80, Type.bold, false, Pen.mix(p.t.a, 0xFFFFFFFF, .4f), p.t.a);
            p.text("Add your photo", 180 + (p.W - 360) / 2, p.H * .30f + 116, 17, Type.medium, 0xE6FFFFFF, Paint.Align.CENTER);
            return;
        }
        if (!black) {
            BitmapShader s = new BitmapShader(ph, Shader.TileMode.CLAMP, Shader.TileMode.MIRROR); // continues the backdrop above a photo that slid down
            s.setLocalMatrix(place(ph, p.W, p.H));
            p.fill(0xB8FFFFFF).setShader(s);
            p.c.drawRect(0, 0, p.W, p.H, p.p);
            p.fill(0xFF000000).setShader(p.grad(0, 0, 0, p.H * .55f, P.i(P.D_DOWN, 0) > 0 ? 0xD9000000 : 0x73000000, 0x00000000));
            p.c.drawRect(0, 0, p.W, p.H * .55f, p.p);
        }
        clock(p, top, cap, font(P.i(P.D_FONT, 0)), st, Pen.mix(p.t.a, 0xFFFFFFFF, .55f), p.t.a);
        if (k == null) return;
        p.c.drawBitmap(k, place(k, p.W, p.H), p.fill(0xFFFFFFFF));
        if (hidden(p.W, p.H, top, cap, st, P.i(P.D_DOWN, 0) / 100f) > .40f) { // still readable when the subject covers a lot
            float cx = p.W / 2 + p.dx, y = top + p.dy;
            Typeface f = font(P.i(P.D_FONT, 0));
            if (st) {
                p.num(p.t.hh, cx, y, cap, 340, f, 0x8CFFFFFF, Paint.Align.CENTER, null, 1.5f);
                p.num(p.t.mm, cx, y + cap * 1.12f, cap, 340, f, 0x8CFFFFFF, Paint.Align.CENTER, null, 1.5f);
            } else p.num(p.t.hh + ":" + p.t.mm, cx, y, cap, 340, f, 0x8CFFFFFF, Paint.Align.CENTER, null, 1.5f);
        }
    }

    // ---- painted scenes ----------------------------------------------------------------------

    private static void sky(Pen p, int... col) {
        float[] at = new float[col.length];
        for (int i = 0; i < at.length; i++) at[i] = i / (at.length - 1f);
        p.fill(0xFF000000).setShader(new LinearGradient(0, 0, 0, p.H, col, at, Shader.TileMode.CLAMP));
        p.c.drawRect(0, 0, p.W, p.H, p.p);
        p.p.setShader(null);
    }

    private static float rnd(int i) { double v = Math.sin(i * 127.1 + 11.7) * 43758.5453; return (float) (v - Math.floor(v)); }

    private static void stars(Pen p, int n, float down) {
        for (int i = 0; i < n; i++) p.dot(rnd(i) * p.W, rnd(i + 500) * p.H * down, .5f + rnd(i + 900) * .9f, Pen.alpha(0xFFFFFFFF, .25f + .6f * rnd(i + 300)));
    }

    private static void glow(Pen p, float x, float y, float r, int col) {
        p.fill(0xFFFFFFFF).setShader(new RadialGradient(x, y, r, col, col & 0xFFFFFF, Shader.TileMode.CLAMP));
        p.c.drawCircle(x, y, r, p.p);
        p.p.setShader(null);
    }

    /** Peaks as {x across, height}, both as shares of the screen. */
    private static Path ridge(Pen p, float[] q) {
        Path r = new Path();
        r.moveTo(-10, p.H + 10);
        r.lineTo(-10, q[1] * p.H);
        for (int i = 0; i < q.length; i += 2) r.lineTo(q[i] * p.W, q[i + 1] * p.H);
        r.lineTo(p.W + 10, q[q.length - 1] * p.H);
        r.lineTo(p.W + 10, p.H + 10);
        r.close();
        return r;
    }

    private static final float[] FAR = {0, .56f, .10f, .52f, .17f, .54f, .30f, .435f, .37f, .47f, .42f, .455f, .52f, .52f, .63f, .47f, .74f, .385f, .81f, .43f, .87f, .42f, 1, .51f},
            MID = {0, .60f, .14f, .64f, .30f, .57f, .46f, .66f, .60f, .60f, .78f, .67f, .90f, .61f, 1, .64f},
            NEAR = {0, .76f, .18f, .72f, .36f, .77f, .55f, .73f, .74f, .79f, .88f, .74f, 1, .78f};

    static void himalaya(Pen p) {
        sky(p, 0xFF050A1E, 0xFF14214F, 0xFF57407F, 0xFFE08A6A, 0xFF2A1B33);
        stars(p, 70, .42f);
        glow(p, p.W * .2f, p.H * .13f, 60, 0x40FFFFFF);
        p.dot(p.W * .2f, p.H * .13f, 13, 0xFFFFF4DC);
        clock(p, p.H * .30f, 104 * fit(p), Type.bold, false, 0xFFFFFFFF, Pen.mix(p.t.a, 0xFFFFFFFF, .35f));
        Path far = ridge(p, FAR);
        p.fill(0xFF000000).setShader(p.grad(0, p.H * .38f, 0, p.H * .68f, 0xFF8E8FC4, 0xFF3C3566));
        p.c.drawPath(far, p.p);
        // Shaded faces, then snow, on the two tall peaks.
        peak(p, .30f, .435f, .075f, .055f); peak(p, .74f, .385f, .085f, .07f);
        p.fill(0xFF000000).setShader(p.grad(0, p.H * .56f, 0, p.H * .8f, 0xFF3B3A6E, 0xFF191A3C));
        p.c.drawPath(ridge(p, MID), p.p);
        p.fill(0xFF0B0E22);
        p.c.drawPath(ridge(p, NEAR), p.p);
        for (int i = 0; i < 26; i++) pine(p, (i + .5f * rnd(i)) / 25f * p.W, p.H * (.775f + .02f * rnd(i + 40)), 20 + 26 * rnd(i + 80));
    }

    private static void peak(Pen p, float x, float y, float wide, float deep) {
        float X = x * p.W, Y = y * p.H, w = wide * p.W, d = deep * p.H;
        Path s = p.path;
        s.rewind();
        s.moveTo(X, Y); s.lineTo(X + w * .95f, Y + d * .85f); s.lineTo(X + w * .55f, Y + d * .72f); s.lineTo(X + w * .3f, Y + d * 1.05f);
        s.lineTo(X, Y + d * .7f); s.lineTo(X - w * .3f, Y + d * .95f); s.lineTo(X - w * .5f, Y + d * .62f); s.lineTo(X - w * .72f, Y + d * .62f); s.close();
        p.fill(0xFFF6F2FF);
        p.c.drawPath(s, p.p);
        s.rewind();
        s.moveTo(X, Y); s.lineTo(X + w * .95f, Y + d * .85f); s.lineTo(X + w * .55f, Y + d * .72f); s.lineTo(X + w * .3f, Y + d * 1.05f); s.lineTo(X + w * .1f, Y + d * .5f); s.close();
        p.fill(0xFFB9B3DC);
        p.c.drawPath(s, p.p);
    }

    private static void pine(Pen p, float x, float y, float h) {
        Path s = p.path;
        s.rewind();
        for (int i = 0; i < 3; i++) {
            float t = y - h + i * h * .24f, w = h * (.16f + .09f * i);
            s.moveTo(x, t); s.lineTo(x + w, t + h * .42f); s.lineTo(x - w, t + h * .42f); s.close();
        }
        p.fill(0xFF070917);
        p.c.drawPath(s, p.p);
    }

    static void ghat(Pen p) {
        sky(p, 0xFF1C0B2B, 0xFF6B1D45, 0xFFE0602F, 0xFFFFB454, 0xFF3A1430, 0xFF14081C);
        glow(p, p.W * .5f, p.H * .5f, 210, 0x80FFD27A);
        clock(p, p.H * .22f, 104 * fit(p), Type.rozha, false, 0xFFFFF6E0, Pen.mix(p.t.a, 0xFFFFFFFF, .3f));
        float g = p.H * .64f;
        int back = 0xFF5C1B3A, front = 0xFF240B1E;
        spire(p, .10f, g, 34, 150, back); spire(p, .50f, g, 38, 172, back); spire(p, .93f, g, 32, 140, back);
        spire(p, .27f, g, 48, 262, front); spire(p, .74f, g, 56, 300, front);
        p.fill(front);
        p.c.drawRect(0, g - 26, p.W, g + 8, p.p);
        for (int i = 0; i < 5; i++) { p.fill(Pen.mix(front, 0xFF7A3A2E, .10f + i * .07f)); p.c.drawRect(0, g + i * 8, p.W, g + 8 + i * 8, p.p); }
        p.fill(0xFF000000).setShader(p.grad(0, g + 40, 0, p.H, 0xFF7E2F36, 0xFF12071A));
        p.c.drawRect(0, g + 40, p.W, p.H, p.p);
        p.p.setShader(null);
        for (int i = 0; i < 15; i++) {
            float x = (i + .5f) / 15 * p.W;
            p.line(x, g + 48, x, g + 60 + 34 * rnd(i + 7), 2.2f, 0x52FFB648);
            glow(p, x, g + 30, 9, 0x8CFFB648);
            p.dot(x, g + 30, 1.8f, 0xFFFFE2A0);
        }
        for (int i = 0; i < 7; i++) { // lamps set adrift on the river
            float z = .25f + .75f * i / 6f, x = (.12f + .76f * rnd(i * 3 + 2)) * p.W, y = g + 62 + (p.H - g - 84) * z * z;
            glow(p, x, y, 26 * z, 0xB3FF9A3A);
            p.arc(x, y, 5 * z, 10, 160, 2.4f * z, 0xFFFFC47A);
            p.dot(x, y - 3 * z, 2 * z, 0xFFFFF3C4);
        }
    }

    private static void spire(Pen p, float at, float g, float w, float h, int col) {
        float x = at * p.W;
        h *= fit(p);
        Path s = p.path;
        s.rewind();
        s.moveTo(x - w, g); s.lineTo(x - w, g - h * .26f);
        s.cubicTo(x - w * .92f, g - h * .60f, x - w * .40f, g - h * .80f, x - w * .13f, g - h * .87f);
        s.lineTo(x + w * .13f, g - h * .87f);
        s.cubicTo(x + w * .40f, g - h * .80f, x + w * .92f, g - h * .60f, x + w, g - h * .26f);
        s.lineTo(x + w, g); s.close();
        p.fill(col);
        p.c.drawPath(s, p.p);
        p.c.drawOval(x - w * .26f, g - h * .905f, x + w * .26f, g - h * .855f, p.p);
        p.dot(x, g - h * .925f, w * .10f, col);
        p.line(x, g - h * .92f, x, g - h, 1.6f, col);
        s.rewind(); s.moveTo(x, g - h); s.lineTo(x + w * .46f, g - h * .975f); s.lineTo(x, g - h * .95f); s.close();
        p.fill(0xFFFF8A2B);
        p.c.drawPath(s, p.p);
        for (int i = 1; i < 6; i++) { float y = g - h * (.26f + .10f * i), k = w * (1 - .035f * i * i); if (k > 4) p.line(x - k * .9f, y, x + k * .9f, y, .8f, 0x2EFFC98A); }
        glow(p, x, g - h * .11f, w * .55f, 0x99FFB648);
        p.fill(0xFFFFD58A);
        p.round(x - w * .13f, g - h * .17f, x + w * .13f, g - 14, w * .13f, p.p);
    }

    static void sheher(Pen p) {
        sky(p, 0xFF03060F, 0xFF0B1A3A, 0xFF1F3E6E, 0xFF0A1222);
        stars(p, 40, .3f);
        clock(p, p.H * .25f, 150 * fit(p), Type.tower, false, 0xFFFFFFFF, Pen.mix(p.t.a, 0xFFFFFFFF, .25f));
        float[][] far = {{0, .46f, .13f}, {.15f, .43f, .10f}, {.40f, .45f, .11f}, {.54f, .47f, .1f}, {.80f, .44f, .12f}, {.92f, .47f, .1f}};
        for (float[] b : far) { p.fill(0xFF24406E); p.c.drawRect(b[0] * p.W, b[1] * p.H, (b[0] + b[2]) * p.W, p.H, p.p); }
        float[][] b = {{-.02f, .55f, .17f}, {.17f, .40f, .12f}, {.32f, .52f, .15f}, {.49f, .56f, .15f}, {.665f, .385f, .12f}, {.82f, .50f, .20f}};
        for (int i = 0; i < b.length; i++) tower(p, b[i][0] * p.W, b[i][1] * p.H, b[i][2] * p.W, i);
        float x = .725f * p.W, y = .385f * p.H;
        p.line(x, y, x, y - 34, 2, 0xFF1A2947);
        glow(p, x, y - 34, 12, 0xB3FF4A3D);
        p.dot(x, y - 34, 2.2f, 0xFFFF8A7A);
        p.fill(0xFF000000).setShader(p.grad(0, p.H * .70f, 0, p.H, 0x00050914, 0xFF050914));
        p.c.drawRect(0, p.H * .7f, p.W, p.H, p.p);
        p.p.setShader(null);
    }

    private static void tower(Pen p, float x, float y, float w, int n) {
        p.fill(0xFF000000).setShader(p.grad(x, 0, x + w, 0, 0xFF16233F, 0xFF0B1326));
        p.c.drawRect(x, y, x + w, p.H, p.p);
        p.p.setShader(null);
        p.line(x + 1, y, x + w - 1, y, 1.4f, 0x66A9C6FF);
        int cols = Math.max(3, Math.round(w / 9));
        float cw = w / (cols + .6f);
        for (int r = 0; y + 9 + r * 11 < p.H * .97f; r++) for (int c = 0; c < cols; c++) {
            float q = rnd(n * 971 + r * 31 + c * 7);
            if (q < .52f) continue;
            p.fill(Pen.alpha(q > .95f ? 0xFF9ED8FF : 0xFFFFCF7D, .35f + .6f * rnd(n + r * 3 + c * 17)));
            float l = x + cw * (.45f + c), t = y + 9 + r * 11;
            p.c.drawRect(l, t, l + cw * .56f, t + 5, p.p);
        }
    }

    private static Lotus lotus;

    /** The scenes are drawn for a tall screen. On a shorter one the time shrinks with them, so nothing covers it. */
    private static float fit(Pen p) { return Math.min(1, p.H / 780f); }

    static void kamal(Pen p) {
        if (lotus == null) lotus = new Lotus();
        sky(p, 0xFF0A0410, 0xFF2A0E1D, 0xFF5A1B2C, 0xFF1A0710);
        Canvas c = p.c;
        float y = p.H * .79f, k = fit(p);
        glow(p, p.W / 2, y - 120 * k, 260, 0x8CFF9A3A);
        clock(p, p.H * .155f, 138 * k, Type.tower, true, 0xFFFFF6E6, p.t.a);
        c.save();
        c.translate(p.W / 2, y);
        c.scale(1.6f * k, 1.6f * k);
        lotus.behind(c, 1, 1, 1);
        lotus.halo(c, -58, 120, .75f);
        lotus.flame(c, 1, 2, 1, 1);
        lotus.front(c, 1, 1, 1);
        c.restore();
        for (int i = 0; i < 4; i++) p.line(p.W * (.5f - .30f + .05f * i), y + (74 + i * 11) * k, p.W * (.5f + .30f - .05f * i), y + (74 + i * 11) * k, 1.6f, Pen.alpha(0xFFFFB45E, .42f - .09f * i));
    }

    /** Copies the picture through a mask of how sure the phone is that each dot belongs to the subject. */
    static Bitmap cutOut(Bitmap src, java.nio.FloatBuffer sure, float[] share) {
        int w = src.getWidth(), h = src.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] row = new int[w];
        double sum = 0;
        sure.rewind();
        for (int y = 0; y < h; y++) {
            src.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                float a = Math.max(0, Math.min(1, (sure.get() - .30f) / .40f));
                a = a * a * (3 - 2 * a);
                sum += a;
                row[x] = row[x] & 0xFFFFFF | Math.round(a * 255) << 24;
            }
            out.setPixels(row, 0, w, 0, y, w, 1);
        }
        share[0] = (float) (sum / (w * (double) h));
        return out;
    }

    static Matrix cover(Bitmap b, float W, float H) {
        float s = Math.max(W / b.getWidth(), H / b.getHeight());
        Matrix m = new Matrix();
        m.setScale(s, s);
        m.postTranslate((W - b.getWidth() * s) / 2, (H - b.getHeight() * s) / 2);
        return m;
    }
}
