package app.jyot.aod;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Where a user builds a depth clock from their own photo: cut out, touch up, then place the time. */
public class Studio extends Activity {
    private Backdrop back;
    private Easel view;
    private TextView say;
    private LinearLayout tools;
    private Cutter cutter;
    private boolean busy, dirty;
    private int job;
    private Ui.Slide height, down;

    @SuppressWarnings("deprecation")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.d = getResources().getDisplayMetrics().density;
        Skin.load(this);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        View dv = getWindow().getDecorView();
        if (Skin.s.light && Build.VERSION.SDK_INT >= 26) dv.setSystemUiVisibility(dv.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        FrameLayout root = new FrameLayout(this);
        back = new Backdrop(this);
        Ui.back = back;
        root.addView(back, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout all = Ui.col(this);
        root.addView(all, new FrameLayout.LayoutParams(-1, -1));

        view = new Easel(this);
        int sw = getResources().getDisplayMetrics().widthPixels, sh = getResources().getDisplayMetrics().heightPixels;
        int vh = Math.round(sh * .50f), vw = Math.min(sw - Ui.dp(36), Math.round(vh * Math.min(sw, sh) / (float) Math.max(sw, sh) * 1.06f));
        LinearLayout.LayoutParams vp = Ui.lp(vw, vh, 0);
        vp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        vp.bottomMargin = Ui.dp(12);
        all.addView(view, vp);

        Ui.Page page = new Ui.Page(this);
        page.setVerticalScrollBarEnabled(false);
        page.getViewTreeObserver().addOnScrollChangedListener(() -> { if (Ui.back == null) return; Ui.back.scroll = page.getScrollY(); Ui.back.invalidate(); Ui.back.touch(); });
        LinearLayout c = Ui.col(this);
        page.addView(c, new FrameLayout.LayoutParams(-1, -2));
        all.addView(page, Ui.lp(-1, 0, 1));
        controls(c);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            int t, bt;
            if (Build.VERSION.SDK_INT >= 30) { android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()); t = i.top; bt = i.bottom; }
            else { t = in.getSystemWindowInsetTop(); bt = in.getSystemWindowInsetBottom(); }
            all.setPadding(0, t + Ui.dp(10), 0, 0);
            int side = Math.max(Ui.dp(18), (sw - Ui.dp(620)) / 2);
            c.setPadding(side, Ui.dp(4), side, bt + Ui.dp(24));
            return in;
        });
        setContentView(root);
        cutter = new Cutter(this);
        if (Depth.photoFile(this).exists()) new Thread(() -> { Depth.load(getApplicationContext()); runOnUiThread(this::fresh); }).start();
        else { fresh(); if (b == null) pick(); }
    }

    private TextView head(String s) { return Ui.text(this, s, 17, Type.bold, Skin.s.ink); }
    private static LinearLayout.LayoutParams gap(int m) { LinearLayout.LayoutParams p = Ui.lp(-1, -2, 0); p.topMargin = Ui.dp(m); return p; }

    private void controls(LinearLayout c) {
        say = Ui.text(this, "", 15, Type.medium, Skin.ink(.86f));
        c.addView(say);
        LinearLayout go = Ui.row(this);
        go.addView(Ui.button(this, "Change photo", false, this::pick), Ui.lp(0, -2, 1));
        LinearLayout.LayoutParams g = Ui.lp(0, -2, 1);
        g.leftMargin = Ui.dp(10);
        go.addView(Ui.button(this, "Use this clock", true, this::use), g);
        c.addView(go, gap(12));

        tools = Ui.col(this);
        c.addView(tools, gap(16));
        Ui.Pane t = Ui.card(this);
        t.addView(head("Clock"));
        t.addView(new Ui.Seg(this, new String[]{"One line", "Stacked"}, P.i(P.D_CLOCK, 0), i -> { // a taller clock needs a new place
            P.set(P.D_CLOCK, i);
            if (Depth.cut != null) arrange();
            view.refresh();
        }), gap(10));
        t.addView(seg(P.D_FONT, 0, Depth.FONTS), gap(10));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout sw = Ui.row(this);
        List<Ui.Swatch> l = new ArrayList<>();
        for (int i = 0; i < Faces.COLORS.length; i++) {
            int k = i;
            Ui.Swatch s = new Ui.Swatch(this, Faces.COLORS[i][0], Faces.COLORS[i][1], i == P.i(P.COLOR, 0), Faces.COLOR_NAMES[i], () -> {
                P.set(P.COLOR, k);
                for (int j = 0; j < l.size(); j++) { l.get(j).sel = j == k; l.get(j).setSelected(j == k); l.get(j).invalidate(); }
                view.refresh();
            });
            l.add(s);
            sw.addView(s);
        }
        hs.addView(sw);
        t.addView(hs, gap(8));
        t.addView(head("Size"), gap(12));
        t.addView(new Ui.Slide(this, "Clock size", 50, 160, P.i(P.D_SIZE, 100), v -> { P.set(P.D_SIZE, v); view.refresh(); }), gap(0));
        t.addView(head("Height"), gap(10));
        height = new Ui.Slide(this, "Clock height", 0, 100, P.i(P.D_Y, 18), v -> { P.set(P.D_Y, v); view.refresh(); });
        t.addView(height, gap(0));
        t.addView(head("Photo position"), gap(10));
        down = new Ui.Slide(this, "Photo position", 0, 45, P.i(P.D_DOWN, 0), v -> { P.set(P.D_DOWN, v); view.refresh(); });
        t.addView(down, gap(0));
        t.addView(Ui.button(this, "Place the time for me", false, () -> { arrange(); view.refresh(); }), gap(10));
        t.addView(head("Behind the subject"), gap(16));
        t.addView(seg(P.D_BACK, 0, "Photo", "Black"), gap(10));
        tools.addView(t);

        Ui.Pane f = Ui.card(this);
        f.addView(head("Fix the cutout"));
        f.addView(Ui.text(this, "Choose Add or Erase, then paint on the photo above.", 14.5f, Type.medium, Skin.ink(.80f)), gap(6));
        f.addView(new Ui.Seg(this, new String[]{"Off", "Add", "Erase"}, 0, i -> { view.brush = i; view.refresh(); }), gap(12));
        LinearLayout r = Ui.row(this);
        r.addView(Ui.button(this, "Undo", false, () -> { if (!view.undo()) toast("Nothing to undo"); }), Ui.lp(0, -2, 1));
        LinearLayout.LayoutParams q = Ui.lp(0, -2, 1);
        q.leftMargin = Ui.dp(10);
        r.addView(Ui.button(this, "Cut out again", false, this::cut), q);
        f.addView(r, gap(12));
        tools.addView(f, gap(14));
    }

    private void arrange() {
        Depth.arrange(360, 360f * view.getHeight() / Math.max(1, view.getWidth()));
        height.val = P.i(P.D_Y, 18); height.invalidate();
        down.val = P.i(P.D_DOWN, 0); down.invalidate();
    }

    private Ui.Seg seg(String key, int def, String... names) { return new Ui.Seg(this, names, P.i(key, def), i -> { P.set(key, i); view.refresh(); }); }

    private void fresh() {
        if (isDestroyed()) return;
        boolean has = Depth.photo != null;
        tools.setVisibility(has ? View.VISIBLE : View.GONE);
        if (!busy) say.setText(has ? "Drag the photo up or down to move the time." : "Pick a photo with one clear person, pet or object.");
        view.refresh();
    }

    private void pick() {
        if (busy) return;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(i, 8); } catch (RuntimeException x) { toast("No photo app was found on this phone"); }
    }

    @Override protected void onActivityResult(int q, int res, Intent i) {
        super.onActivityResult(q, res, i);
        if (q != 8 || res != RESULT_OK || i == null || i.getData() == null) return;
        Uri u = i.getData();
        busy = true;
        say.setText("Opening your photo…");
        new Thread(() -> {
            Bitmap b = Pics.open(getApplicationContext(), u, Pics.max(this));
            runOnUiThread(() -> {
                busy = false;
                if (isDestroyed()) return;
                if (b == null) { say.setText("That photo could not be opened. Try another one."); return; }
                Depth.put(b, Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888));
                view.forget();
                dirty = true;
                fresh();
                cut();
            });
        }).start();
    }

    private void cut() {
        Bitmap src = Depth.photo;
        if (busy || src == null) return;
        if (!Cutter.possible()) { say.setText("Automatic cutout needs Android 7 or newer. Paint the subject yourself with Add."); return; }
        busy = true;
        int me = ++job;
        cutter.run(src, s -> say.setText(s), (k, share, problem) -> {
            if (me != job) return;
            busy = false;
            if (k == null) { say.setText(problem); return; }
            view.remember();
            Depth.put(src, k);
            dirty = true;
            if (share >= .01f) arrange();
            fresh();
            if (share < .01f) say.setText("No clear subject was found. Try another photo, or paint it yourself with Add.");
        });
    }

    private void use() {
        if (busy) { toast("One moment, still working"); return; }
        if (Depth.photo == null) { pick(); return; }
        P.set(P.FACE, "depth");
        store(() -> { toast("Set as your always-on clock"); finish(); });
    }

    /** Saving takes a moment on slow phones, so it never happens on the drawing thread. */
    private void store(Runnable then) {
        if (!dirty) { if (then != null) then.run(); return; }
        Bitmap p = Depth.photo, k = Depth.cut;
        dirty = false;
        busy = true;
        new Thread(() -> {
            boolean ok;
            synchronized (Depth.class) { ok = Depth.save(getApplicationContext(), p, k); }
            runOnUiThread(() -> { busy = false; if (!ok) { dirty = true; toast("There is not enough space to save this photo"); } else if (then != null) then.run(); });
        }).start();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override protected void onResume() { super.onResume(); Ui.back = back; back.start(); }
    @Override protected void onPause() { super.onPause(); back.stop(); if (!busy && Depth.photo != null) store(null); }
    @Override protected void onDestroy() { cutter.close(); super.onDestroy(); }

    /** The live preview. A finger moves the clock, or paints the cutout when a brush is chosen. */
    @SuppressLint("ViewConstructor")
    private class Easel extends FaceView {
        int brush; // 0 off, 1 add, 2 erase
        private final ArrayDeque<Bitmap> past = new ArrayDeque<>();
        private final Paint dab = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), veil = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Matrix inv = new Matrix();
        private final float[] pt = new float[2];
        private float lx, ly, y0;
        private int from;

        Easel(Context c) {
            super(c);
            fixed = "depth";
            veil.setColorFilter(new PorterDuffColorFilter(0x99FFB13D, PorterDuff.Mode.SRC_ATOP));
            veil.setAlpha(150);
            setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Ui.dp(30)); } });
            setClipToOutline(true);
        }

        void forget() { past.clear(); }
        /** Keeps the cutout as it is now. Three steps back is what a small phone's memory allows. */
        void remember() {
            if (Depth.cut == null) return;
            try { past.push(Depth.cut.copy(Bitmap.Config.ARGB_8888, true)); } catch (OutOfMemoryError e) { past.clear(); }
            while (past.size() > 3) past.removeLast();
        }
        boolean undo() {
            if (past.isEmpty() || busy) return false;
            Depth.put(Depth.photo, past.pop());
            dirty = true;
            refresh();
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (brush != 0 && Depth.cut != null) c.drawBitmap(Depth.cut, Depth.place(Depth.cut, getWidth(), getHeight()), veil);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (Depth.photo == null) { if (e.getActionMasked() == MotionEvent.ACTION_UP) pick(); return true; }
            int a = e.getActionMasked();
            if (brush == 0) {
                if (a == MotionEvent.ACTION_DOWN) { y0 = e.getY(); from = P.i(P.D_Y, 18); }
                else if (a == MotionEvent.ACTION_MOVE) {
                    int v = Math.max(0, Math.min(100, from + Math.round((e.getY() - y0) / getHeight() / .56f * 100)));
                    if (v != P.i(P.D_Y, 18)) { P.set(P.D_Y, v); height.val = v; height.invalidate(); refresh(); }
                }
                return true;
            }
            if (busy) return true;
            if (a == MotionEvent.ACTION_DOWN) {
                remember();
                Bitmap k = Depth.cut;
                if (k == null) k = Bitmap.createBitmap(Depth.photo.getWidth(), Depth.photo.getHeight(), Bitmap.Config.ARGB_8888);
                Depth.put(Depth.photo, k.isMutable() ? k : k.copy(Bitmap.Config.ARGB_8888, true));
                Depth.place(Depth.photo, getWidth(), getHeight()).invert(inv);
                lx = e.getX(); ly = e.getY();
                paint(lx, ly);
            } else if (a == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < e.getHistorySize(); i++) paint(e.getHistoricalX(i), e.getHistoricalY(i));
                paint(e.getX(), e.getY());
            }
            return true;
        }

        private void paint(float x, float y) {
            Canvas c = new Canvas(Depth.cut);
            pt[0] = lx; pt[1] = ly; inv.mapPoints(pt);
            float x0 = pt[0], y1 = pt[1];
            pt[0] = x; pt[1] = y; inv.mapPoints(pt);
            dab.setStyle(Paint.Style.STROKE); dab.setStrokeCap(Paint.Cap.ROUND);
            dab.setStrokeWidth(inv.mapRadius(Ui.dp(24)));
            if (brush == 1) { dab.setXfermode(null); dab.setShader(new BitmapShader(Depth.photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)); }
            else { dab.setShader(null); dab.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR)); }
            c.drawLine(x0, y1, pt[0] + .01f, pt[1], dab);
            lx = x; ly = y;
            dirty = true;
            Depth.changed();
            refresh();
        }
    }
}
