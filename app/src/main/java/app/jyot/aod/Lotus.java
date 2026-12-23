package app.jyot.aod;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** A lamp shaped like a lotus. Closed it is a bud; open, its petals hold a flame. About 200 units wide around (0, 0), the wick's foot. */
final class Lotus {
    private static final float[] BACK = {-74, 74, -44, 44, -15, 15}, FRONT = {-62, 62, -30, 30, 0};
    private final Path petal = new Path(), vein = new Path(), fire = new Path(), bowl = new Path();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader backFill, frontFill, bowlFill, flameOut, flameIn, halo;

    Lotus() {
        petal.moveTo(0, 0); petal.cubicTo(-30, -22, -27, -66, 0, -100); petal.cubicTo(27, -66, 30, -22, 0, 0); petal.close();
        vein.moveTo(0, -12); vein.lineTo(0, -78);
        vein.moveTo(-4, -14); vein.quadTo(-15, -42, -8, -70);
        vein.moveTo(4, -14); vein.quadTo(15, -42, 8, -70);
        fire.moveTo(3, -100); fire.cubicTo(8, -72, 40, -52, 33, -24); fire.cubicTo(28, -4, 12, 0, 0, 0);
        fire.cubicTo(-12, 0, -30, -4, -33, -26); fire.cubicTo(-37, -52, -6, -66, 3, -100); fire.close();
        bowl.moveTo(-52, 0); bowl.quadTo(0, -3, 52, 0); bowl.cubicTo(44, 28, 24, 36, 0, 36); bowl.cubicTo(-24, 36, -44, 28, -52, 0); bowl.close();
        Shader.TileMode k = Shader.TileMode.CLAMP;
        backFill = new LinearGradient(0, 0, 0, -100, new int[]{0xFF5A1230, 0xFFB62C4C, 0xFFFF8F6B}, new float[]{0, .55f, 1}, k);
        frontFill = new LinearGradient(0, 0, 0, -100, new int[]{0xFF8E1C3C, 0xFFE4505A, 0xFFFFC08A}, new float[]{0, .5f, 1}, k);
        bowlFill = new LinearGradient(0, 0, 0, 36, 0xFFF0A045, 0xFF6E2415, k);
        flameOut = new RadialGradient(0, -24, 80, new int[]{0xFFFFF3C4, 0xFFFFC24A, 0xFFFF6A1F}, new float[]{0, .42f, 1}, k);
        flameIn = new RadialGradient(0, -20, 60, 0xFFFFFFFF, 0x00FFE9A8, k);
        halo = new RadialGradient(0, 0, 100, new int[]{0xCCFFC463, 0x59FF8A3A, 0x1AFF6A2A, 0x00FF5A20}, new float[]{0, .28f, .62f, 1}, k);
    }

    private static float ease(float x) { x = Math.max(0, Math.min(1, x)); return x * x * x * (x * (x * 6 - 15) + 10); }

    private void petal(Canvas c, float deg, float sx, float sy, Shader s, float light, float a) {
        c.save();
        c.rotate(deg);
        c.scale(sx, sy);
        p.setStyle(Paint.Style.FILL); p.setColor(Pen.alpha(0xFFFFFFFF, a)); p.setShader(s);
        c.drawPath(petal, p);
        p.setShader(null);
        p.setColor(Pen.alpha(0xFF14030E, .52f * (1 - light) * a)); // unlit petals sit in shadow
        c.drawPath(petal, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1); p.setColor(Pen.alpha(0xFFFFE3C2, (.10f + .22f * light) * a));
        c.drawPath(vein, p);
        p.setStrokeWidth(1.3f); p.setColor(Pen.alpha(0xFFFFE9CF, (.24f + .46f * light) * a));
        c.drawPath(petal, p);
        c.restore();
    }

    /** open 0..1, light 0..1. Petals further out unfold later, so the bud loosens before it blooms. */
    void behind(Canvas c, float open, float light, float a) {
        for (int i = 0; i < BACK.length; i++) {
            float k = ease(open * 1.35f - .35f * (i / 2) / 2f);
            petal(c, BACK[i] * (.10f + .90f * k), .92f + .12f * k, 1.06f - .02f * k, backFill, light * .85f, a);
        }
    }

    void front(Canvas c, float open, float light, float a) {
        for (int i = 0; i < FRONT.length; i++) {
            float k = ease(open * 1.35f - .35f * (1 - i / 4f));
            petal(c, FRONT[i] * (.12f + 1.05f * k), .98f + .16f * k, 1 - .52f * k, frontFill, light, a);
        }
        p.setStyle(Paint.Style.FILL); p.setColor(Pen.alpha(0xFFFFFFFF, a)); p.setShader(bowlFill);
        c.drawPath(bowl, p);
        p.setShader(null);
        p.setColor(Pen.alpha(0xFF14030E, .45f * (1 - light) * a));
        c.drawPath(bowl, p);
    }

    void halo(Canvas c, float y, float radius, float a) {
        if (a <= 0) return;
        c.save();
        c.translate(0, y);
        c.scale(radius / 100, radius / 100);
        p.setStyle(Paint.Style.FILL); p.setColor(Pen.alpha(0xFFFFFFFF, a)); p.setShader(halo);
        c.drawCircle(0, 0, 100, p);
        p.setShader(null);
        c.restore();
    }

    /** size 0..1 of a 78-unit flame, lean in degrees. */
    void flame(Canvas c, float size, float lean, float stretch, float a) {
        if (size <= 0 || a <= 0) return;
        c.save();
        c.translate(0, -30);
        c.rotate(lean);
        c.scale(.78f * size, .78f * size * stretch);
        p.setStyle(Paint.Style.FILL); p.setColor(Pen.alpha(0xFFFFFFFF, a)); p.setShader(flameOut);
        c.drawPath(fire, p);
        p.setShader(flameIn);
        c.scale(.55f, .6f);
        c.drawPath(fire, p);
        p.setShader(null);
        c.restore();
    }

    void ember(Canvas c, float a) {
        if (a <= 0) return;
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        p.setColor(Pen.alpha(0xFFFFB347, .35f * a)); c.drawCircle(0, -32, 7 * a, p);
        p.setColor(Pen.alpha(0xFFFFF0C8, a)); c.drawCircle(0, -32, 2.6f * a, p);
    }
}
