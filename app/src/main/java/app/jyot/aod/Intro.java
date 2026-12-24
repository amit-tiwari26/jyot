package app.jyot.aod;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LightingColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.view.Choreographer;
import android.view.View;

/**
 * The opening: Jyot's clocks light up one by one, Roshan steps out of the dark with an unlit lamp, the view rushes in to
 * the lamp, it catches, the name rises under it, and its light opens the app. The three pictures come ready painted and are
 * only moved and faded here, so it stays smooth on entry-level phones. A tap skips ahead.
 */
@SuppressLint("ViewConstructor")
final class Intro extends View implements Choreographer.FrameCallback {
    static final int BASE = 0xFF2A0E1D;
    private static final float TIME = 5000, REVEAL = 4200, HERO = 1350, ZOOM = 2150, CATCH = 2720, NAME = 3000;
    /** The order the clocks light in: scattered, never row by row. */
    private static final int[] ORDER = {4, 0, 8, 10, 2, 6, 9, 1, 7, 3, 11, 5};
    private static final String WORD = "JYOT";
    private final Pen pen = new Pen();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Rect from = new Rect();
    private final RectF to = new RectF();
    private final Shader edge, dark, flash, foot;
    private final Runnable reveal, end;
    private volatile Bitmap clocks, hero, hands;
    private volatile boolean loaded;
    private Runnable ready;
    private float t, waited;
    private long last;
    private boolean revealed, playing;

    Intro(Context c, Runnable reveal, Runnable end) {
        super(c);
        this.reveal = reveal; this.end = end;
        Shader.TileMode k = Shader.TileMode.CLAMP;
        edge = new RadialGradient(0, 0, 100, new int[]{0x00FFB850, 0x00FFB850, 0x99FFCB74, 0x00FF7A2E}, new float[]{0, .62f, .80f, 1}, k);
        dark = new RadialGradient(0, 0, 100, new int[]{0x002A0E1D, 0x662A0E1D, 0xFF1A0712}, new float[]{0, .55f, 1}, k);
        flash = new RadialGradient(0, 0, 100, new int[]{0xFFFFF6DC, 0xB3FFC463, 0x40FF7A2E, 0x00FF5A20}, new float[]{0, .22f, .6f, 1}, k);
        foot = new LinearGradient(0, 0, 0, 100, new int[]{0x001A0712, 0xD91A0712, 0xFF1A0712}, new float[]{0, .62f, 1}, k);
        setContentDescription("Jyot is opening");
        setOnClickListener(v -> { if (playing && t < REVEAL) t = REVEAL; });
        android.content.res.AssetManager am = c.getApplicationContext().getAssets();
        int half = getResources().getDisplayMetrics().widthPixels <= 800 ? 2 : 1;
        new Thread(() -> {
            clocks = picture(am, "clocks", 1); hero = picture(am, "hero", half); hands = picture(am, "hands", half);
            loaded = true;
        }).start();
    }

    private static Bitmap picture(android.content.res.AssetManager am, String name, int sample) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        try (java.io.InputStream in = am.open("intro/" + name + ".webp")) {
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            if (b != null) b.prepareToDraw();
            return b;
        } catch (java.io.IOException | OutOfMemoryError e) { return null; } // the lamp and the name still play
    }

    static boolean wanted() { return P.b(P.INTRO, true) && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()); }

    /** Shows the dark at once and holds it there. ready runs after it is really on the screen. */
    void hold(Runnable ready) { this.ready = ready; invalidate(); }

    /** Call when the app behind is built and drawn, so nothing heavy happens while the opening moves. */
    void play() { if (!playing) { playing = true; last = 0; Choreographer.getInstance().postFrameCallback(this); } }

    @Override public void doFrame(long ns) {
        if (!playing || !isAttachedToWindow()) return;
        // Time never jumps: after a slow frame everything carries on from where it was.
        float step = last == 0 ? 0 : Math.min(34f, (ns - last) / 1e6f);
        last = ns;
        if (loaded || waited > 1500 || t > 0) t += step; else waited += step;
        if (t >= REVEAL && !revealed) { revealed = true; setClickable(false); reveal.run(); }
        if (t >= TIME) { playing = false; post(end); return; }
        invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if (playing) { last = 0; Choreographer.getInstance().postFrameCallback(this); } }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Choreographer.getInstance().removeFrameCallback(this); }

    private float at(float from, float to) { return Math.max(0, Math.min(1, (t - from) / (to - from))); }
    private static float smooth(float x) { return x * x * (3 - 2 * x); }
    private static float out(float x) { x = 1 - x; return 1 - x * x * x; }
    /** Slow, very fast, slow: the rush in to the lamp. */
    private static float rush(float x) { return x < .5f ? 8 * x * x * x * x : 1 - 8 * (1 - x) * (1 - x) * (1 - x) * (1 - x); }

    @Override protected void onDraw(Canvas c) {
        if (ready != null) { Runnable r = ready; ready = null; post(r); }
        float w = getWidth(), h = getHeight(), k = Math.min(w / 360f, h / 640f), cx = w / 2;
        float gone = at(REVEAL, TIME), fade = 1 - smooth(Math.min(1, gone * 1.7f));
        float rush = rush(at(ZOOM, CATCH)), light = out(at(CATCH, CATCH + 260));
        double s = t / 1000.0;
        float flick = (float) (Math.sin(s * 11) * .5 + Math.sin(s * 17.3 + 1) * .3 + Math.sin(s * 5.1) * .2);
        // Where the wick is: low in his hands at first, then the middle of everything.
        float size = k * 1.32f * (1 + 1.25f * rush + .05f * smooth(at(HERO, ZOOM)) + .08f * smooth(gone));
        float wy = h * (.70f - .29f * rush), fy = wy;

        // The dark is a ring whose hole widens from the flame; the finished app is already waiting behind it.
        float far = (float) Math.hypot(cx, Math.max(fy, h - fy)) + 4 * k, hole = gone * gone * (1.25f - .25f * gone) * far * 1.12f;
        p.setShader(null);
        p.setColor(BASE);
        if (hole <= 0) { p.setStyle(Paint.Style.FILL); c.drawRect(0, 0, w, h, p); }
        else {
            float band = far * 1.2f - hole;
            if (band > 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(band); c.drawCircle(cx, fy, hole + band / 2, p); }
            disc(c, cx, fy, hole / .74f, edge, 1 - gone);
        }

        clocks(c, w, h, k, rush);
        float in = at(HERO, HERO + 620);
        if (in > 0 && fade > 0) {
            disc(c, cx, h * .5f, Math.max(w, h) * .75f, dark, smooth(in) * fade);
            c.save();
            c.translate(cx, wy + 46 * k * (1 - out(in)));
            c.scale(size, size);
            c.translate(0, -Anime.WICK);
            float near = smooth(at(ZOOM + 200, CATCH)), a = smooth(in) * fade;
            // Before the lamp catches he stands in cold blue dark; its flame brings his colours back.
            int lit = Pen.mix(0xFF565A86, 0xFFFFFFFF, light);
            pic.setColorFilter(light < 1 ? new LightingColorFilter(lit, 0) : null);
            put(c, hero, -120, -118, 120, 292, a * (1 - .30f * near * light));
            put(c, hands, -70, 118, 70, 218, a * light);
            pic.setColorFilter(null);
            c.restore();
        }
        if (light > 0) disc(c, cx, wy, k * (150 + 110 * light + 8 * flick), flash, fade * light * (.50f + .05f * flick));
        float burst = at(CATCH, CATCH + 420);
        if (burst > 0 && burst < 1) { // the instant it catches
            disc(c, cx, wy, k * (60 + 420 * out(burst)), flash, .8f * (1 - burst) * (1 - burst));
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 18; i++) {
                double d = Math.toRadians(i * 20 + 7 * (i % 3));
                float r = k * (24 + (90 + 60 * (i * 7 % 5) / 5f) * out(burst));
                p.setColor(Pen.alpha(0xFFFFE2A0, 1 - burst));
                c.drawCircle(cx + r * (float) Math.cos(d), wy - 14 * k + r * (float) Math.sin(d), k * 2.6f * (1 - burst * .7f), p);
            }
        }
        if (in > 0 && fade > 0) {
            c.save();
            c.translate(cx, wy + 46 * k * (1 - out(in)));
            c.scale(size, size);
            c.translate(0, -Anime.WICK);
            pen.c = c;
            float grow = at(CATCH, CATCH + 620), flame = grow <= 0 ? 0 : (float) (1 - Math.pow(2, -8 * grow) * Math.cos(grow * 7.5));
            float shown = smooth(in) * fade;
            if (shown < 1) c.saveLayerAlpha(-130, 0, 130, 190, Math.round(255 * shown));
            Anime.lamp(pen, flame, flick * 3.2f, 1);
            if (shown < 1) c.restore();
            c.restore();
        }
        float ny = Math.min(wy + k * 338, h - 52 * k), veil = smooth(at(CATCH, NAME + 200)) * fade;
        if (veil > 0) { // the foot of the picture falls away, so the name stands clear under his hands
            c.save();
            c.translate(0, ny - 150 * k);
            c.scale(w / 100, 150 * k / 100);
            p.setStyle(Paint.Style.FILL); p.setColor(Pen.alpha(0xFFFFFFFF, veil)); p.setShader(foot);
            c.drawRect(0, 0, 100, 600, p);
            p.setShader(null);
            c.restore();
        }
        name(c, cx, ny, k, fade);
    }

    /** Three by four clocks. Each warms up from black in its own moment, then all sink back as he arrives. */
    private void clocks(Canvas c, float w, float h, float k, float rush) {
        Bitmap b = clocks;
        float back = smooth(at(HERO - 100, HERO + 600)), all = (1 - .80f * back) * (1 - rush);
        if (b == null || all <= 0 || t <= 0) return;
        float gap = 12 * k, tw = Math.min((w - gap * 4) / 3, (h - gap * 5) / 4 / 1.3f), th = tw * 1.3f, x0 = (w - tw * 3 - gap * 2) / 2, y0 = (h - th * 4 - gap * 3) / 2;
        int sw = b.getWidth() / 3, sh = b.getHeight() / 4;
        c.save();
        float z = 1.04f - .10f * back + .02f * at(0, HERO) + .5f * rush;
        c.scale(z, z, w / 2, h / 2);
        for (int n = 0; n < 12; n++) {
            int i = ORDER[n];
            float on = at(n * 78, n * 78 + 430);
            if (on <= 0) continue;
            float glow = on < .35f ? on / .35f * .8f : .8f + .2f * smooth((on - .35f) / .65f), grow = .90f + .10f * out(on);
            float mx = x0 + i % 3 * (tw + gap) + tw / 2, my = y0 + i / 3 * (th + gap) + th / 2;
            from.set(i % 3 * sw, i / 3 * sh, i % 3 * sw + sw, i / 3 * sh + sh);
            to.set(mx - tw / 2 * grow, my - th / 2 * grow, mx + tw / 2 * grow, my + th / 2 * grow);
            pic.setAlpha(Math.round(255 * glow * all));
            c.drawBitmap(b, from, to, pic);
            float wink = (1 - on) * all; // a warm flash as each one catches
            p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f * k); p.setColor(Pen.alpha(0xFFFFC463, .25f * all + .75f * wink));
            c.drawRoundRect(to, 9 * k, 9 * k, p);
        }
        c.restore();
    }

    private void name(Canvas c, float cx, float y, float k, float fade) {
        if (t < NAME || fade <= 0) return;
        float gap = 13 * k, size = 70 * k, total = -gap;
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setTypeface(Type.rozha); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(size);
        for (int i = 0; i < 4; i++) total += p.measureText(WORD, i, i + 1) + gap;
        float x = cx - total / 2;
        for (int i = 0; i < 4; i++) {
            float on = at(NAME + i * 95, NAME + i * 95 + 460), lw = p.measureText(WORD, i, i + 1);
            if (on > 0) {
                float u = out(on);
                p.setColor(Pen.alpha(Pen.mix(0xFFFF9A3A, 0xFFFFF3E0, u), Math.min(1, on * 1.6f) * fade));
                c.save();
                c.translate(x + lw / 2, y + 34 * k * (1 - u));
                c.scale(1.35f - .35f * u, 1.35f - .35f * u);
                c.drawText(WORD, i, i + 1, -lw / 2, 0, p);
                c.restore();
            }
            x += lw + gap;
        }
        float line = out(at(NAME + 420, NAME + 900));
        if (line > 0) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * k); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(Pen.alpha(0xFFFFB24A, .9f * fade));
            c.drawLine(cx - total * .5f * line, y + 18 * k, cx + total * .5f * line, y + 18 * k, p);
        }
    }

    private void put(Canvas c, Bitmap b, float l, float t, float r, float q, float a) {
        if (b == null || a <= .004f) return;
        pic.setAlpha(Math.round(255 * Math.min(1, a)));
        to.set(l, t, r, q);
        c.drawBitmap(b, null, to, pic);
    }

    private void disc(Canvas c, float x, float y, float r, Shader s, float a) {
        if (a <= 0 || r <= 0) return;
        c.save();
        c.translate(x, y);
        c.scale(r / 100, r / 100);
        p.setStyle(Paint.Style.FILL); p.setColor(Pen.alpha(0xFFFFFFFF, Math.min(1, a))); p.setShader(s);
        if (s == dark) c.drawRect(-400, -400, 400, 400, p); else c.drawCircle(0, 0, 100, p);
        p.setShader(null);
        c.restore();
    }
}
