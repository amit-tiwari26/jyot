package app.jyot.aod;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Floating glass bar. On Android 12+ it blurs, and on 13+ also bends, whatever scrolls beneath it. */
@SuppressLint("ViewConstructor")
class NavBar extends FrameLayout {
    static final String[] NAMES = {"Home", "Clocks", "Style", "Settings"};
    private final Glass g = new Glass();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Icon[] icons = new Icon[4];
    private final TextView[] labels = new TextView[4];
    private int sel;
    private float a, b = 1;
    private ValueAnimator an;
    private Object node, fx;
    private float fw, fh;
    View[] under; // what the glass looks through, back to front
    private final int[] me = new int[2], it = new int[2];

    NavBar(Context c, Ui.OnInt go) {
        super(c);
        setWillNotDraw(false);
        LinearLayout row = Ui.row(c);
        for (int i = 0; i < 4; i++) {
            int k = i;
            LinearLayout t = Ui.col(c);
            t.setGravity(Gravity.CENTER);
            icons[i] = new Icon(c, i);
            t.addView(icons[i], Ui.lp(Ui.dp(24), Ui.dp(24), 0));
            labels[i] = Ui.text(c, NAMES[i], 12, Type.medium, 0);
            labels[i].setPadding(0, Ui.dp(4), 0, 0);
            t.addView(labels[i], Ui.lp(-2, -2, 0));
            t.setOnClickListener(v -> { if (k != sel) { Ui.tap(v); pick(k, true); go.set(k); } });
            t.setContentDescription(NAMES[i]);
            row.addView(t, Ui.lp(0, -1, 1));
        }
        int m = Ui.dp(6);
        row.setPadding(m, m, m, m);
        addView(row, new LayoutParams(-1, -1));
        pick(0, false);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); Ui.back.glass.add(this); }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Ui.back.glass.remove(this); }

    void pick(int k, boolean animate) {
        boolean right = k > sel;
        sel = k;
        for (int i = 0; i < 4; i++) {
            int col = i == k ? Skin.s.onAccent : Skin.s.ink;
            icons[i].col = col; icons[i].invalidate();
            labels[i].setTextColor(col);
            ((View) icons[i].getParent()).setSelected(i == k);
        }
        if (an != null) an.cancel();
        if (!animate) { a = k; b = k + 1; invalidate(); return; }
        float fa = a, fb = b;
        an = ValueAnimator.ofFloat(0, 1);
        an.setDuration(560);
        an.setInterpolator(null);
        an.addUpdateListener(v -> {
            float x = v.getAnimatedFraction(), lead = Ui.SPRING.getInterpolation(Math.min(1, x * 1.35f)), lag = Ui.EASE.getInterpolation(Math.max(0, x * 1.3f - .3f));
            a = fa + (k - fa) * (right ? lag : lead);
            b = fb + (k + 1 - fb) * (right ? lead : lag);
            invalidate();
        });
        an.start();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), rad = h / 2;
        if (Build.VERSION.SDK_INT >= 31 && Skin.tier == 2 && c.isHardwareAccelerated() && under != null) see(c, w, h, rad);
        else {
            g.draw(c, this, Ui.back, 0, 0, w, h, rad, Skin.s.light ? .35f : .08f);
            // Text scrolling behind would show through clear glass, so darken (or lighten) it with the theme's base.
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            p.setColor(Pen.alpha(Skin.s.base, Skin.s.light ? .30f : .42f));
            r.set(0, 0, w, h);
            r.inset(Ui.dp(1), Ui.dp(1));
            c.drawRoundRect(r, rad, rad, p);
        }
        float m = Ui.dp(6), cw = (w - 2 * m) / 4, sq = Math.max(0, (b - a - 1)) * Ui.dp(3);
        r.set(Math.max(m, m + cw * a), m + sq, Math.min(w - m, m + cw * b), h - m - sq);
        p.setStyle(Paint.Style.FILL); p.setShader(null); p.setColor(Skin.s.accent);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
    }

    @TargetApi(31)
    private void see(Canvas c, float w, float h, float rad) {
        float pad = Ui.dp(28);
        RenderNode n = (RenderNode) node;
        if (n == null) node = n = new RenderNode("nav");
        int nw = Math.round(w + 2 * pad), nh = Math.round(h + 2 * pad);
        n.setPosition(0, 0, nw, nh);
        if (fx == null || fw != w || fh != h) {
            fw = w; fh = h;
            RenderEffect blur = RenderEffect.createBlurEffect(Ui.dp(7), Ui.dp(7), Shader.TileMode.CLAMP);
            fx = Build.VERSION.SDK_INT >= 33 ? RenderEffect.createChainEffect(g.effect(this, w, h, pad, rad, Skin.s.light ? .28f : .09f), blur) : blur;
            n.setRenderEffect((RenderEffect) fx);
        }
        getLocationInWindow(me);
        RecordingCanvas rc = n.beginRecording(nw, nh);
        for (View v : under) {
            v.getLocationInWindow(it);
            rc.save();
            rc.translate(it[0] - me[0] + pad, it[1] - me[1] + pad);
            v.draw(rc);
            rc.restore();
        }
        n.endRecording();
        c.save();
        if (Build.VERSION.SDK_INT < 33) {
            Path q = new Path();
            q.addRoundRect(new RectF(0, 0, w, h), rad, rad, Path.Direction.CW);
            c.clipPath(q);
        }
        c.translate(-pad, -pad);
        c.drawRenderNode(n);
        c.restore();
        if (Build.VERSION.SDK_INT < 33) {
            p.setStyle(Paint.Style.FILL); p.setShader(null); p.setColor(Skin.s.light ? 0x59FFFFFF : 0x24FFFFFF);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Ui.dp(1)); p.setColor(0x66FFFFFF);
            c.drawRoundRect(r, rad, rad, p);
        }
    }

    static class Icon extends View {
        final int k;
        int col;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Icon(Context c, int k) { super(c); this.k = k; }

        @Override protected void onDraw(Canvas c) {
            float s = getWidth() / 24f;
            c.scale(s, s);
            p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.9f);
            p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            Path q = new Path();
            if (k == 0) {
                q.moveTo(12, 3); q.cubicTo(13, 7, 18, 9.6f, 18, 14.6f); q.cubicTo(18, 18.4f, 15.3f, 21, 12, 21); q.cubicTo(8.7f, 21, 6, 18.4f, 6, 14.6f); q.cubicTo(6, 9.6f, 11, 7, 12, 3); q.close();
                c.drawPath(q, p);
            } else if (k == 1) {
                c.drawCircle(12, 12, 9, p);
                q.moveTo(12, 7); q.lineTo(12, 12); q.lineTo(15.4f, 14);
                c.drawPath(q, p);
            } else if (k == 2) {
                c.drawCircle(12, 12, 9, p);
                q.addArc(new RectF(3, 3, 21, 21), 90, 180); q.close();
                p.setStyle(Paint.Style.FILL);
                c.drawPath(q, p);
            } else {
                float[] y = {6.5f, 12, 17.5f}, x = {15, 8.5f, 13};
                for (int i = 0; i < 3; i++) {
                    c.drawLine(4, y[i], x[i] - 2.4f, y[i], p);
                    c.drawLine(x[i] + 2.4f, y[i], 20, y[i], p);
                    c.drawCircle(x[i], y[i], 2.2f, p);
                }
            }
        }
    }
}
