package app.jyot.aod;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.view.Choreographer;
import android.view.View;
import java.util.ArrayList;

/**
 * The slow liquid behind everything. It is painted into a tiny bitmap (cheap on any phone), then
 * stretched over the screen. Glass panels bend that same bitmap, which is what makes them look
 * like glass without costly blurring.
 */
public class Backdrop extends View implements Choreographer.FrameCallback {
    static final int BW = 96;
    /** Three buffers, so the picture the GPU is still reading is never painted over. */
    private final Bitmap[] buf = new Bitmap[3];
    private int cur;
    Bitmap now;
    BitmapShader shader;
    float k = 1; // bitmap pixels per screen pixel
    float scroll;
    final ArrayList<View> glass = new ArrayList<>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private boolean running;
    private int frame;
    private double time = 40;
    private long last;
    private final float[] ticks = new float[72 * 4];
    private final float[][] beads = {{.86f, .19f, .062f, .8f}, {.10f, .60f, .042f, 1.3f}, {.72f, .82f, .028f, 1.7f}};
    private final Rect vis = new Rect();

    public Backdrop(Context c) {
        super(c);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < 72; i++) {
            float in = i % 6 == 0 ? .90f : .955f;
            ticks[i * 4] = Pen.sin(i * 5) * in; ticks[i * 4 + 1] = Pen.cos(i * 5) * in;
            ticks[i * 4 + 2] = Pen.sin(i * 5); ticks[i * 4 + 3] = Pen.cos(i * 5);
        }
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w == 0 || h == 0) return;
        k = BW / (float) w;
        int bh = Math.max(1, Math.min(420, Math.round(h * k)));
        for (int i = 0; i < 3; i++) buf[i] = Bitmap.createBitmap(BW, bh, Bitmap.Config.ARGB_8888);
        paintPools();
    }

    void start() { if (!running) { running = true; last = 0; Choreographer.getInstance().postFrameCallback(this); } }
    void stop() { running = false; Choreographer.getInstance().removeFrameCallback(this); }

    @Override public void doFrame(long ns) {
        if (!running) return;
        if (Skin.tier == 0) { running = false; return; } // still picture on entry-level phones
        Choreographer.getInstance().postFrameCallback(this);
        long gap = ns - last;
        if (last != 0 && gap < 31_000_000L) return; // about 30 frames a second is plenty for slow liquid
        if (last != 0) time += Math.min(.1, gap / 1e9);
        last = ns;
        frame++;
        repaint();
    }

    void repaint() {
        if (buf[0] == null) return;
        paintPools();
        invalidate();
        touch();
    }

    /** Redraws only the glass that is on screen. */
    void touch() {
        for (int i = glass.size() - 1; i >= 0; i--) {
            View v = glass.get(i);
            if (v.isShown() && v.getGlobalVisibleRect(vis)) v.invalidate();
        }
    }

    private void paintPools() {
        cur = (cur + 1) % 3;
        now = buf[cur];
        Canvas c = new Canvas(now);
        int w = now.getWidth(), h = now.getHeight();
        Skin s = Skin.s;
        c.drawColor(s.base);
        float[][] at = {{.15f, .10f, .85f, .30f, .11f}, {.95f, .34f, .80f, .22f, .09f}, {.30f, .55f, .95f, .26f, .07f}, {.90f, .78f, .75f, .24f, .10f}, {.08f, .95f, .70f, .20f, .13f}};
        for (int i = 0; i < 5; i++) {
            float[] a = at[i];
            float x = (a[0] + (float) Math.sin(time * a[4] * 2.1 + i * 2) * a[3] * .5f) * w;
            float y = (a[1] + (float) Math.cos(time * a[4] * 1.7 + i) * a[3] * .32f) * h - scroll * k * .12f;
            float r = a[2] * w;
            int col = s.pools[i];
            p.setShader(new RadialGradient(x, y, r, new int[]{Pen.alpha(col, .92f), Pen.alpha(col, .5f), Pen.alpha(col, 0)}, new float[]{0, .45f, 1}, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r, p);
        }
        p.setShader(null);
        shader = new BitmapShader(now, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        if (Build.VERSION.SDK_INT >= 33) shader.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
    }

    @Override protected void onDraw(Canvas c) {
        if (now == null) return;
        int w = getWidth(), h = getHeight();
        src.set(0, 0, now.getWidth(), now.getHeight());
        dst.set(0, 0, w, h);
        p.setColor(0xFFFFFFFF);
        c.drawBitmap(now, src, dst, p);

        // A watch bezel, mostly off the edge, turning very slowly.
        float R = w * .62f;
        c.save();
        c.translate(w * .98f, h * .30f - scroll * .10f);
        c.rotate((float) (time * 1.2 % 360));
        c.scale(R, R);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f * getResources().getDisplayMetrics().density / R);
        p.setColor(Skin.ink(Skin.s.light ? .20f : .22f));
        c.drawLines(ticks, p);
        c.restore();
        p.setStyle(Paint.Style.FILL);

        for (int i = 0; i < beads.length; i++) {
            float[] b = beads[i];
            float x = (b[0] + (float) Math.sin(time * .16 * b[3] + i) * .03f) * w;
            float y = b[1] * h + (float) Math.cos(time * .21 * b[3] + i * 2) * h * .012f - scroll * .22f * b[3];
            y = ((y % (h * 1.2f)) + h * 1.2f) % (h * 1.2f) - h * .06f;
            bead(c, x, y, b[2] * w);
        }
    }

    /** A clear glass bead. A real one shows the scene upside down, so this one does too. */
    private void bead(Canvas c, float x, float y, float r) {
        BitmapShader b = new BitmapShader(now, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR);
        Matrix m = new Matrix();
        float z = -.34f / k;
        m.setScale(z, z);
        m.postTranslate(x - x * k * z, y - y * k * z);
        b.setLocalMatrix(m);
        p.setColor(0xFFFFFFFF);
        p.setShader(b);
        c.drawCircle(x, y, r, p);
        p.setShader(new RadialGradient(x - r * .1f, y - r * .15f, r * 1.12f, new int[]{0x00000000, 0x0A000000, 0x52000000}, new float[]{0, .66f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(new RadialGradient(x - r * .38f, y - r * .46f, r * .42f, 0xE6FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x - r * .38f, y - r * .46f, r * .42f, p);
        p.setShader(new RadialGradient(x + r * .34f, y + r * .5f, r * .5f, 0x73FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x + r * .34f, y + r * .5f, r * .5f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1, r * .035f)); p.setColor(0x59FFFFFF);
        c.drawCircle(x, y, r - r * .02f, p);
        p.setStyle(Paint.Style.FILL);
    }
}
