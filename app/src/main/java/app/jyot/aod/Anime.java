package app.jyot.aod;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;

/**
 * Jyot's own anime cast. Every character, name, outfit and world here was made for Jyot.
 * A figure is drawn around (0, 0), the middle of the face: the chin is at y 58, the crown near -66, the shoulders near 100.
 */
final class Anime {
    private static final int LINE = 0xFF1A1020;
    private static final Path a = new Path(), b = new Path();

    // ---- drawing helpers ---------------------------------------------------------------------

    /** Closed smooth-sided shape: x, y, then groups of six for each curve. */
    private static Path curve(Path q, float... v) {
        q.rewind();
        q.moveTo(v[0], v[1]);
        for (int i = 2; i + 5 < v.length; i += 6) q.cubicTo(v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], v[i + 5]);
        q.close();
        return q;
    }

    /** Hair: a chain of pointed locks. Points run root, tip, root, tip... and every side bows by bend. */
    private static Path locks(Path q, float bend, float... v) {
        q.rewind();
        q.moveTo(v[0], v[1]);
        for (int i = 2; i + 1 < v.length; i += 2) {
            float x0 = v[i - 2], y0 = v[i - 1], x = v[i], y = v[i + 1], mx = (x0 + x) / 2, my = (y0 + y) / 2;
            boolean out = i / 2 % 2 == 1;
            float k = out ? bend : -bend * .55f;
            q.quadTo(mx - (y - y0) * k, my + (x - x0) * k, x, y);
        }
        q.close();
        return q;
    }

    private static Path poly(Path q, float... v) {
        q.rewind();
        q.moveTo(v[0], v[1]);
        for (int i = 2; i + 1 < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
        q.close();
        return q;
    }

    private static void ink(Pen p, Path q, int col) { ink(p, q, col, 1.7f); }
    private static void ink(Pen p, Path q, int col, float w) {
        p.c.drawPath(q, p.fill(col));
        Paint s = p.stroke(LINE, w);
        s.setStrokeJoin(Paint.Join.ROUND);
        p.c.drawPath(q, s);
    }

    /** Filled from top to bottom with two colours, then outlined. */
    private static void shade(Pen p, Path q, float y0, float y1, int c0, int c1) {
        p.fill(0xFF000000).setShader(p.grad(0, y0, 0, y1, c0, c1));
        p.c.drawPath(q, p.p);
        Paint s = p.stroke(LINE, 1.7f);
        s.setStrokeJoin(Paint.Join.ROUND);
        p.c.drawPath(q, s);
    }

    /** The cel shadow and the edge light, both kept inside the shape they fall on. */
    private static void inside(Pen p, Path shape, Path part, int col) {
        p.c.save();
        p.c.clipPath(shape);
        p.c.drawPath(part, p.fill(col));
        p.c.restore();
    }

    private static void rim(Pen p, Path shape, float dx, float dy, int col, float w) {
        p.c.save();
        p.c.clipPath(shape);
        p.c.translate(dx, dy);
        Paint s = p.stroke(col, w);
        s.setStrokeJoin(Paint.Join.ROUND);
        p.c.drawPath(shape, s);
        p.c.restore();
    }

    private static void glow(Pen p, float x, float y, float r, int col) {
        p.fill(0xFFFFFFFF).setShader(new RadialGradient(x, y, r, col, col & 0xFFFFFF, Shader.TileMode.CLAMP));
        p.c.drawCircle(x, y, r, p.p);
        p.p.setShader(null);
    }

    private static void sky(Pen p, int... col) {
        p.fill(0xFF000000).setShader(new LinearGradient(0, 0, 0, p.H, col, null, Shader.TileMode.CLAMP));
        p.c.drawRect(0, 0, p.W, p.H, p.p);
        p.p.setShader(null);
    }

    private static float rnd(int i) { double v = Math.sin(i * 91.7 + 4.3) * 24634.6345; return (float) (v - Math.floor(v)); }
    private static float fit(Pen p) { return Math.min(1, p.H / 780f); }

    /** Opens the figure's own coordinates: y is where the face sits, as a share of the screen. */
    private static void stand(Pen p, float x, float y, float size) {
        float k = fit(p) * size;
        p.c.save();
        p.c.translate(p.W * x, p.H * y);
        p.c.scale(k, k);
    }

    /** Darkens the foot of the screen, so the figure rises out of the black. */
    private static void floor(Pen p, float from, int col) {
        p.fill(0xFF000000).setShader(p.grad(0, p.H * from, 0, p.H, col & 0xFFFFFF, col));
        p.c.drawRect(0, p.H * from, p.W, p.H, p.p);
        p.p.setShader(null);
    }

    // ---- faces -------------------------------------------------------------------------------

    private static final Path FACE = curve(new Path(), 0, 60, -9, 60, -26, 46, -36, 30, -44, 16, -46, -8, -45, -26, -42, -58, -22, -68, 0, -68,
            22, -68, 42, -58, 45, -26, 46, -8, 44, 16, 36, 30, 26, 46, 9, 60, 0, 60);
    private static final Path ROUND = curve(new Path(), 0, 56, -20, 57, -40, 48, -49, 28, -55, 12, -52, -14, -46, -30, -40, -58, -22, -66, 0, -66,
            22, -66, 40, -58, 46, -30, 52, -14, 55, 12, 49, 28, 40, 48, 20, 57, 0, 56);

    private static void neck(Pen p, int skin, int dark) {
        ink(p, curve(a, -17, 40, -17, 60, -18, 74, -30, 88, -10, 104, 10, 104, 30, 88, 18, 74, 17, 60, 17, 40, 6, 44, -6, 44, -17, 40), skin);
        inside(p, a, curve(b, -20, 40, -14, 74, 14, 78, 20, 52, 20, 40, 10, 38, -20, 40), dark);
    }

    private static void ears(Pen p, int skin, int dark) {
        for (int s = -1; s <= 1; s += 2) {
            ink(p, curve(a, s * 43, -12, s * 56, -20, s * 57, 4, s * 44, 20, s * 42, 10, s * 42, 0, s * 43, -12), skin);
            p.line(s * 48, -6, s * 47, 8, 1.3f, dark);
        }
    }

    private static void head(Pen p, Path f, int skin, int dark, int rim) {
        ink(p, f, skin);
        // Shade from the fringe above and along the far cheek.
        inside(p, f, curve(b, -50, -70, -52, -30, -46, -16, -40, -14, -20, -4, 20, -6, 34, -12, 30, 14, 26, 36, 6, 62, 40, 60, 60, 0, 50, -70), dark);
        if (rim != 0) rim(p, f, 1.6f, 0, rim, 2.4f);
    }

    /** One open eye. look moves the iris; low is how far the lid has come down, 0 to 1. */
    private static void eye(Pen p, float x, float y, int s, float w, float h, int iris, int light, float look, float low) {
        p.c.save();
        p.c.translate(x, y);
        p.c.scale(s, 1);
        Path white = curve(a, -w, 0, -w * .8f, -h * .9f, w * .5f, -h * 1.1f, w, -h * .35f, w * .95f, h * .6f, w * .3f, h, -w * .45f, h * .8f, -w * .75f, h * .6f, -w * .9f, h * .3f, -w, 0);
        p.c.drawPath(white, p.fill(0xFFFFFBF6));
        p.c.save();
        p.c.clipPath(white);
        float ir = Math.min(w * .66f, h * .92f);
        p.c.save();
        p.c.translate(look * s, -h * .02f);
        p.c.scale(.86f, 1.08f);
        p.fill(0xFF000000).setShader(p.grad(0, -ir, 0, ir, Pen.mix(iris, 0xFF000000, .55f), light));
        p.c.drawCircle(0, 0, ir, p.p);
        p.c.drawCircle(0, 0, ir, p.stroke(Pen.mix(iris, 0xFF000000, .7f), 1.4f));
        p.dot(0, 0, ir * .42f, 0xFF120812);
        p.c.restore();
        p.fill(0x59281430);
        p.c.drawRect(-w * 1.2f, -h * 1.3f, w * 1.2f, -h * (.55f - low), p.p);
        p.c.restore();
        // Highlights stay on the same side in both eyes.
        p.dot(look * s - ir * .34f * s, -h * .34f, ir * .27f, 0xFFFFFFFF);
        p.dot(look * s + ir * .34f * s, h * .38f, ir * .13f, 0xD9FFFFFF);
        // The upper lid: thick, tapering, with a flick at the outer corner.
        curve(b, -w * 1.02f, h * .10f, -w * .8f, -h * 1.0f, w * .5f, -h * 1.25f, w * 1.28f, -h * .42f, w * 1.05f, -h * .5f, w * 1.0f, -h * .4f, w * .98f, -h * .22f, w * .5f, -h * .95f, -w * .7f, -h * .78f, -w * 1.02f, h * .10f);
        p.c.drawPath(b, p.fill(LINE));
        p.stroke(LINE, 1.3f).setStrokeCap(Paint.Cap.ROUND);
        b.rewind(); b.moveTo(-w * .4f, h * .86f); b.quadTo(w * .35f, h * 1.12f, w * .82f, h * .42f);
        p.c.drawPath(b, p.p);
        p.stroke(0x8C1A1020, 1.1f).setStrokeCap(Paint.Cap.ROUND);
        b.rewind(); b.moveTo(-w * .6f, -h * 1.22f); b.quadTo(w * .3f, -h * 1.62f, w * 1.05f, -h * .9f);
        p.c.drawPath(b, p.p);
        p.c.restore();
    }

    private static void shut(Pen p, float x, float y, int s, float w, float bow) {
        p.stroke(LINE, 2.8f).setStrokeCap(Paint.Cap.ROUND);
        b.rewind(); b.moveTo(x - s * w, y); b.quadTo(x, y + bow, x + s * w, y - 1);
        p.c.drawPath(b, p.p);
        for (int i = 0; i < 3; i++) p.line(x + s * w * (.45f + .27f * i), y + bow * (.42f - .17f * i), x + s * w * (.62f + .32f * i), y + bow * (.42f - .17f * i) + 4.6f, 1.4f, LINE);
    }

    private static void brow(Pen p, float x, float y, int s, float w, float in, float out, float thick, int col) {
        curve(b, x - s * w, y + in, x - s * w * .3f, y + in * .3f - thick, x + s * w * .5f, y + out - thick, x + s * w, y + out,
                x + s * w * .4f, y + out + thick * .1f, x - s * w * .3f, y + in * .4f + thick * .6f, x - s * w, y + in + thick);
        p.c.drawPath(b, p.fill(col));
    }

    private static void nose(Pen p, int dark) { p.line(2, 21, 4, 25, 1.7f, dark); p.line(4, 25, 0, 26.5f, 1.4f, dark); }

    private static void blush(Pen p, float x, float y, float r, int col) { p.c.save(); p.c.scale(1, .55f); glow(p, -x, y / .55f, r, col); glow(p, x, y / .55f, r, col); p.c.restore(); }

    private static void mouth(Pen p, float w, float bow, int col) {
        p.stroke(col, 2).setStrokeCap(Paint.Cap.ROUND);
        b.rewind(); b.moveTo(-w, 39); b.quadTo(0, 39 + bow, w, 38);
        p.c.drawPath(b, p.p);
    }

    /** An open laugh with teeth and tongue. */
    private static void laugh(Pen p, float w, float deep) {
        curve(b, -w, 34, -w * .5f, 37, w * .5f, 37, w, 33, w * .9f, 33 + deep * 1.2f, -w * .8f, 33 + deep * 1.25f, -w, 34);
        ink(p, b, 0xFF6B1526, 1.9f);
        p.c.save();
        p.c.clipPath(b);
        p.fill(0xFFFFFFFF); p.c.drawRect(-w, 30, w, 34 + deep * .32f, p.p);
        p.fill(0xFFF07A7F); p.c.drawOval(-w * .5f, 33 + deep * .55f, w * .55f, 36 + deep * 1.5f, p.p);
        p.c.restore();
    }

    /** Shine across the crown of the hair. */
    private static void shine(Pen p, Path hair, float y, float w, int col) {
        p.c.save();
        p.c.clipPath(hair);
        b.rewind();
        b.moveTo(-w, y + 12);
        for (int i = 0; i < 8; i++) { float x = -w + 2 * w * (i + 1) / 8, m = 1 - Math.abs(x / w); b.lineTo(x - w / 8, y - 11 * m + (i % 2 == 0 ? 7 : -1)); b.lineTo(x, y + 9 - 15 * m); }
        for (int i = 8; i >= 0; i--) { float x = -w + 2 * w * i / 8, m = 1 - Math.abs(x / w); b.lineTo(x, y + 12 - 11 * m); }
        b.close();
        p.c.drawPath(b, p.fill(col));
        p.c.restore();
    }

    // ---- Samar, who sails by lighthouse ------------------------------------------------------

    static void samar(Pen p) {
        sky(p, 0xFF041226, 0xFF0B3556, 0xFF1F7C8C, 0xFFF3B27A, 0xFF0C3A4E, 0xFF041722);
        for (int i = 0; i < 46; i++) p.dot(rnd(i) * p.W, rnd(i + 60) * p.H * .32f, .5f + .8f * rnd(i + 9), Pen.alpha(0xFFFFFFFF, .25f + .6f * rnd(i + 5)));
        float g = p.H * .60f, k = fit(p);
        glow(p, p.W * .5f, g, 230, 0x73FFC58A);
        // A lighthouse and its two beams, far behind the time.
        float lx = p.W * .84f, ly = p.H * .40f;
        poly(a, lx, ly, -20, ly - 74, -20, ly - 28); p.fill(0xFFFFFFFF).setShader(p.grad(lx, 0, 0, 0, 0x73FFE9B0, 0x00FFE9B0)); p.c.drawPath(a, p.p);
        p.c.drawPath(poly(a, lx - 9, g, lx - 5, ly + 6, lx + 5, ly + 6, lx + 9, g), p.fill(0xFF0A2438));
        p.fill(0xFFFFF0C0); p.c.drawRect(lx - 4, ly - 5, lx + 4, ly + 6, p.p); glow(p, lx, ly, 26, 0xCCFFE3A0);
        Depth.clock(p, p.H * 0.263f, 118 * k, Type.bold, false, 0xFFFFFFFF, Pen.mix(p.t.a, 0xFFFFFFFF, .4f));
        for (int i = 0; i < 4; i++) wave(p, g + i * 26 * k, 14 + i * 5, 74 + i * 16, i * 37, new int[]{0xFF2A8493, 0xFF1A6478, 0xFF10485E, 0xFF0A3145}[i]);
        stand(p, .5f, .565f, 1.42f);
        // Hair behind, blown to the right by the wind.
        locks(a, .16f, -40, -30, -66, 8, -44, 0, -58, 34, -34, 22, 30, 24, 62, 44, 46, 12, 84, 18, 50, -14, 88, -24, 46, -36);
        ink(p, a, 0xFF8E2F3A);
        neck(p, 0xFFE9AE82, 0xFFB9724F);
        // Sailing jacket: high collar, rope toggle, one bright sleeve stripe.
        curve(a, -26, 80, -60, 88, -92, 96, -104, 132, -112, 170, -114, 230, -116, 280, -40, 280, 40, 280, 116, 280, 114, 230, 112, 170, 104, 132, 92, 96, 60, 88, 26, 80, 14, 104, -14, 104, -26, 80);
        shade(p, a, 80, 260, 0xFF2F5FA8, 0xFF10244E);
        inside(p, a, curve(b, 30, 80, 60, 120, 60, 200, 40, 290, 90, 290, 130, 290, 130, 290, 130, 180, 110, 90, 30, 80), 0x59060F30);
        rim(p, a, 2, 2, 0x99FFD9A0, 3);
        ink(p, poly(a, -26, 80, 0, 112, 26, 80, 40, 96, 15, 150, 0, 128, -15, 150, -40, 96), 0xFFFFF1DC);
        ink(p, poly(a, -11, 118, 0, 128, 11, 118, 13, 280, -13, 280), 0xFFC8443C);
        for (int i = 0; i < 3; i++) { p.line(-24, 164 + i * 30, 24, 164 + i * 30, 3.4f, 0xFFF2DDB0); p.dot(-26, 164 + i * 30, 4.6f, 0xFFFFC861); p.dot(26, 164 + i * 30, 4.6f, 0xFFFFC861); }
        ears(p, 0xFFF2BC90, 0xFFB9724F);
        head(p, FACE, 0xFFF6C49A, 0xFFD9946A, 0xB3FFF0D0);
        eye(p, -20, 4, -1, 11.5f, 12, 0xFF1C8E86, 0xFF9CF3DC, 1, 0);
        eye(p, 20, 4, 1, 11.5f, 12, 0xFF1C8E86, 0xFF9CF3DC, 1, 0);
        brow(p, -21, -17, -1, 13, 3, -2, 3.4f, 0xFF8E2F3A); brow(p, 21, -17, 1, 13, 3, -2, 3.4f, 0xFF8E2F3A);
        nose(p, 0xFFB9724F);
        laugh(p, 15, 13);
        // Brass goggles, and the wind in the fringe.
        blush(p, 29, 21, 11, 0x59FF6A50);
        locks(a, .14f, -50, -6, -42, -26, -38, 6, -26, -28, -16, -2, -6, -30, 8, 0, 12, -28, 30, -4, 32, -26, 50, 10, 50, -30, 76, -34, 54, -52, 72, -72, 38, -72, 36, -98, 10, -82, -14, -102, -22, -80, -50, -86, -44, -62, -70, -56, -54, -38, -68, -18);
        shade(p, a, -96, 6, 0xFFFF9E7A, 0xFFC9474E);
        shine(p, a, -52, 46, 0x99FFE6D0);
        rim(p, a, 1.5f, 1.5f, 0x8CFFE2B0, 2.2f);
        p.stroke(LINE, 13); p.c.drawArc(-54, -64, 54, 6, 197, 146, false, p.p);
        p.stroke(0xFF6B3A22, 9.5f); p.c.drawArc(-54, -64, 54, 6, 197, 146, false, p.p);
        for (int s = -1; s <= 1; s += 2) {
            p.dot(s * 19, -59, 16.5f, LINE); p.dot(s * 19, -59, 15, 0xFFE0A446); p.dot(s * 19, -59, 10.8f, LINE);
            p.fill(0xFF000000).setShader(p.grad(0, -70, 0, -48, 0xFFBDF4FF, 0xFF1C5C84)); p.c.drawCircle(s * 19, -59, 9.8f, p.p); p.p.setShader(null);
            p.line(s * 19 - 5, -57, s * 19 + 1, -65, 2.4f, 0xD9FFFFFF);
        }
        p.c.restore();
        floor(p, .84f, 0xF2020C14);
    }

    private static void wave(Pen p, float y, float amp, float len, float shift, int col) {
        a.rewind();
        a.moveTo(-20 - shift, p.H + 10);
        a.lineTo(-20 - shift, y);
        for (float x = -20 - shift; x < p.W + len; x += len) { a.cubicTo(x + len * .3f, y - amp * .1f, x + len * .45f, y - amp, x + len * .74f, y - amp); a.cubicTo(x + len * .60f, y - amp * .55f, x + len * .74f, y, x + len, y); }
        a.lineTo(p.W + len + 40, p.H + 10);
        a.close();
        p.c.drawPath(a, p.fill(col));
        p.c.drawPath(a, p.stroke(0x66D8FFF6, 1.6f));
    }

    // ---- Agnika, keeper of the ember blade ---------------------------------------------------

    static void agnika(Pen p) {
        sky(p, 0xFF0D0308, 0xFF3A0712, 0xFF8E1B1B, 0xFFE8622A, 0xFF2A0710, 0xFF0C0206);
        float k = fit(p), sy = p.H * .43f;
        glow(p, p.W * .5f, sy, 230, 0x99FF7A33);
        p.fill(0xFF000000).setShader(p.grad(0, sy - 128, 0, sy + 128, 0xFFFFD27A, 0xFFE33B22)); p.c.drawCircle(p.W * .5f, sy, 128 * k, p.p); p.p.setShader(null);
        Depth.clock(p, p.H * 0.273f, 122 * k, Type.bold, false, 0xFFFFF8EC, 0xFFFFE0B0);
        for (int i = 0; i < 6; i++) { float x = p.W * (i / 5f), h = (70 + 60 * rnd(i + 3)) * k; p.c.drawPath(poly(a, x - 60, p.H * .72f, x - 14, p.H * .70f - h, x + 12, p.H * .70f - h * .7f, x + 66, p.H * .72f), p.fill(0xFF3A0A14)); }
        p.fill(0xFF1D050C); p.c.drawRect(0, p.H * .715f, p.W, p.H, p.p);
        stand(p, .5f, .545f, 1.40f);
        // The sheathed blade across her back.
        p.c.save(); p.c.rotate(-38, 0, 60);
        p.fill(LINE); p.round(-7, -108, 7, 20, 3, p.p); p.fill(0xFF7A1420); p.round(-5.4f, -106, 5.4f, 20, 2, p.p);
        for (int i = 0; i < 9; i++) ink(p, poly(a, 0, -103 + i * 11, 4.6f, -98 + i * 11, 0, -93 + i * 11, -4.6f, -98 + i * 11), 0xFFF3D9A6, .8f);
        ink(p, curve(a, -20, -4, -20, -12, 20, -12, 20, -4, 20, 4, -20, 4, -20, -4), 0xFFE7A93C);
        p.dot(0, -108, 7, LINE); p.dot(0, -108, 5.4f, 0xFFE7A93C);
        p.c.restore();
        // A long tail of hair that turns to flame at its ends.
        curve(a, 10, -70, 70, -96, 116, -40, 96, 30, 88, 64, 116, 90, 98, 140, 104, 110, 78, 104, 74, 80, 70, 110, 84, 130, 66, 164, 66, 120, 44, 90, 52, 40, 58, 0, 40, -40, 10, -70);
        shade(p, a, -70, 160, 0xFF1C0D1C, 0xFFFF6A24);
        rim(p, a, -2, 2, 0x99FFB45A, 3);
        locks(a, .12f, -42, -30, -60, 40, -46, 26, -50, 72, -30, 40, 30, 40, 50, 72, 46, 26, 60, 40, 42, -30);
        ink(p, a, 0xFF1C0D1C);
        neck(p, 0xFFEDB58E, 0xFFB56A4E);
        curve(a, -24, 82, -56, 92, -84, 98, -94, 130, -102, 170, -104, 230, -106, 280, -40, 280, 40, 280, 106, 280, 104, 230, 102, 170, 94, 130, 84, 98, 56, 92, 24, 82, 10, 100, -10, 100, -24, 82);
        shade(p, a, 84, 250, 0xFF2B2036, 0xFF120A18);
        // Layered shoulder plates.
        for (int s = -1; s <= 1; s += 2) for (int i = 2; i >= 0; i--) {
            curve(a, s * 46, 88 + i * 17, s * 74, 80 + i * 18, s * 112, 98 + i * 20, s * (116 + i * 3), 134 + i * 21, s * 96, 122 + i * 19, s * 66, 114 + i * 17, s * 46, 116 + i * 14, s * 46, 104 + i * 15, s * 46, 96 + i * 16, s * 46, 88 + i * 17);
            shade(p, a, 84 + i * 18, 136 + i * 20, 0xFFC8303A, 0xFF5C0F1E);
            rim(p, a, 0, 1.6f, 0xB3FFC27A, 2.2f);
        }
        ink(p, poly(a, -28, 80, -4, 128, -14, 150, -46, 96), 0xFFF6E3C6); ink(p, poly(a, 30, 80, -8, 146, 4, 160, 48, 96), 0xFFFFF3DC);
        ink(p, curve(a, -60, 206, -30, 196, 30, 196, 60, 206, 62, 220, 62, 230, 60, 240, 30, 250, -30, 250, -60, 240, -62, 230, -62, 220, -60, 206), 0xFFE7A93C);
        ears(p, 0xFFF3C09C, 0xFFB56A4E);
        head(p, FACE, 0xFFFBD0AE, 0xFFE09A76, 0xCCFFD9A0);
        eye(p, -20, 4, -1, 12, 10, 0xFFC8701A, 0xFFFFE07A, 0, .12f);
        eye(p, 20, 4, 1, 12, 10, 0xFFC8701A, 0xFFFFE07A, 0, .12f);
        brow(p, -21, -14, -1, 13, 5, -4, 2.6f, 0xFF1C0D1C); brow(p, 21, -14, 1, 13, 5, -4, 2.6f, 0xFF1C0D1C);
        nose(p, 0xFFB56A4E); mouth(p, 7, 1.5f, 0xFF8E3038); blush(p, 28, 22, 11, 0x59FF6A50);
        // Straight fringe, long side locks with ember tips.
        locks(a, .08f, -47, 6, -46, -22, -36, 2, -30, -24, -18, 0, -12, -26, 2, 6, 6, -26, 20, 0, 26, -24, 38, 4, 44, -22, 49, 10, 54, -30, 50, -62, 26, -80, 0, -84, -26, -80, -50, -62, -54, -30);
        shade(p, a, -84, 10, 0xFF2A1426, 0xFF4A1524);
        shine(p, a, -44, 48, 0x73FF8A5A);
        rim(p, a, 1.5f, 1.5f, 0x99FFB45A, 2.2f);
        for (int s = -1; s <= 1; s += 2) {
            curve(a, s * 44, -30, s * 58, 0, s * 54, 40, s * 58, 78, s * 48, 66, s * 40, 40, s * 42, 14, s * 44, 0, s * 42, -16, s * 44, -30);
            shade(p, a, -20, 78, 0xFF2A1426, 0xFFF0542A);
        }
        // A flame-shaped comb.
        ink(p, curve(a, 30, -74, 26, -92, 40, -96, 38, -114, 52, -100, 58, -92, 52, -72, 44, -68, 36, -68, 30, -74), 0xFFE7A93C);
        p.c.drawPath(curve(a, 37, -76, 35, -86, 42, -90, 43, -98, 50, -88, 50, -78, 45, -74, 41, -73, 38, -74, 37, -76), p.fill(0xFFFFF0B8));
        p.c.restore();
        embers(p, 34, 0xFFFFB04A);
        floor(p, .84f, 0xF2070103);
    }

    private static void embers(Pen p, int n, int col) {
        for (int i = 0; i < n; i++) {
            float x = rnd(i + 11) * p.W, y = p.H * (.16f + .8f * rnd(i + 77)), r = .8f + 1.8f * rnd(i + 31);
            glow(p, x, y, r * 4.5f, Pen.alpha(col, .45f)); p.dot(x, y, r, Pen.mix(col, 0xFFFFFFFF, .5f));
        }
    }

    // ---- Megh, faster than the storm ---------------------------------------------------------

    static void megh(Pen p) {
        sky(p, 0xFF050414, 0xFF17133F, 0xFF3A2C7A, 0xFF6A55B8, 0xFF15103A, 0xFF05040F);
        float k = fit(p);
        for (int i = 0; i < 9; i++) cloud(p, p.W * rnd(i + 21), p.H * (.06f + .5f * rnd(i + 4)), 50 + 60 * rnd(i + 8), Pen.alpha(0xFF8F7EE0, .13f + .10f * rnd(i)));
        bolt(p, p.W * .15f, p.H * .06f, p.H * .52f, 5); bolt(p, p.W * .88f, p.H * .10f, p.H * .44f, 12);
        Depth.clock(p, p.H * 0.263f, 122 * k, Type.bold, false, 0xFFFFFFFF, Pen.mix(p.t.a, 0xFFFFFFFF, .3f));
        for (int i = 0; i < 6; i++) cloud(p, p.W * (i / 5f), p.H * (.70f + .03f * rnd(i + 2)), 90, 0xFF221A55);
        stand(p, .5f, .555f, 1.42f);
        // The long scarf, caught by the wind.
        curve(a, 20, 84, 70, 70, 96, 100, 150, 60, 146, 84, 160, 96, 196, 88, 150, 130, 100, 128, 60, 118, 40, 112, 24, 104, 20, 84);
        shade(p, a, 60, 130, 0xFFFFD23F, 0xFFE07A12);
        locks(a, .14f, -44, -20, -70, 14, -46, 12, -56, 40, -30, 28, 30, 28, 56, 40, 46, 12, 70, 14, 44, -20);
        ink(p, a, 0xFF0D1730);
        neck(p, 0xFFB98262, 0xFF7E4C3C);
        curve(a, -30, 86, -60, 92, -88, 98, -98, 132, -106, 170, -108, 230, -110, 280, -40, 280, 40, 280, 110, 280, 108, 230, 106, 170, 98, 132, 88, 98, 60, 92, 30, 86, 10, 100, -10, 100, -30, 86);
        shade(p, a, 86, 250, 0xFF33407E, 0xFF10143A);
        rim(p, a, -2.4f, 2, 0xB37DE8FF, 3);
        ink(p, poly(a, 4, 140, 26, 140, 14, 172, 30, 172, -10, 226, 2, 186, -14, 186), 0xFF7DE8FF);
        for (int s = -1; s <= 1; s += 2) { p.line(s * 60, 100, s * 44, 270, 6.5f, LINE); p.line(s * 60, 100, s * 44, 270, 4, 0xFF6C7BD0); }
        curve(a, -44, 74, -30, 66, 26, 64, 44, 72, 56, 84, 52, 104, 34, 110, 10, 118, -20, 118, -40, 108, -56, 100, -54, 84, -44, 74);
        shade(p, a, 66, 116, 0xFFFFDA55, 0xFFE8861A);
        for (int i = 0; i < 3; i++) { b.rewind(); b.moveTo(-42 + i * 8, 82 + i * 9); b.quadTo(4, 92 + i * 11, 44 - i * 6, 78 + i * 10); p.c.drawPath(b, p.stroke(0x8C8A3A08, 1.6f)); }
        ears(p, 0xFFC08A68, 0xFF7E4C3C);
        head(p, FACE, 0xFFCF9A76, 0xFF9C6450, 0xB37DE8FF);
        eye(p, -20, 4, -1, 12, 9.4f, 0xFF1F7FD0, 0xFFA8F6FF, 1.5f, .1f); eye(p, 20, 4, 1, 12, 9.4f, 0xFF1F7FD0, 0xFFA8F6FF, 1.5f, .1f);
        brow(p, -21, -13, -1, 14, 5, -4, 3.2f, 0xFF1A2850); brow(p, 21, -15, 1, 14, 3, -6, 3.2f, 0xFF1A2850);
        nose(p, 0xFF7E4C3C);
        b.rewind(); b.moveTo(-8, 40); b.quadTo(4, 43, 13, 34); p.stroke(0xFF5C2A28, 2.2f).setStrokeCap(Paint.Cap.ROUND); p.c.drawPath(b, p.p);
        // Lilac hair swept hard to one side, shaved short on the other.
        locks(a, .13f, 47, -4, 40, -24, 30, -2, 16, -26, 10, 6, -6, -24, -16, 4, -26, -24, -44, 14, -48, -20, -76, 2, -58, -34, -92, -36, -60, -56, -84, -78, -44, -74, -48, -104, -16, -84, 2, -108, 16, -82, 40, -84, 48, -58, 54, -30);
        shade(p, a, -104, 14, 0xFF24376E, 0xFF1FA3B8);
        shine(p, a, -52, 48, 0x8C9FE8FF);
        rim(p, a, -1.6f, 1.6f, 0xB37DE8FF, 2.4f);
        p.dot(49, 20, 3.6f, LINE); p.dot(49, 20, 2.4f, 0xFF7DE8FF);
        p.c.restore();
        floor(p, .84f, 0xF2030210);
    }

    private static void cloud(Pen p, float x, float y, float w, int col) {
        p.fill(col);
        p.c.drawCircle(x, y, w * .40f, p.p); p.c.drawCircle(x - w * .42f, y + w * .12f, w * .28f, p.p); p.c.drawCircle(x + w * .45f, y + w * .10f, w * .31f, p.p);
        p.round(x - w * .7f, y + w * .08f, x + w * .76f, y + w * .41f, w * .16f, p.p);
    }

    private static void bolt(Pen p, float x, float y0, float y1, int seed) {
        a.rewind(); a.moveTo(x, y0);
        int n = 9;
        for (int i = 1; i <= n; i++) {
            float px = x + (rnd(seed + i * 3) - .5f) * 56, py = y0 + (y1 - y0) * i / n;
            a.lineTo(px, py);
            if (i == 4 || i == 6) { a.lineTo(px + (rnd(seed + i) - .5f) * 90, py + 44); a.moveTo(px, py); }
        }
        for (int i = 0; i < 3; i++) { Paint s = p.stroke(new int[]{0x267DE8FF, 0x737DE8FF, 0xFFF2FDFF}[i], new float[]{13, 5, 1.8f}[i]); s.setStrokeJoin(Paint.Join.ROUND); p.c.drawPath(a, s); }
    }

    // ---- Gopu, champion of the rooftop kites -------------------------------------------------

    static void gopu(Pen p) {
        sky(p, 0xFF1C2C6E, 0xFF5A53A8, 0xFFE87E8C, 0xFFFFC27A, 0xFF7E3A58, 0xFF25122E);
        float k = fit(p);
        glow(p, p.W * .5f, p.H * .55f, 220, 0x73FFE3A0);
        kite(p, p.W * .17f, p.H * .10f, 24, -18, 0xFFFF5B4A, 0xFFFFD23F); kite(p, p.W * .86f, p.H * .16f, 17, 24, 0xFF35C2AE, 0xFFFFF3DC); kite(p, p.W * .62f, p.H * .065f, 12, 8, 0xFFB07CFF, 0xFFFFD23F);
        Depth.clock(p, p.H * 0.268f, 118 * k, Type.bold, false, 0xFFFFFFFF, 0xFFFFF0C8);
        for (int i = 0; i < 7; i++) { float x = p.W * i / 6.2f - 20, t = p.H * (.60f + .05f * rnd(i + 6)); p.fill(0xFF6E3558); p.c.drawRect(x, t, x + 58, p.H, p.p); p.line(x + 14, t, x + 14, t - 24, 1.6f, 0xFF6E3558); p.line(x + 7, t - 19, x + 21, t - 19, 1.4f, 0xFF6E3558); p.fill(0xCCFFD58A); p.c.drawRect(x + 24, t + 14, x + 33, t + 26, p.p); }
        stand(p, .5f, .575f, 1.45f);
        // The kite held over one shoulder.
        p.c.save(); p.c.translate(82, 34); p.c.rotate(20); kite(p, 0, 0, 58, 0, 0xFF2FB8E8, 0xFFFFF3DC); p.c.restore();
        neck(p, 0xFFC98A62, 0xFF8E5238);
        curve(a, -26, 74, -52, 80, -72, 90, -80, 124, -88, 170, -90, 230, -90, 280, -30, 280, 30, 280, 90, 280, 90, 230, 88, 170, 80, 124, 72, 90, 52, 80, 26, 74, 14, 88, -14, 88, -26, 74);
        shade(p, a, 76, 250, 0xFF46B34E, 0xFF14603C);
        inside(p, a, curve(b, 30, 70, 56, 110, 50, 200, 30, 290, 80, 290, 120, 290, 120, 290, 120, 180, 100, 80, 30, 70), 0x4D06302A);
        p.c.save(); p.c.clipPath(a);
        for (int i = 0; i < 2; i++) { b.rewind(); b.moveTo(-92, 150 + i * 26); b.quadTo(0, 168 + i * 26, 92, 150 + i * 26); p.c.drawPath(b, p.stroke(0xFFFFF3DC, 7)); }
        p.c.restore();
        curve(a, -34, 74, -20, 98, 20, 98, 34, 74, 44, 84, 40, 100, 22, 108, 8, 114, -8, 114, -22, 108, -40, 100, -44, 84, -34, 74); ink(p, a, 0xFF2E8C46);
        for (int s = -1; s <= 1; s += 2) ink(p, curve(a, s * 49, -8, s * 66, -16, s * 66, 16, s * 50, 20, s * 48, 10, s * 48, 0, s * 49, -8), 0xFFD8976C);
        head(p, ROUND, 0xFFE8A97C, 0xFFC47E56, 0xB3FFE6B8);
        blush(p, 34, 26, 15, 0x8CFF6A50);
        eye(p, -19, 5, -1, 11, 12.5f, 0xFF5A2F1C, 0xFFD69A5A, -1, 0); eye(p, 19, 5, 1, 11, 12.5f, 0xFF5A2F1C, 0xFFD69A5A, -1, 0);
        brow(p, -20, -20, -1, 10, 1, -3, 2.4f, 0xFF3A2016); brow(p, 20, -23, 1, 10, 0, -2, 2.4f, 0xFF3A2016);
        p.arc(1, 21, 4.4f, 20, 140, 2, 0xFF9A5A3C);
        laugh(p, 18, 13);
        p.fill(0xFF6B1526); p.c.drawRect(2, 35.5f, 7.5f, 39, p.p); // the tooth that is on its way
        for (int s = -1; s <= 1; s += 2) { p.c.drawCircle(s * 20, 5, 19, p.stroke(LINE, 5)); p.c.drawCircle(s * 20, 5, 19, p.stroke(0xFFFF7A3C, 2.6f)); p.arc(s * 20, 5, 14.5f, 200, 50, 2, 0xB3FFFFFF); }
        p.arc(0, 4, 4, 200, 140, 3, LINE);
        // A cloud of curls.
        float[][] c = {{-46, -30, 15}, {-54, -48, 17}, {-42, -68, 19}, {-20, -82, 21}, {6, -87, 22}, {30, -78, 20}, {48, -60, 18}, {54, -40, 16}, {46, -26, 12}, {-28, -46, 17}, {-6, -52, 18}, {18, -50, 17}, {36, -44, 14}, {0, -68, 20}};
        a.rewind();
        for (float[] q : c) a.addCircle(q[0], q[1], q[2], Path.Direction.CW);
        p.c.drawPath(a, p.stroke(LINE, 3.6f));
        p.fill(0xFF000000).setShader(p.grad(0, -108, 0, -24, 0xFF7A4426, 0xFF3A1C14)); p.c.drawPath(a, p.p); p.p.setShader(null);
        for (float[] q : c) { p.arc(q[0], q[1], q[2] * .62f, 150, 200, 2, 0x73241008); p.arc(q[0] - 1, q[1] - 1, q[2] * .74f, 205, 70, 2.2f, 0x8CFFC890); }
        p.c.restore();
        floor(p, .84f, 0xF20E0512);
    }

    private static void kite(Pen p, float x, float y, float r, float turn, int one, int two) {
        p.c.save(); p.c.translate(x, y); p.c.rotate(turn);
        ink(p, poly(a, 0, -r, r * .84f, 0, 0, r * 1.05f, -r * .84f, 0), one, 1.4f);
        p.c.drawPath(poly(a, 0, -r, r * .84f, 0, 0, 0), p.fill(two)); p.c.drawPath(poly(a, 0, 0, 0, r * 1.05f, -r * .84f, 0), p.fill(two));
        p.line(0, -r, 0, r * 1.05f, 1.2f, LINE); p.arc(0, r * .75f, r * 1.13f, 222, 96, 1.2f, LINE);
        ink(p, poly(a, 0, r, r * .26f, r * 1.42f, -r * .26f, r * 1.42f), one, 1.2f);
        b.rewind(); b.moveTo(0, r * 1.42f); b.cubicTo(r * .6f, r * 2, -r * .6f, r * 2.4f, r * .3f, r * 3.2f); p.c.drawPath(b, p.stroke(0xB3FFFFFF, 1));
        p.c.restore();
    }

    // ---- Chandrika, who folds the moonlight --------------------------------------------------

    static void chandrika(Pen p) {
        sky(p, 0xFF040818, 0xFF101C48, 0xFF2C3E86, 0xFF7C7CC8, 0xFF161A44, 0xFF050716);
        float k = fit(p), my = p.H * .36f;
        for (int i = 0; i < 80; i++) p.dot(rnd(i) * p.W, rnd(i + 200) * p.H * .7f, .4f + rnd(i + 90), Pen.alpha(0xFFFFFFFF, .2f + .7f * rnd(i + 40)));
        glow(p, p.W * .5f, my, 240, 0x80C8D4FF);
        p.fill(0xFF000000).setShader(p.grad(0, my - 140 * k, 0, my + 140 * k, 0xFF6D7CD8, 0xFF38459A)); p.c.drawCircle(p.W * .5f, my, 142 * k, p.p); p.p.setShader(null);
        for (float[] q : new float[][]{{-60, -70, 20}, {50, -86, 13}, {84, 10, 22}, {-96, 16, 15}, {-20, 60, 18}}) p.dot(p.W * .5f + q[0] * k, my + q[1] * k, q[2] * k, 0x33222C78);
        Depth.clock(p, p.H * 0.283f, 122 * k, Type.rozha, false, 0xFFFFFFFF, 0xFFD8DEFF);
        stand(p, .5f, .56f, 1.40f);
        // Hair that falls past the screen's edge.
        curve(a, -40, -40, -78, 0, -58, 60, -92, 120, -116, 170, -86, 220, -110, 290, -50, 290, 50, 290, 110, 290, 86, 220, 116, 170, 92, 120, 58, 60, 78, 0, 40, -40, 20, -60, -20, -60, -40, -40);
        shade(p, a, -40, 280, 0xFFB9BEF0, 0xFF565CA8);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) { b.rewind(); b.moveTo(s * (46 + i * 4), 10 + i * 20); b.cubicTo(s * (52 + i * 6), 70 + i * 10, s * (80 + i * 4), 130, s * (72 + i * 9), 280); p.c.drawPath(b, p.stroke(0x59303678, 1.6f)); }
        neck(p, 0xFFF3CDB8, 0xFFB98A92);
        curve(a, -22, 84, -52, 92, -74, 98, -84, 130, -92, 170, -96, 230, -98, 280, -40, 280, 40, 280, 98, 280, 96, 230, 92, 170, 84, 130, 74, 98, 52, 92, 22, 84, 10, 102, -10, 102, -22, 84);
        shade(p, a, 84, 250, 0xFFF4F1FF, 0xFF6E78C4);
        inside(p, a, curve(b, 26, 80, 50, 130, 44, 200, 26, 290, 80, 290, 130, 290, 130, 290, 130, 180, 100, 90, 26, 80), 0x59404A9C);
        p.arc(0, 78, 34, 20, 140, 3.4f, 0xFFE6BE62); p.arc(0, 80, 46, 28, 124, 1.8f, 0xFFE6BE62);
        p.dot(0, 116, 7.5f, LINE); p.dot(0, 116, 6, 0xFF7DE8FF); p.dot(-2, 114, 2, 0xFFFFFFFF);
        ears(p, 0xFFF9D9C6, 0xFFB98A92);
        head(p, FACE, 0xFFFFE6D6, 0xFFDDB2B8, 0xCCFFFFFF);
        shut(p, -20, 6, -1, 12, 8); shut(p, 20, 6, 1, 12, 8);
        brow(p, -21, -14, -1, 12, -1, 1, 1.8f, 0xFF7C80C0); brow(p, 21, -14, 1, 12, -1, 1, 1.8f, 0xFF7C80C0);
        nose(p, 0xFFB98A92); mouth(p, 6.5f, 5, 0xFFB0505E); blush(p, 28, 21, 13, 0x73FF7A8C);
        for (int s = -1; s <= 1; s += 2) { p.line(s * 50, 18, s * 50, 30, 1.2f, 0xFFE6BE62); p.arc(s * 50, 36, 6, 300, 300, 2, 0xFFE6BE62); }
        // Parted in the middle and swept to both sides.
        locks(a, .20f, 0, -46, -24, -14, -30, -22, -52, 26, -50, -12, -66, 6, -56, -40, -50, -70, -28, -90, 0, -98, 28, -90, 50, -70, 56, -40, 66, 6, 50, -12, 52, 26, 30, -22, 24, -14);
        shade(p, a, -98, 20, 0xFFF3F3FF, 0xFFA3A9E4);
        shine(p, a, -56, 46, 0xD9FFFFFF);
        // A thin silver band with three drops.
        p.stroke(LINE, 4.4f); p.c.drawArc(-52, -66, 52, -14, 200, 140, false, p.p); p.stroke(0xFFE6BE62, 2.4f); p.c.drawArc(-52, -66, 52, -14, 200, 140, false, p.p);
        for (int i = -1; i <= 1; i++) { float y = -64 + Math.abs(i) * 3; ink(p, curve(a, i * 15, y, i * 15 - 7, y + 10, i * 15 - 5, y + 17, i * 15, y + 17, i * 15 + 5, y + 17, i * 15 + 7, y + 10, i * 15, y), i == 0 ? 0xFF7DE8FF : 0xFFEFEAFF, 1.3f); }
        p.c.restore();
        for (int i = 0; i < 16; i++) { p.c.save(); p.c.translate(rnd(i + 14) * p.W, p.H * (.12f + .8f * rnd(i + 33))); p.c.rotate(rnd(i) * 360); float s = 3 + 5 * rnd(i + 70); p.c.drawPath(curve(a, 0, -s, s, -s * .4f, s * .7f, s, 0, s, -s * .7f, s, -s, -s * .4f, 0, -s), p.fill(0xCCDDE2FF)); p.c.restore(); }
        floor(p, .84f, 0xF2040514);
    }

    // ---- Vajra, the last watchman of the city ------------------------------------------------

    static void vajra(Pen p) {
        sky(p, 0xFF020A0E, 0xFF06262E, 0xFF0E5A5C, 0xFF1D8E7E, 0xFF06262C, 0xFF02080B);
        float k = fit(p);
        for (int i = 0; i < 12; i++) { float x = p.W * i / 11f - 18, t = p.H * (.36f + .16f * rnd(i + 50)); p.fill(0xFF0A3C42); p.c.drawRect(x, t, x + 34, p.H, p.p); for (int r = 0; r < 12; r++) if (rnd(i * 13 + r) > .55f) { p.fill(0x8C7DFFD8); p.c.drawRect(x + 6 + 12 * (r % 2), t + 8 + r * 13, x + 12 + 12 * (r % 2), t + 12 + r * 13, p.p); } }
        Depth.clock(p, p.H * 0.273f, 122 * k, Type.bold, false, 0xFFFFFFFF, Pen.mix(p.t.a, 0xFFFFFFFF, .35f));
        stand(p, .5f, .55f, 1.42f);
        for (int s = -1; s <= 1; s += 2) { // shoulder blocks
            poly(a, s * 40, 92, s * 84, 66, s * 132, 78, s * 146, 132, s * 134, 280, s * 50, 280);
            shade(p, a, 66, 270, 0xFFDCE7EA, 0xFF56707A); rim(p, a, -s * 1.8f, 2, 0xD9FFFFFF, 2.4f);
            ink(p, poly(a, s * 92, 84, s * 126, 90, s * 134, 126, s * 98, 118), 0xFFF2A23A);
            p.line(s * 70, 150, s * 134, 158, 2, 0xFF24363E); p.line(s * 66, 200, s * 134, 206, 2, 0xFF24363E);
        }
        poly(a, -34, 60, 34, 60, 52, 104, 46, 280, -46, 280, -52, 104); shade(p, a, 60, 260, 0xFF31474F, 0xFF101C22);
        for (int i = 0; i < 3; i++) p.line(-24, 70 + i * 9, 24, 70 + i * 9, 3, 0xFF0B1418);
        poly(a, -58, 108, 0, 128, 58, 108, 64, 190, 0, 226, -64, 190); shade(p, a, 108, 226, 0xFFEFF6F7, 0xFF7C98A2); rim(p, a, 0, 2, 0xFFFFFFFF, 2);
        glow(p, 0, 168, 44, 0xB34DFFC8); p.dot(0, 168, 17, LINE); p.dot(0, 168, 14.5f, 0xFF167A66); p.dot(0, 168, 10, 0xFF6BFFD6); p.dot(0, 168, 5, 0xFFFFFFFF);
        // Helmet: a tall crest, cheek guards and one bar of light for a gaze.
        for (int s = -1; s <= 1; s += 2) { p.dot(s * 57, -12, 19, LINE); p.dot(s * 57, -12, 17.4f, 0xFFF2A23A); p.dot(s * 57, -12, 10, 0xFF8A4A12); p.dot(s * 57, -12, 5, 0xFF6BFFD6); poly(a, s * 44, -20, s * 62, -14, s * 60, 34, s * 42, 46); shade(p, a, -20, 46, 0xFF6E8790, 0xFF2A3D45); }
        curve(a, 0, -78, -34, -78, -54, -56, -54, -20, -54, 14, -44, 34, -28, 56, -16, 66, 16, 66, 28, 56, 44, 34, 54, 14, 54, -20, 54, -56, 34, -78, 0, -78);
        shade(p, a, -78, 60, 0xFFF6FBFC, 0xFF8AA4AE);
        inside(p, a, curve(b, 14, -84, 26, -40, 26, 20, 8, 70, 60, 70, 70, -20, 60, -84, 40, -90, 30, -90, 14, -84), 0x59324C58);
        rim(p, a, 1.8f, 1.8f, 0xFFFFFFFF, 2.4f);
        ink(p, curve(a, -34, -62, -30, -96, 30, -96, 34, -62, 20, -72, -20, -72, -34, -62), 0xFFF2A23A);
        for (int i = -2; i <= 2; i++) p.line(i * 9, -84 + Math.abs(i) * 2, i * 10, -73 + Math.abs(i) * 1.5f, 2, 0xFF8A4A12);
        p.dot(0, -46, 9, LINE); p.dot(0, -46, 7, 0xFF6BFFD6); p.dot(-2, -48, 2.4f, 0xFFFFFFFF);
        poly(a, -46, -14, 0, -24, 46, -14, 42, 14, 10, 8, 0, 18, -10, 8, -42, 14); ink(p, a, 0xFF07161A, 2);
        glow(p, 0, -2, 60, 0x664DFFC8);
        for (int s = -1; s <= 1; s += 2) { poly(b, s * 9, -7, s * 40, -9, s * 36, 6, s * 13, 2); p.c.drawPath(b, p.fill(0xFF5CFFD2)); poly(b, s * 14, -5, s * 34, -6, s * 32, 0, s * 16, -1); p.c.drawPath(b, p.fill(0xFFF0FFFA)); }
        poly(a, -20, 26, 0, 32, 20, 26, 14, 52, -14, 52); ink(p, a, 0xFF3C525B);
        for (int i = -1; i <= 1; i++) p.line(i * 7, 35, i * 6, 48, 2, 0xFF101C22);
        p.line(-34, -40, -50, -28, 2, 0xFF56707A); p.line(34, -40, 50, -28, 2, 0xFF56707A);
        p.c.restore();
        floor(p, .84f, 0xF2010708);
    }

    // ---- Roshan, who carries the lamp ---------------------------------------------------------

    /** How far below the middle of his face the lamp's wick sits. */
    static final float WICK = 122;

    static void roshan(Pen p) {
        sky(p, 0xFF070312, 0xFF1E0E33, 0xFF5A2140, 0xFFB4502F, 0xFF240D22, 0xFF08030C);
        float k = fit(p);
        for (int i = 0; i < 24; i++) lantern(p, p.W * rnd(i + 5), p.H * (.05f + .62f * rnd(i + 45)), 3 + 9 * rnd(i + 71));
        Depth.clock(p, p.H * 0.250f, 122 * k, Type.bold, false, 0xFFFFFFFF, 0xFFFFE2B0);
        stand(p, .5f, .535f, 1.38f);
        hero(p, 1);
        lamp(p, 1, 0, 1);
        p.c.restore();
        floor(p, .88f, 0xF2050208);
    }

    private static void lantern(Pen p, float x, float y, float r) {
        glow(p, x, y, r * 3.4f, 0x80FF9A3A);
        curve(a, x - r * .6f, y + r, x - r, y - r * .2f, x - r * .8f, y - r * 1.2f, x, y - r * 1.2f, x + r * .8f, y - r * 1.2f, x + r, y - r * .2f, x + r * .6f, y + r);
        p.fill(0xFF000000).setShader(p.grad(0, y - r, 0, y + r, 0xFFE8622A, 0xFFFFE09A)); p.c.drawPath(a, p.p); p.p.setShader(null);
    }

    /** light is how much the flame in his hands lights him, 0 to 1. */
    static void hero(Pen p, float light) {
        int warm = Pen.alpha(0xFFFFB45A, .25f + .6f * light);
        locks(a, .15f, -44, -26, -74, -6, -48, 0, -66, 28, -38, 20, -40, 44, 40, 44, 38, 20, 66, 28, 48, 0, 74, -6, 44, -26);
        ink(p, a, 0xFF141B42);
        neck(p, 0xFFD89A70, 0xFF9A5A44);
        // A plum bandhgala with a gold placket and a shawl thrown over one shoulder.
        curve(a, -26, 82, -58, 90, -90, 96, -102, 134, -112, 176, -116, 240, -118, 290, -40, 290, 40, 290, 118, 290, 116, 240, 112, 176, 102, 134, 90, 96, 58, 90, 26, 82, 12, 92, -12, 92, -26, 82);
        shade(p, a, 82, 270, 0xFF7C2350, 0xFF2C0C28);
        rim(p, a, 2, 2, Pen.alpha(0xFFFFB45A, .5f), 2.6f);
        ink(p, poly(a, -24, 70, 0, 84, 24, 70, 30, 92, 0, 106, -30, 92), 0xFF9A2F5E); p.line(-27, 82, 0, 96, 2, 0xFFFFC861); p.line(27, 82, 0, 96, 2, 0xFFFFC861);
        curve(a, 34, 80, 70, 82, 100, 92, 110, 130, 90, 190, 40, 240, 0, 292, -36, 292, -50, 292, -62, 292, -10, 230, 40, 160, 34, 80);
        shade(p, a, 80, 290, 0xFFF0B23C, 0xFF9A4A1A);
        for (int i = 0; i < 3; i++) { b.rewind(); b.moveTo(50 + i * 16, 88 + i * 4); b.cubicTo(60 + i * 14, 150, 20 + i * 14, 220, -34 + i * 12, 288); p.c.drawPath(b, p.stroke(0x73702E10, 1.8f)); }
        ears(p, 0xFFE2A67C, 0xFF9A5A44);
        head(p, FACE, 0xFFEDB48A, 0xFFC67F5C, 0);
        // The lamp lights the face from below.
        p.c.save(); p.c.clipPath(FACE); glow(p, 0, 74, 92, Pen.alpha(0xFFFFC46A, .75f * light)); p.c.restore();
        eye(p, -20, 4, -1, 11.6f, 11, 0xFFA8561A, 0xFFFFD87A, 0, .05f); eye(p, 20, 4, 1, 11.6f, 11, 0xFFA8561A, 0xFFFFD87A, 0, .05f);
        brow(p, -21, -16, -1, 14, 3, -3, 3.4f, 0xFF141B42); brow(p, 21, -16, 1, 14, 3, -3, 3.4f, 0xFF141B42);
        nose(p, 0xFF9A5A44); mouth(p, 10, 6, 0xFF7A2A2C); p.line(10, 38, 12, 36, 2, 0xFF7A2A2C);
        locks(a, .13f, -49, 4, -44, -22, -34, 6, -26, -26, -12, 2, -4, -30, 10, 8, 14, -28, 28, 2, 32, -26, 48, 10, 50, -28, 74, -26, 56, -48, 80, -66, 46, -68, 50, -98, 20, -80, 8, -112, -10, -82, -38, -100, -36, -72, -72, -76, -52, -50, -74, -30, -52, -28);
        shade(p, a, -108, 8, 0xFF3C55B4, 0xFF161E50);
        shine(p, a, -54, 48, 0x80A8C4FF);
        rim(p, a, 0, -1.8f, warm, 2.4f);
        p.line(0, -27, 0, -19, 3.4f, 0xFFE23B2E); p.dot(0, -13.5f, 1.8f, 0xFFFFC861);
        hands(p, light);
    }

    /** Cuffs, then two cupped hands; the lamp stands in them. */
    static void hands(Pen p, float light) {
        int warm = Pen.alpha(0xFFFFB45A, .25f + .6f * light);
        for (int s = -1; s <= 1; s += 2) {
            curve(a, s * 116, 292, s * 104, 236, s * 84, 196, s * 54, 178, s * 40, 190, s * 32, 200, s * 30, 212, s * 50, 236, s * 62, 262, s * 66, 292, s * 84, 292, s * 100, 292, s * 116, 292);
            shade(p, a, 176, 290, 0xFF8E2A5A, 0xFF35102E); rim(p, a, 0, 2, warm, 2.6f);
            p.line(s * 54, 181, s * 31, 210, 5.6f, LINE); p.line(s * 54, 181, s * 31, 210, 3.6f, 0xFFFFC861);
        }
        for (int s = -1; s <= 1; s += 2) {
            curve(a, s * 48, 188, s * 56, 172, s * 58, 156, s * 50, 144, s * 45, 139, s * 40, 145, s * 42, 156, s * 38, 166, s * 24, 172, s * -2, 174, s * -4, 184, s * -4, 194, s * 2, 200, s * 16, 208, s * 34, 206, s * 48, 188);
            shade(p, a, 140, 206, Pen.mix(0xFFEDB48A, 0xFFFFE0A8, light * .8f), 0xFFC67F5C);
            for (int i = 0; i < 3; i++) p.line(s * 4, 181 + i * 6.5f, s * (24 - i * 3), 180 + i * 7.5f, 1.4f, 0xFF9A5A44);
        }
    }

    static final Lotus FLAME = new Lotus();

    /** The clay lamp in his hands. flame 0 to 1, lean in degrees. */
    static void lamp(Pen p, float flame, float lean, float a1) {
        if (flame > 0) FLAME.halo(p.c, WICK - 10, 118 * Math.min(1.2f, flame), .85f * a1);
        curve(a, -38, 142, -20, 149, 20, 149, 38, 142, 34, 162, 18, 175, 0, 175, -18, 175, -34, 162, -38, 142); shade(p, a, 142, 175, 0xFFE8873C, 0xFF7A2A16);
        curve(a, -38, 142, -26, 134, 26, 134, 38, 142, 24, 150, -24, 150, -38, 142); ink(p, a, 0xFFFFB45C);
        curve(a, -29, 142, -18, 137.5f, 18, 137.5f, 29, 142, 18, 146.5f, -18, 146.5f, -29, 142); p.c.drawPath(a, p.fill(0xFF5C2410));
        for (int i = -2; i <= 2; i++) p.dot(i * 11, 157 - Math.abs(i) * 1.6f, 2.2f, 0xFFFFE2A0);
        p.line(0, 142, 0, WICK + 9, 3, 0xFFFFF0D8);
        if (flame > 0) { p.c.save(); p.c.translate(0, WICK + 26); p.c.scale(.62f, .62f); FLAME.flame(p.c, flame, lean, 1, a1); p.c.restore(); }
    }

    // ---- Toli: the whole crew on one hill ----------------------------------------------------

    static void toli(Pen p) {
        sky(p, 0xFF0B0A2A, 0xFF43206A, 0xFFC4467A, 0xFFFF9A5A, 0xFFFFD08A, 0xFF2A0F34);
        float k = fit(p), y = p.H * .62f;
        for (int i = 0; i < 40; i++) p.dot(rnd(i) * p.W, rnd(i + 80) * p.H * .25f, .5f + .8f * rnd(i + 3), Pen.alpha(0xFFFFFFFF, .6f * rnd(i + 7)));
        glow(p, p.W * .5f, y - 20, 260, 0x99FFE0A0);
        p.fill(0xFF000000).setShader(p.grad(0, y - 160 * k, 0, y + 100, 0xFFFFF6D0, 0xFFFF8A4A)); p.c.drawCircle(p.W * .5f, y - 30 * k, 132 * k, p.p); p.p.setShader(null);
        Depth.clock(p, p.H * .25f, 118 * k, Type.bold, false, 0xFFFFFFFF, 0xFFFFF3DC);
        for (int i = 0; i < 6; i++) cloud(p, p.W * (.05f + i * .19f), y + 34 + 12 * rnd(i), 74, 0x8CFFB08A);
        a.rewind(); a.moveTo(-10, p.H); a.lineTo(-10, p.H * .85f); a.cubicTo(p.W * .25f, p.H * .77f, p.W * .75f, p.H * .77f, p.W + 10, p.H * .85f); a.lineTo(p.W + 10, p.H); a.close();
        Path hill = new Path(a);
        // Six backs against the sun, each known by its outline.
        figure(p, .11f, .835f, 1.36f * k, 0); figure(p, .285f, .818f, 1.5f * k, 1); figure(p, .74f, .818f, 1.52f * k, 3); figure(p, .90f, .835f, 1.5f * k, 4);
        figure(p, .46f, .805f, 2.0f * k, 2); figure(p, .62f, .815f, 1.02f * k, 5);
        p.fill(0xFF000000).setShader(p.grad(0, p.H * .78f, 0, p.H, 0xFF240C30, 0xFF07030C)); p.c.drawPath(hill, p.p); p.p.setShader(null);
        p.c.drawPath(hill, p.stroke(0xB3FFB27A, 1.6f));
        for (int i = 0; i < 60; i++) { float x = p.W * i / 59f, u = x / p.W, hy = p.H * (.85f - .06f * 4 * u * (1 - u)); p.line(x, hy + 2, x + 5 * (rnd(i) - .2f), hy - 4 - 8 * rnd(i + 9), 1.4f, 0xFF240C30); }
    }

    /** A standing figure seen from behind, 150 units tall, feet at the given point. */
    private static void figure(Pen p, float x, float y, float s, int who) {
        int dark = 0xFF1C0A28, rim = 0xE6FFC27A;
        p.c.save(); p.c.translate(p.W * x, p.H * y + 6); p.c.scale(s, s);
        Path q = new Path();
        q.op(poly(a, -14, 0, -13, -66, 13, -66, 14, 0, 4, 0, 1, -44, -1, -44, -4, 0), Path.Op.UNION); // legs
        q.op(curve(a, -20, -110, -10, -118, 10, -118, 20, -110, 24, -92, 20, -70, 17, -58, 6, -54, -6, -54, -17, -58, -20, -70, -24, -92, -20, -110), Path.Op.UNION); // body
        q.op(curve(a, -19, -110, -30, -100, -30, -76, -26, -58, -23, -56, -20, -58, -20, -62, -20, -80, -16, -96, -12, -106), Path.Op.UNION);
        if (who == 2) q.op(curve(a, 14, -112, 30, -116, 36, -136, 40, -156, 43, -158, 46, -156, 46, -152, 42, -124, 32, -98, 16, -98), Path.Op.UNION); // the raised lamp arm
        else q.op(curve(a, 19, -110, 30, -100, 30, -76, 26, -58, 23, -56, 20, -58, 20, -62, 20, -80, 16, -96, 12, -106), Path.Op.UNION);
        a.rewind(); a.addCircle(0, -131, 13.5f, Path.Direction.CW); q.op(a, Path.Op.UNION);
        if (who == 0) { q.op(locks(a, .14f, -14, -126, -24, -128, -15, -136, -22, -146, -9, -144, -4, -154, 4, -145, 15, -151, 13, -139, 26, -138, 16, -130, 25, -122, 12, -122), Path.Op.UNION); q.op(poly(a, -22, -72, -27, -40, 27, -40, 22, -72), Path.Op.UNION); }
        if (who == 1) { q.op(curve(a, -13, -138, -10, -150, 10, -150, 13, -138, 40, -140, 26, -108, 44, -78, 26, -88, 16, -100, 10, -120, -4, -118, -12, -124, -13, -138), Path.Op.UNION); q.op(poly(a, -32, -132, -28, -136, 24, -70, 20, -66), Path.Op.UNION); q.op(poly(a, -24, -80, -30, -34, 30, -34, 24, -80), Path.Op.UNION); }
        if (who == 2) q.op(locks(a, .13f, -14, -124, -26, -126, -15, -134, -25, -146, -10, -144, -8, -157, 1, -146, 12, -156, 12, -143, 25, -143, 15, -132, 24, -122, 12, -120), Path.Op.UNION);
        if (who == 3) { q.op(locks(a, .13f, 13, -124, 15, -140, 5, -146, 2, -155, -5, -146, -17, -152, -13, -142, -28, -142, -16, -133, -26, -124, -12, -120), Path.Op.UNION); q.op(curve(a, 0, -120, 24, -128, 40, -104, 70, -118, 62, -98, 36, -92, 0, -108), Path.Op.UNION); }
        if (who == 4) { q.op(curve(a, -14, -134, -14, -152, 14, -152, 14, -134, 22, -110, 18, -80, 26, -50, 10, -56, -10, -56, -26, -50, -18, -80, -22, -110, -14, -134), Path.Op.UNION); q.op(poly(a, -20, -80, -32, -4, 32, -4, 20, -80), Path.Op.UNION); }
        if (who == 5) for (float[] c : new float[][]{{-12, -140, 8}, {-5, -148, 9}, {6, -148, 9}, {13, -139, 8}, {0, -141, 10}}) { a.rewind(); a.addCircle(c[0], c[1], c[2], Path.Direction.CW); q.op(a, Path.Op.UNION); }
                p.c.drawPath(q, p.stroke(rim, 3)); // light wraps the outline, never the seams inside
        p.c.drawPath(q, p.fill(dark));
        if (who == 2) { glow(p, 43, -166, 44, 0xE6FFC46A); p.c.save(); p.c.translate(43, -158); p.c.scale(.26f, .26f); FLAME.flame(p.c, 1, 0, 1, 1); p.c.restore(); }
        if (who == 5) { p.line(26, -58, 60, -118, 1, dark); kite(p, 66, -132, 18, 14, 0xFF35C2AE, 0xFFFFF3DC); }
        p.c.restore();
    }

    private Anime() { }
}
