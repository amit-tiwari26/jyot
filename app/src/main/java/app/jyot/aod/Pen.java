package app.jyot.aod;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Small drawing vocabulary shared by the clock faces. Units are 1/360 of the screen width. */
final class Pen {
    Canvas c;
    Moment t;
    float W, H;
    Bitmap photo;
    float dx, dy;  // the minute-by-minute drift, for faces that fill the screen
    boolean full;  // false in small gallery tiles
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.FILTER_BITMAP_FLAG);
    final RectF r = new RectF();
    private final Rect box = new Rect();
    final Path path = new Path();
    static final int INK = 0xFFF4F1EC;

    static int alpha(int col, float a) { return (col & 0xFFFFFF) | Math.round((col >>> 24) * a) << 24; }
    static int mix(int x, int y, float k) {
        int o = 0;
        for (int s = 0; s < 32; s += 8) {
            int a = x >>> s & 255, b = y >>> s & 255;
            o |= Math.round(a + (b - a) * k) << s;
        }
        return o;
    }

    Paint fill(int col) { return set(col, Paint.Style.FILL, 0); }
    Paint stroke(int col, float w) { return set(col, Paint.Style.STROKE, w); }
    private Paint set(int col, Paint.Style st, float w) {
        p.setShader(null); p.setPathEffect(null); p.setColor(col); p.setStyle(st); p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.BUTT); p.setStrokeJoin(Paint.Join.MITER); p.setTextAlign(Paint.Align.LEFT);
        return p;
    }
    Shader grad(float x0, float y0, float x1, float y1, int a, int b) { return new LinearGradient(x0, y0, x1, y1, a, b, Shader.TileMode.CLAMP); }

    float width(String s, float size, Typeface f) { fill(INK); p.setTypeface(f); p.setTextSize(size); return p.measureText(s); }

    void text(String s, float x, float base, float size, Typeface f, int col, Paint.Align al) {
        fill(col); p.setTypeface(f); p.setTextSize(size); p.setTextAlign(al);
        c.drawText(s, x, base, p);
    }

    /** Like text, but shrinks to stay inside max. Returns the size used. */
    float fit(String s, float x, float base, float size, float max, Typeface f, int col, Paint.Align al) {
        float w = width(s, size, f);
        if (w > max) size *= max / w;
        text(s, x, base, size, f, col, al);
        return size;
    }

    /** Like text centred, but cuts with an ellipsis. */
    void clip(String s, float x, float base, float size, float max, Typeface f, int col) {
        if (width(s, size, f) > max) {
            int n = p.breakText(s, true, max - 12, null);
            s = s.substring(0, n).trim() + "…";
        }
        text(s, x, base, size, f, col, Paint.Align.CENTER);
    }

    /** Digits drawn so their real height is exactly cap, with their top at y. max limits the width (0 = free). */
    float num(String s, float x, float y, float cap, float max, Typeface f, int col, Paint.Align al) { return num(s, x, y, cap, max, f, col, al, null, 0); }

    float num(String s, float x, float y, float cap, float max, Typeface f, int col, Paint.Align al, Shader sh, float outline) {
        if (outline > 0) stroke(col, outline); else fill(col);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setTypeface(f); p.setTextSize(200); p.setTextAlign(al);
        p.getTextBounds(t.nagari || s.length() > 0 && s.charAt(0) > 0x900 ? "०१२३४५६७८९" : "8", 0, t.nagari || s.length() > 0 && s.charAt(0) > 0x900 ? 10 : 1, box);
        float hh = Math.max(1, box.height()), size = 200 * cap / hh, below = box.bottom * cap / hh;
        p.setTextSize(size);
        float w = p.measureText(s);
        if (max > 0 && w > max) {
            float k = max / w;
            p.setTextSize(size * k);
            y += cap * (1 - k) / 2; below *= k; cap *= k;
        }
        p.setShader(sh);
        c.drawText(s, x, y + cap - below, p);
        return p.measureText(s);
    }

    void dot(float x, float y, float rad, int col) { c.drawCircle(x, y, rad, fill(col)); }
    void line(float x0, float y0, float x1, float y1, float w, int col) { stroke(col, w).setStrokeCap(Paint.Cap.ROUND); c.drawLine(x0, y0, x1, y1, p); }
    void arc(float cx, float cy, float rad, float from, float sweep, float w, int col) {
        stroke(col, w).setStrokeCap(Paint.Cap.ROUND);
        r.set(cx - rad, cy - rad, cx + rad, cy + rad);
        c.drawArc(r, from, sweep, false, p);
    }
    void round(float l, float t, float rr, float b, float rad, Paint q) { r.set(l, t, rr, b); c.drawRoundRect(r, rad, rad, q); }
    static float sin(double deg) { return (float) Math.sin(Math.toRadians(deg)); }
    static float cos(double deg) { return (float) Math.cos(Math.toRadians(deg)); }
}
