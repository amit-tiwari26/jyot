package app.jyot.aod;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Build;
import android.view.Choreographer;
import android.view.View;

/**
 * The opening: a closed lotus lamp unfolds, its wick catches, and the light it throws opens the app.
 * One view, prepared shapes and no layers, so it stays smooth on entry-level phones. A tap skips ahead.
 */
@SuppressLint("ViewConstructor")
final class Intro extends View implements Choreographer.FrameCallback {
    static final int BASE = 0xFF2A0E1D;
    private static final float TIME = 3000, REVEAL = 2260;
    private final Lotus lotus = new Lotus();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader edge;
    private final Runnable reveal, end;
    private Runnable ready;
    private float t = 420;
    private long last;
    private boolean revealed, playing;

    Intro(Context c, Runnable reveal, Runnable end) {
        super(c);
        this.reveal = reveal; this.end = end;
        edge = new RadialGradient(0, 0, 100, new int[]{0x00FFB850, 0x00FFB850, 0x99FFCB74, 0x00FF7A2E}, new float[]{0, .62f, .80f, 1}, Shader.TileMode.CLAMP);
        setContentDescription("Jyot is opening");
        setOnClickListener(v -> { if (playing && t < REVEAL) t = REVEAL; });
    }

    static boolean wanted() { return P.b(P.INTRO, true) && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()); }

    /** Shows the closed lamp at once and holds it there. ready runs after it is really on the screen. */
    void hold(Runnable ready) { this.ready = ready; invalidate(); }

    /** Call when the app behind is built and drawn, so nothing heavy happens while the lamp moves. */
    void play() { if (!playing) { playing = true; last = 0; Choreographer.getInstance().postFrameCallback(this); } }

    @Override public void doFrame(long ns) {
        if (!playing || !isAttachedToWindow()) return;
        // Time never jumps: after a slow frame the lamp carries on from where it was.
        if (last != 0) t += Math.min(34f, (ns - last) / 1e6f);
        last = ns;
        if (t >= REVEAL && !revealed) { revealed = true; setClickable(false); reveal.run(); }
        if (t >= TIME) { playing = false; post(end); return; }
        invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if (playing) { last = 0; Choreographer.getInstance().postFrameCallback(this); } }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Choreographer.getInstance().removeFrameCallback(this); }

    private float at(float from, float to) { return Math.max(0, Math.min(1, (t - from) / (to - from))); }
    private static float smooth(float x) { return x * x * (3 - 2 * x); }

    @Override protected void onDraw(Canvas c) {
        if (ready != null) { Runnable r = ready; ready = null; post(r); }
        float w = getWidth(), h = getHeight(), k = Math.min(w / 360f, h / 640f), cx = w / 2, cy = h * .47f;
        float in = 1, open = at(480, 1560), spark = at(1400, 1600), out = at(REVEAL, TIME);
        float grow = at(1460, 2060), flame = grow <= 0 ? 0 : (float) (1 - Math.pow(2, -8 * grow) * Math.cos(grow * 7.5));
        float light = smooth(at(1460, 2000)), fade = 1 - smooth(Math.min(1, out * 1.7f));
        double s = t / 1000.0;
        float flick = (float) (Math.sin(s * 11) * .5 + Math.sin(s * 17.3 + 1) * .3 + Math.sin(s * 5.1) * .2);

        // The dark is a ring whose hole widens from the flame; the finished app is already waiting behind it.
        float far = (float) Math.hypot(Math.max(cx, w - cx), Math.max(cy, h - cy)) + 4 * k, fy = cy - 58 * k;
        float hole = out * out * (1.25f - .25f * out) * far * 1.12f;
        p.setShader(null);
        p.setColor(BASE);
        if (hole <= 0) { p.setStyle(Paint.Style.FILL); c.drawRect(0, 0, w, h, p); }
        else {
            float band = far * 1.2f - hole;
            if (band > 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(band); c.drawCircle(cx, fy, hole + band / 2, p); }
            float r = hole / .74f;
            c.save();
            c.translate(cx, fy);
            c.scale(r / 100, r / 100);
            p.setStyle(Paint.Style.FILL); p.setColor(Pen.alpha(0xFFFFFFFF, 1 - out)); p.setShader(edge);
            c.drawCircle(0, 0, 100, p);
            p.setShader(null);
            c.restore();
        }

        c.save();
        c.translate(cx, cy);
        float z = k * (.92f + .08f * in) * (1 + .10f * smooth(out));
        c.scale(z, z);
        lotus.halo(c, -58, 90 + 130 * light + 6 * flick * light, light * fade * (.86f + .10f * flick));
        lotus.behind(c, open, light, in * fade);
        lotus.ember(c, spark * (1 - smooth(at(1540, 1700))));
        lotus.flame(c, flame, flick * 3.2f, 1 + .05f * flick, fade);
        lotus.front(c, open, light, in * fade);
        float word = smooth(at(1640, 2120)) * fade;
        if (word > 0) {
            p.setStyle(Paint.Style.FILL); p.setTypeface(Type.rozha); p.setTextSize(40); p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Pen.alpha(0xFFFFF3E6, word));
            c.drawText("Jyot", 0, 108 + 10 * (1 - word), p);
        }
        c.restore();
    }
}
