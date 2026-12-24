package app.jyot.aod;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    static final String REPO = "https://github.com/amit-tiwari26/jyot";
    private FrameLayout root, stage;
    private Backdrop back;
    private NavBar nav;
    private final View[] pages = new View[4];
    private final int[] scrollY = new int[4];
    private int tab, top, bottom;
    private final ArrayList<FaceView> clocks = new ArrayList<>();
    private String filter = "All";
    private boolean resumed, fresh;
    private Intro intro;

    @SuppressWarnings("deprecation")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.d = getResources().getDisplayMetrics().density;
        if (b != null) tab = b.getInt("tab");
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        if (Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
        fresh = true;
        if (b == null && Intro.wanted()) intro = new Intro(this, this::revealed, this::introDone);
        if (intro == null) build();
        else {
            root = new FrameLayout(this);
            root.addView(intro, new FrameLayout.LayoutParams(-1, -1));
            setContentView(root);
            intro.hold(this::prepare);
        }
        new Thread(() -> Depth.load(getApplicationContext())).start();
    }

    /** The closed lamp is on screen: build the app behind it, let it draw once, then set the lamp in motion. */
    private void prepare() {
        if (intro == null || isDestroyed()) return;
        build();
        Intro i = intro;
        i.postOnAnimation(() -> i.postOnAnimation(i::play));
    }

    /** The lamp's light has started to open: bring the page up inside it. */
    private void revealed() { if (pages[tab] != null) stagger(pages[tab]); }
    private void introDone() { if (intro != null) { root.removeView(intro); intro = null; } if (resumed) back.start(); }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("tab", tab); }

    @SuppressWarnings("deprecation")
    private void build() {
        Skin.load(this);
        if (back != null) back.stop();
        clocks.clear();
        root = new FrameLayout(this);
        back = new Backdrop(this);
        Ui.back = back;
        root.addView(back, new FrameLayout.LayoutParams(-1, -1));
        stage = new FrameLayout(this);
        root.addView(stage, new FrameLayout.LayoutParams(-1, -1));
        nav = new NavBar(this, this::show);
        nav.under = new View[]{back, stage};
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(Math.min(Ui.dp(440), getResources().getDisplayMetrics().widthPixels - Ui.dp(32)), Ui.dp(66), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        root.addView(nav, np);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            int t, bt, ime = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                t = i.top; bt = i.bottom; ime = in.getInsets(WindowInsets.Type.ime()).bottom;
            } else { t = in.getSystemWindowInsetTop(); bt = in.getSystemWindowInsetBottom(); if (bt > Ui.dp(140)) { ime = bt; bt = 0; } }
            nav.setVisibility(ime > 0 ? View.GONE : View.VISIBLE);
            ((FrameLayout.LayoutParams) nav.getLayoutParams()).bottomMargin = bt + Ui.dp(12);
            nav.requestLayout();
            top = t; bottom = Math.max(ime, bt + Ui.dp(66 + 12));
            for (View p : pages) if (p != null) pad(p);
            return in;
        });
        if (intro != null) {
            if (intro.getParent() != null) ((ViewGroup) intro.getParent()).removeView(intro);
            root.addView(intro, new FrameLayout.LayoutParams(-1, -1));
        }
        setContentView(root);
        bars();
        for (int i = 0; i < 4; i++) pages[i] = null;
        nav.pick(tab, false);
        int t = tab;
        tab = -1;
        show(t);
        if (resumed && intro == null) back.start();
    }

    @SuppressWarnings("deprecation")
    private void bars() {
        boolean l = Skin.s.light;
        View d = getWindow().getDecorView();
        int f = d.getSystemUiVisibility();
        if (Build.VERSION.SDK_INT >= 23) f = l ? f | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : f & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= 26) f = l ? f | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : f & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        d.setSystemUiVisibility(f);
        getWindow().setStatusBarColor(l && Build.VERSION.SDK_INT < 23 ? 0x66000000 : 0);
        getWindow().setNavigationBarColor(l && Build.VERSION.SDK_INT < 26 ? 0x66000000 : 0);
    }

    private void pad(View page) { page.setFadingEdgeLength(top + Ui.dp(10)); ((ScrollView) page).getChildAt(0).setPadding(side(), top + Ui.dp(18), side(), bottom + Ui.dp(28)); }

    private int side() {
        int w = getResources().getDisplayMetrics().widthPixels;
        return Math.max(Ui.dp(18), (w - Ui.dp(620)) / 2);
    }

    private void show(int t) {
        View old = tab >= 0 ? pages[tab] : null;
        boolean right = t > tab;
        tab = t;
        View v = pages[t] = page(t); // rebuilt each visit, so it always reflects current settings
        int y = scrollY[t];
        stage.addView(v, new FrameLayout.LayoutParams(-1, -1));
        v.post(() -> v.scrollTo(0, y));
        if (old == null) { if (intro == null) stagger(v); return; }
        scrollY[indexOf(old)] = old.getScrollY();
        float dx = Ui.dp(36) * (right ? 1 : -1);
        old.animate().alpha(0).translationX(-dx).setDuration(170).withEndAction(() -> { stage.removeView(old); forget(old); }).start();
        v.setAlpha(0); v.setTranslationX(dx);
        v.animate().alpha(1).translationX(0).setStartDelay(60).setDuration(380).setInterpolator(Ui.EASE).start();
        back.scroll = y;
    }

    private int indexOf(View v) { for (int i = 0; i < 4; i++) if (pages[i] == v) return i; return 0; }
    private void forget(View page) { for (int i = clocks.size() - 1; i >= 0; i--) if (within(clocks.get(i), page)) clocks.remove(i); }
    private static boolean within(View c, View p) { for (Object x = c; x instanceof View; x = ((View) x).getParent()) if (x == p) return true; return false; }

    /** Rebuilds the current page in place, keeping the scroll position. */
    private void again() {
        View old = pages[tab];
        int y = old.getScrollY();
        clocks.clear();
        View v = pages[tab] = page(tab);
        stage.removeAllViews();
        stage.addView(v, new FrameLayout.LayoutParams(-1, -1));
        v.post(() -> v.scrollTo(0, y));
    }

    private void stagger(View v) {
        ViewGroup g = (ViewGroup) ((ViewGroup) v).getChildAt(0);
        for (int i = 0; i < Math.min(5, g.getChildCount()); i++) {
            View c = g.getChildAt(i);
            c.setAlpha(0); c.setTranslationY(Ui.dp(30));
            c.animate().alpha(1).translationY(0).setStartDelay(60 + i * 70L).setDuration(620).setInterpolator(Ui.EASE).start();
        }
    }

    private View page(int t) {
        ScrollView s = new Ui.Page(this);
        s.setVerticalScrollBarEnabled(false);
        s.setClipToPadding(false);
        s.setFillViewport(true);
        s.setOverScrollMode(Build.VERSION.SDK_INT >= 31 ? View.OVER_SCROLL_ALWAYS : View.OVER_SCROLL_NEVER);
        LinearLayout c = Ui.col(this);
        c.setClipToPadding(false); c.setClipChildren(false); s.setClipChildren(false);
        s.addView(c, new FrameLayout.LayoutParams(-1, -2));
        pad(s);
        if (t == 0) home(c); else if (t == 1) gallery(c); else if (t == 2) style(c); else settings(c);
        s.getViewTreeObserver().addOnScrollChangedListener(() -> {
            if (pages[tab] != s) return;
            back.scroll = s.getScrollY();
            back.invalidate();
            back.touch();
        });
        return s;
    }

    private void title(LinearLayout c, String s, String sub) {
        TextView t = Ui.text(this, s, 38, Type.rozha, Skin.s.ink);
        c.addView(t);
        if (sub != null) { TextView u = Ui.text(this, sub, 16, Type.medium, Skin.ink(.78f)); Ui.top(u, 6); c.addView(u); }
    }

    private TextView body(String s) { return Ui.text(this, s, 15, Type.medium, Skin.ink(.80f)); }
    private TextView head(String s) { return Ui.text(this, s, 19, Type.bold, Skin.s.ink); }

    private FaceView clock(String id, boolean compact, float rad) {
        FaceView f = new FaceView(this);
        f.fixed = id; f.compact = compact;
        f.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Ui.dp(rad)); }
        });
        f.setClipToOutline(true);
        clocks.add(f);
        return f;
    }

    // ---- Home --------------------------------------------------------------------------------

    private void home(LinearLayout c) {
        boolean on = P.on(), ready = Setup.ready(this);
        int w = getResources().getDisplayMetrics().widthPixels - 2 * side();
        title(c, "Jyot", null);

        LinearLayout hero = Ui.row(this);
        hero.setClipChildren(false);
        int pw = Math.min(Ui.dp(270), Math.round(w * .56f));
        Ui.Pane phone = new Ui.Pane(this);
        phone.rad = 38; phone.tint = .14f;
        phone.setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8));
        phone.addView(clock(null, false, 31), Ui.lp(-1, -1, 0));
        phone.setOnClickListener(v -> preview());
        phone.setContentDescription("Preview the clock full screen");
        Ui.squish(phone);
        hero.addView(phone, Ui.lp(pw, Math.round(pw * 1.98f), 0));

        LinearLayout side = Ui.col(this);
        LinearLayout.LayoutParams sp = Ui.lp(0, -2, 1);
        sp.leftMargin = Ui.dp(22);
        TextView state = Ui.text(this, on ? "On" : "Off", 46, Type.rozha, Skin.s.ink);
        TextView hint = body(hint(on, ready));
        Ui.Toggle tg = new Ui.Toggle(this, on, true, "Always-on display", v -> {
            P.set(P.ON, v);
            if (!v) P.set(P.BLOCKED, false);
            AodService.sync(this);
            state.setText(v ? "On" : "Off");
            hint.setText(hint(v, Setup.ready(this)));
        });
        side.addView(state);
        side.addView(tg, margin(Ui.lp(-2, -2, 0), 12));
        side.addView(hint, margin(Ui.lp(-1, -2, 0), 16));
        side.addView(Ui.button(this, "Preview", false, this::preview), margin(Ui.lp(-1, -2, 0), 20));
        hero.addView(side, sp);
        Ui.top(hero, 16);
        c.addView(hero);

        if (on && P.b(P.BLOCKED, false)) warn(c, "Your phone blocked the clock", "The screen went off, but this phone does not let new apps open over the lock screen until you allow it. Do the steps below once, then lock your phone to test. This message goes away when the clock appears.");
        String why = on ? AodService.whyNot(this) : null;
        if (why != null) warn(c, "The clock is resting", "It will not open right now because " + why + ". You can change this in Settings.");
        if (on && P.b(P.SLOW_LOCK, false)) {
            Ui.Pane p = warn(c, "Your phone locks too slowly", "Jyot waits for the phone to lock, so nobody can get in behind the clock. In Security, open the settings beside Screen lock and set \"Lock after screen timeout\" to Immediately.");
            p.addView(Ui.button(this, "Open security settings", true, () -> Setup.open(this, new Intent(Settings.ACTION_SECURITY_SETTINGS))), margin(Ui.lp(-1, -2, 0), 16));
        }
        if (!ready || P.b(P.BLOCKED, false) || Setup.maker() != null && !P.b(P.SEEN, false)) setup(c, ready ? "One more thing" : "Finish setup");

        Ui.Pane br = Ui.card(this);
        br.addView(head("Dim after"));
        br.addView(body("The clock opens bright, then dims to save battery."), margin(Ui.lp(-1, -2, 0), 6));
        LinearLayout low = Ui.col(this);
        TextView never = body("On an LCD, a clock that never dims uses noticeably more battery.");
        Runnable show = () -> { int d = P.dimAfter(); low.setVisibility(d < 0 ? View.GONE : View.VISIBLE); never.setVisibility(d < 0 ? View.VISIBLE : View.GONE); };
        br.addView(new Ui.Seg(this, new String[]{"At once", "30 sec", "5 min", "10 min", "Never"}, P.i(P.DIM_AFTER, 1), i -> { P.set(P.DIM_AFTER, i); show.run(); }), margin(Ui.lp(-1, -2, 0), 12));
        br.addView(never, margin(Ui.lp(-1, -2, 0), 10));
        br.addView(head("Brightness when it opens"), margin(Ui.lp(-1, -2, 0), 20));
        br.addView(new Ui.Slide(this, "Brightness when it opens", 1, 100, P.brightOpen(), v -> P.set(P.BRIGHT_OPEN, v)), margin(Ui.lp(-1, -2, 0), 4));
        low.addView(head("Brightness after dimming"));
        low.addView(new Ui.Slide(this, "Brightness after dimming", 1, 100, P.bright(), v -> P.set(P.BRIGHT, v)), margin(Ui.lp(-1, -2, 0), 4));
        br.addView(low, margin(Ui.lp(-1, -2, 0), 14));
        show.run();
        Ui.top(br, 16);
        c.addView(br);

        int min = P.i(P.S_MIN, 0), drop = P.i(P.S_DROP, 0);
        Ui.Pane m = Ui.card(this);
        m.addView(head("Battery cost on this phone"));
        m.addView(body(min < 60 ? "Jyot measures this as you use it. A real number appears here after an hour of always-on time off the charger."
                : String.format(Locale.ENGLISH, "About %.1f%% an hour, measured over %d hours of always-on time.", drop * 60f / min, min / 60)), margin(Ui.lp(-1, -2, 0), 6));
        Ui.top(m, 16);
        c.addView(m);
    }

    private String hint(boolean on, boolean ready) {
        if (!on) return "Turn on, then lock your phone.";
        return ready ? "Lock your phone and the clock stays lit." : "Almost there. Finish setup below.";
    }

    private Ui.Pane warn(LinearLayout c, String t, String s) {
        Ui.Pane p = Ui.card(this);
        p.tint = .24f;
        p.addView(head(t));
        p.addView(body(s), margin(Ui.lp(-1, -2, 0), 6));
        Ui.top(p, 18);
        c.addView(p);
        return p;
    }

    private void setup(LinearLayout c, String name) {
        Ui.Pane p = Ui.card(this);
        p.addView(head(name));
        List<Setup.Step> l = Setup.steps(this);
        for (Setup.Step s : l) {
            LinearLayout r = Ui.row(this);
            LinearLayout tx = Ui.col(this);
            tx.addView(Ui.text(this, s.title, 16, Type.bold, Skin.s.ink));
            if (!s.done || !s.needed) tx.addView(Ui.text(this, s.why, 14, Type.medium, Skin.ink(.78f)), margin(Ui.lp(-1, -2, 0), 4));
            r.addView(tx, Ui.lp(0, -2, 1));
            if (s.done && s.needed) r.addView(new Tick(this), Ui.lp(Ui.dp(28), Ui.dp(28), 0));
            else {
                Ui.Pane b = Ui.button(this, s.done || !s.needed ? "Open" : "Allow", !s.done, () -> { P.set(P.FAILS, 0); s.go.run(); });
                b.setMinimumHeight(Ui.dp(44));
                b.setContentDescription("Open " + s.title);
                LinearLayout.LayoutParams q = Ui.lp(-2, -2, 0);
                q.leftMargin = Ui.dp(14);
                r.addView(b, q);
            }
            Ui.top(r, 18);
            p.addView(r);
        }
        Ui.top(p, 18);
        c.addView(p);
    }

    static class Tick extends View {
        Tick(Context c) { super(c); setContentDescription("Done"); }
        @Override protected void onDraw(Canvas c) {
            float s = getWidth() / 28f;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            c.scale(s, s);
            p.setColor(Skin.s.accent);
            c.drawCircle(14, 14, 13, p);
            p.setColor(Skin.s.onAccent); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(8.6f, 14.4f, 12.4f, 18, p);
            c.drawLine(12.4f, 18, 19.4f, 10.4f, p);
        }
    }

    private static LinearLayout.LayoutParams margin(LinearLayout.LayoutParams p, int m) { p.topMargin = Ui.dp(m); return p; }

    private void studio() { startActivity(new Intent(this, Studio.class)); }
    private void preview() { startActivity(new Intent(this, AodActivity.class).putExtra(AodActivity.PREVIEW, true)); }

    // ---- Clocks ------------------------------------------------------------------------------

    private void gallery(LinearLayout c) {
        title(c, "Clocks", "Tap to use one. Hold to see it full screen.");
        String[] tags = {"All", "Anime", "Depth", "Bold", "Minimal", "Analog", "Desi", "Info"};
        int at = 0;
        for (int i = 0; i < tags.length; i++) if (tags[i].equals(filter)) at = i;
        Ui.Seg seg = new Ui.Seg(this, tags, at, i -> { filter = tags[i]; stage.postDelayed(this::again, 330); });
        Ui.top(seg, 18);
        c.addView(seg);

        if ("All".equals(filter) || "Depth".equals(filter)) {
            Ui.Pane d = Ui.card(this);
            d.addView(head("Build your own depth clock"));
            d.addView(body("Pick a photo. Jyot lifts the person or thing out of it, and the time goes behind them."), margin(Ui.lp(-1, -2, 0), 6));
            d.addView(Ui.button(this, Depth.photoFile(this).exists() ? "Open the depth studio" : "Pick a photo", true, this::studio), margin(Ui.lp(-1, -2, 0), 14));
            Ui.top(d, 16);
            c.addView(d);
        }

        int w = getResources().getDisplayMetrics().widthPixels - 2 * side(), gap = Ui.dp(14);
        int n = Math.max(2, Math.min(4, w / Ui.dp(180))), cw = (w - gap * (n - 1)) / n;
        LinearLayout row = null;
        int k = 0;
        List<Tile> tiles = new ArrayList<>();
        for (Faces.Face f : Faces.ALL) {
            if (!"All".equals(filter) && !f.tag.equals(filter)) continue;
            if (k++ % n == 0) { row = new LinearLayout(this); row.setClipChildren(false); Ui.top(row, 16); c.addView(row); }
            Tile t = new Tile(this, f);
            tiles.add(t);
            t.face.later = tiles.size() > 2 * n;
            if (f.scene != null) t.face.setLayerType(View.LAYER_TYPE_HARDWARE, null); // painted once, then only moved while scrolling
            LinearLayout.LayoutParams p = Ui.lp(cw, -2, 0);
            if (k % n != 1) p.leftMargin = gap;
            t.face.setLayoutParams(Ui.lp(-1, Math.round(cw * 1.22f), 0));
            t.setOnClickListener(v -> {
                Ui.tap(v);
                if ("depth".equals(f.id) && !Depth.photoFile(this).exists()) { studio(); return; }
                P.set(P.FACE, f.id);
                for (Tile x : tiles) x.sel(x == t);
            });
            t.setOnLongClickListener(v -> { P.set(P.FACE, f.id); for (Tile x : tiles) x.sel(x == t); preview(); return true; });
            row.addView(t, p);
        }
        // One clock per frame after the page is up, so opening this tab never stutters.
        stage.postDelayed(new Runnable() {
            int i = 0;
            @Override public void run() {
                while (i < tiles.size() && !tiles.get(i).face.later) i++;
                if (i == tiles.size()) return;
                tiles.get(i).face.later = false;
                tiles.get(i).face.invalidate();
                stage.postOnAnimation(this);
            }
        }, 260);
    }

    private class Tile extends LinearLayout {
        final FaceView face;
        private final TextView name;
        private float ring;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        Tile(Context c, Faces.Face f) {
            super(c);
            setOrientation(VERTICAL);
            setWillNotDraw(false);
            setClipChildren(false);
            int q = Ui.dp(5);
            setPadding(q, q, q, q);
            face = clock(f.id, true, 24);
            addView(face);
            name = Ui.text(c, f.name, 15, Type.medium, Skin.s.ink);
            name.setPadding(Ui.dp(6), Ui.dp(10), 0, Ui.dp(2));
            addView(name);
            setContentDescription(f.name + " clock");
            Ui.squish(this);
            boolean on = f.id.equals(P.s(P.FACE, "diya"));
            ring = on ? 1 : 0;
            setSelected(on);
            name.setTypeface(on ? Type.bold : Type.medium);
        }

        void sel(boolean on) {
            if (on == isSelected()) return;
            setSelected(on);
            name.setTypeface(on ? Type.bold : Type.medium);
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(ring, on ? 1 : 0);
            a.setDuration(420);
            a.setInterpolator(Ui.EASE);
            a.addUpdateListener(v -> { ring = (float) v.getAnimatedValue(); invalidate(); });
            a.start();
        }

        @Override protected void onDraw(Canvas c) {
            if (ring <= 0) return;
            float s = Ui.dp(3), in = s / 2 + (1 - ring) * Ui.dp(8);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s); p.setColor(Pen.alpha(Skin.s.accent, ring));
            r.set(in, in, getWidth() - in, face.getBottom() + Ui.dp(5) - in);
            c.drawRoundRect(r, Ui.dp(28), Ui.dp(28), p);
        }
    }

    // ---- Style -------------------------------------------------------------------------------

    private void redraw() { for (FaceView f : clocks) f.refresh(); }

    private void style(LinearLayout c) {
        Faces.Face face = Faces.byId(P.s(P.FACE, "diya"));
        title(c, "Style", "Changes apply to " + face.name + " and every other clock.");
        int w = getResources().getDisplayMetrics().widthPixels - 2 * side();

        Ui.Pane top = new Ui.Pane(this);
        top.rad = 34; top.tint = .14f;
        top.setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8));
        int ph = Math.min(Ui.dp(400), Math.round(w * 1.02f));
        FaceView f = clock(null, false, 27);
        top.addView(f, Ui.lp(-1, -1, 0));
        LinearLayout.LayoutParams tp = Ui.lp(Math.min(w, Math.round(ph * .72f)), ph, 0);
        tp.topMargin = Ui.dp(16); tp.gravity = Gravity.CENTER_HORIZONTAL;
        top.setOnClickListener(v -> preview());
        top.setContentDescription("Preview the clock full screen");
        Ui.squish(top);
        c.addView(top, tp);

        Ui.Pane col = Ui.card(this);
        col.setPadding(0, Ui.dp(18), 0, Ui.dp(12));
        TextView ct = head("Colour");
        ct.setPadding(Ui.dp(20), 0, 0, Ui.dp(8));
        col.addView(ct);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        hs.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        LinearLayout sw = Ui.row(this);
        List<Ui.Swatch> all = new ArrayList<>();
        for (int i = 0; i < Faces.COLORS.length; i++) {
            int k = i;
            Ui.Swatch s = new Ui.Swatch(this, Faces.COLORS[i][0], Faces.COLORS[i][1], i == P.i(P.COLOR, 0), Faces.COLOR_NAMES[i], () -> {
                P.set(P.COLOR, k);
                for (int j = 0; j < all.size(); j++) { all.get(j).sel = j == k; all.get(j).setSelected(j == k); all.get(j).invalidate(); }
                redraw();
            });
            all.add(s);
            sw.addView(s);
        }
        hs.addView(sw);
        col.addView(hs);
        Ui.top(col, 16);
        c.addView(col);

        Ui.Pane lay = Ui.card(this);
        if (face.scene == null) {
            lay.addView(head("Size"));
            lay.addView(new Ui.Slide(this, "Clock size", 60, 112, P.i(P.SIZE, 100), v -> { P.set(P.SIZE, v); redraw(); }), margin(Ui.lp(-1, -2, 0), 4));
            lay.addView(head("Position"), margin(Ui.lp(-1, -2, 0), 14));
            lay.addView(seg(P.POS, 1, "Top", "Middle", "Bottom"), margin(Ui.lp(-1, -2, 0), 10));
        } else if ("depth".equals(face.id)) {
            lay.addView(head("Your depth clock"));
            lay.addView(Ui.button(this, "Open the depth studio", false, this::studio), margin(Ui.lp(-1, -2, 0), 12));
        }
        lay.addView(head("Hour format"), lay.getChildCount() == 0 ? Ui.lp(-1, -2, 0) : margin(Ui.lp(-1, -2, 0), 20));
        lay.addView(seg(P.CLOCK, 0, "Same as phone", "12-hour", "24-hour"), margin(Ui.lp(-1, -2, 0), 10));
        Ui.top(lay, 16);
        c.addView(lay);

        Ui.Pane sh = Ui.card(this);
        sh.addView(head("Show with the clock"));
        toggle(sh, "Date", null, P.DATE, true, null);
        toggle(sh, "Battery", null, P.BATT, true, null);
        toggle(sh, "Seconds", "On clocks that have them. Uses a little more battery.", P.SECONDS, false, null);
        toggle(sh, "हिन्दी अंक", "Hindi numerals and dates, like १०:४५", P.NAGARI, false, null);
        Ui.top(sh, 16);
        c.addView(sh);

        Ui.Pane own = Ui.card(this);
        own.addView(head("Your words"));
        own.addView(body("Shown on the Likha clock. A name, a line, a reminder."), margin(Ui.lp(-1, -2, 0), 6));
        EditText e = new EditText(this);
        e.setText(P.s(P.TEXT, ""));
        e.setHint("Write something");
        e.setHintTextColor(Skin.ink(.55f));
        e.setTextColor(Skin.s.ink);
        e.setTypeface(Type.kalam);
        e.setTextSize(20);
        e.setBackground(null);
        e.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(12));
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            public void onTextChanged(CharSequence s, int a, int b, int d) { }
            public void afterTextChanged(Editable s) { P.set(P.TEXT, s.toString()); redraw(); }
        });
        Ui.Pane field = new Ui.Pane(this);
        field.rad = 18; field.solid = Skin.ink(.12f);
        field.addView(e, Ui.lp(-1, -2, 0));
        own.addView(field, margin(Ui.lp(-1, -2, 0), 12));
        own.addView(Ui.button(this, "Use the Likha clock", false, () -> { P.set(P.FACE, "likha"); redraw(); }), margin(Ui.lp(-1, -2, 0), 12));
        Ui.top(own, 16);
        c.addView(own);

        Ui.Pane pic = Ui.card(this);
        pic.addView(head("Your photo"));
        pic.addView(body("Shown dimmed behind the time on the Your photo clock."), margin(Ui.lp(-1, -2, 0), 6));
        pic.addView(Ui.button(this, "Choose a photo", false, () -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            try { startActivityForResult(i, 7); } catch (RuntimeException x) { toast("No photo app was found on this phone"); }
        }), margin(Ui.lp(-1, -2, 0), 14));
        Ui.top(pic, 16);
        c.addView(pic);
    }

    private Ui.Seg seg(String key, int def, String... names) {
        return new Ui.Seg(this, names, Math.min(names.length - 1, P.i(key, def)), i -> { P.set(key, i); redraw(); });
    }


    private void toggle(LinearLayout to, String name, String sub, String key, boolean def, Runnable onEnable) {
        LinearLayout r = Ui.row(this), tx = Ui.col(this);
        tx.addView(Ui.text(this, name, 16.5f, Type.medium, Skin.s.ink));
        if (sub != null) tx.addView(Ui.text(this, sub, 14, Type.medium, Skin.ink(.74f)), margin(Ui.lp(-1, -2, 0), 3));
        LinearLayout.LayoutParams p = Ui.lp(0, -2, 1);
        p.rightMargin = Ui.dp(14);
        r.addView(tx, p);
        Ui.Toggle t = new Ui.Toggle(this, P.b(key, def), false, name, v -> { P.set(key, v); redraw(); if (v && onEnable != null) onEnable.run(); });
        r.addView(t);
        r.setOnClickListener(v -> t.performClick());
        r.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Ui.top(r, 8);
        to.addView(r);
    }

    // ---- Settings ----------------------------------------------------------------------------

    private static final int[] TIMERS = {0, 1, 5, 30, 120}, FLOORS = {0, 10, 15, 20, 30};
    private static int find(int[] a, int v) { for (int i = 0; i < a.length; i++) if (a[i] == v) return i; return 0; }

    private void settings(LinearLayout c) {
        title(c, "Settings", null);

        Ui.Pane w = Ui.card(this);
        w.addView(head("Keep the clock on for"));
        w.addView(new Ui.Seg(this, new String[]{"Always", "1 min", "5 min", "30 min", "2 hrs"}, find(TIMERS, P.i(P.TIMER, 0)), i -> P.set(P.TIMER, TIMERS[i])), margin(Ui.lp(-1, -2, 0), 12));
        w.addView(head("Stop when battery reaches"), margin(Ui.lp(-1, -2, 0), 20));
        w.addView(new Ui.Seg(this, new String[]{"Never", "10%", "15%", "20%", "30%"}, find(FLOORS, P.i(P.MIN_BATT, 15)), i -> P.set(P.MIN_BATT, FLOORS[i])), margin(Ui.lp(-1, -2, 0), 12));
        toggle(w, "Only while charging", "Turns your phone into a bedside clock", P.CHARGE_ONLY, false, null);
        toggle(w, "Off in pocket or face down", "Cuts the backlight fully while the sensor is covered", P.POCKET, P.pocket(), null);
        toggle(w, "Adjust to room light", "Dimmer in the dark, brighter outdoors", P.AUTODIM, true, null);
        toggle(w, "Quiet hours", "No clock while you sleep", P.NIGHT, false, null);
        LinearLayout hrs = Ui.row(this);
        hrs.addView(time("From", P.NIGHT_FROM, 23 * 60 + 30), Ui.lp(0, -2, 1));
        LinearLayout.LayoutParams rp = Ui.lp(0, -2, 1);
        rp.leftMargin = Ui.dp(10);
        hrs.addView(time("Until", P.NIGHT_TO, 6 * 60), rp);
        Ui.top(hrs, 10);
        w.addView(hrs);
        Ui.top(w, 18);
        c.addView(w);

        Ui.Pane g = Ui.card(this);
        g.addView(head("To leave the clock"));
        g.addView(seg(P.WAKE, 0, "Double tap", "Single tap"), margin(Ui.lp(-1, -2, 0), 12));
        g.addView(body("Swiping up always works too."), margin(Ui.lp(-1, -2, 0), 8));
        g.addView(head("Power button on the clock"), margin(Ui.lp(-1, -2, 0), 20));
        g.addView(seg(P.POWER, 0, "Opens lock screen", "Screen fully off"), margin(Ui.lp(-1, -2, 0), 12));
        Ui.top(g, 16);
        c.addView(g);

        Ui.Pane th = Ui.card(this);
        th.setPadding(0, Ui.dp(18), 0, Ui.dp(18));
        TextView a = head("App theme");
        a.setPadding(Ui.dp(20), 0, 0, Ui.dp(12));
        th.addView(a);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        hs.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        LinearLayout r = Ui.row(this);
        for (int i = 0; i < Skin.ALL.length; i++) {
            int k = i;
            Skin s = Skin.ALL[i];
            LinearLayout one = Ui.col(this);
            one.setGravity(Gravity.CENTER_HORIZONTAL);
            one.addView(new Chip(this, s, s == Skin.s), Ui.lp(Ui.dp(74), Ui.dp(96), 0));
            one.addView(Ui.text(this, s.name, 14, s == Skin.s ? Type.bold : Type.medium, Skin.s.ink), margin(Ui.lp(-2, -2, 0), 6));
            one.setContentDescription(s.name + " theme");
            one.setSelected(s == Skin.s);
            one.setOnClickListener(v -> { if (P.i(P.THEME, 0) == k) return; Ui.tap(v); P.set(P.THEME, k); scrollY[3] = pages[3].getScrollY(); fade(); });
            Ui.squish(one);
            LinearLayout.LayoutParams q = Ui.lp(-2, -2, 0);
            q.rightMargin = Ui.dp(8);
            r.addView(one, q);
        }
        hs.addView(r);
        th.addView(hs);
        LinearLayout gl = Ui.col(this);
        gl.setPadding(Ui.dp(20), Ui.dp(22), Ui.dp(20), 0);
        gl.addView(head("Liquid glass"));
        gl.addView(new Ui.Seg(this, new String[]{"Auto", "Lite", "Smooth", "Full"}, P.i(P.GLASS, 0), i -> { P.set(P.GLASS, i); scrollY[3] = pages[3].getScrollY(); stage.postDelayed(this::fade, 420); }), margin(Ui.lp(-1, -2, 0), 12));
        gl.addView(body("Auto picks what this phone runs smoothly. Choose Lite if the app ever feels slow."), margin(Ui.lp(-1, -2, 0), 8));
        toggle(gl, "Opening animation", "The clocks, the hero and the lamp that lights when Jyot opens", P.INTRO, true, null);
        th.addView(gl);
        Ui.top(th, 16);
        c.addView(th);

        setup(c, "Permissions");

        Ui.Pane sv = Ui.card(this);
        sv.addView(head("Clock on the charger"));
        sv.addView(body("Android can open Jyot by itself as the phone's screen saver, even on phones that block apps on the lock screen. Pick Jyot in the list, and set it to start while charging."), margin(Ui.lp(-1, -2, 0), 6));
        sv.addView(Ui.button(this, "Open screen saver settings", false, () -> Setup.open(this, new Intent(Settings.ACTION_DREAM_SETTINGS), new Intent(Settings.ACTION_DISPLAY_SETTINGS))), margin(Ui.lp(-1, -2, 0), 14));
        Ui.top(sv, 16);
        c.addView(sv);

        Ui.Pane rp2 = Ui.card(this);
        rp2.addView(head("Clock not showing?"));
        String notes = P.s(P.NOTES, "");
        rp2.addView(body(notes.isEmpty() ? "Turn Jyot on and lock your phone once. What happened will be listed here." : "Last time: " + notes.split("\n")[0].replaceFirst("^.*?  ", "") + "."), margin(Ui.lp(-1, -2, 0), 6));
        rp2.addView(body("The report has your phone model, Android version, Jyot's settings and its last results. It stays on this phone until you paste it somewhere."), margin(Ui.lp(-1, -2, 0), 8));
        rp2.addView(Ui.button(this, "Copy report", false, () -> {
            ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("Jyot report", Setup.report(this)));
            toast("Report copied");
        }), margin(Ui.lp(-1, -2, 0), 14));
        Ui.top(rp2, 16);
        c.addView(rp2);

        Ui.Pane ab = Ui.card(this);
        ab.addView(head("About Jyot"));
        ab.addView(body("Free and open source. No ads, no account, no tracking. Jyot does not ask for internet permission, so it has no way to load an ad or send your data.\n\nVersion " + BuildConfig.VERSION_NAME), margin(Ui.lp(-1, -2, 0), 6));
        ab.addView(Ui.button(this, "Open on GitHub", false, () -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(REPO))); } catch (RuntimeException e) { toast("No browser was found on this phone"); } }), margin(Ui.lp(-1, -2, 0), 16));
        Ui.top(ab, 16);
        c.addView(ab);
    }

    private void fade() {
        stage.animate().alpha(0).setDuration(140).withEndAction(this::build).start();
    }

    private View time(String name, String key, int def) {
        Ui.Pane[] b = new Ui.Pane[1];
        b[0] = Ui.button(this, name + "  " + clockText(P.i(key, def)), false, () -> {
            int v = P.i(key, def);
            new TimePickerDialog(this, Skin.s.light ? android.R.style.Theme_Material_Light_Dialog_Alert : android.R.style.Theme_Material_Dialog_Alert, (p, h, m) -> {
                P.set(key, h * 60 + m);
                ((TextView) b[0].getChildAt(0)).setText(name + "  " + clockText(h * 60 + m));
            }, v / 60, v % 60, android.text.format.DateFormat.is24HourFormat(this)).show();
        });
        return b[0];
    }

    private String clockText(int m) {
        int h = m / 60;
        if (android.text.format.DateFormat.is24HourFormat(this)) return Moment.two(h) + ":" + Moment.two(m % 60);
        return (h % 12 == 0 ? 12 : h % 12) + ":" + Moment.two(m % 60) + (h < 12 ? " am" : " pm");
    }

    static class Chip extends View {
        private final Skin s;
        private final boolean on;
        Chip(Context c, Skin s, boolean on) { super(c); this.s = s; this.on = on; }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = Ui.dp(22), e = Ui.dp(on ? 5 : 1);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            RectF q = new RectF(e, e, w - e, h - e);
            p.setColor(s.base);
            c.drawRoundRect(q, r - e, r - e, p);
            float[][] at = {{.2f, .12f, .8f}, {.95f, .4f, .75f}, {.3f, .75f, .8f}, {.95f, .95f, .7f}};
            for (int i = 0; i < 4; i++) {
                p.setShader(new android.graphics.RadialGradient(w * at[i][0], h * at[i][1], w * at[i][2], s.pools[i], s.pools[i] & 0xFFFFFF, android.graphics.Shader.TileMode.CLAMP));
                c.drawRoundRect(q, r - e, r - e, p);
            }
            p.setShader(null);
            p.setColor(s.accent);
            c.drawCircle(w / 2, h * .74f, Ui.dp(9), p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Ui.dp(on ? 2.5f : 1)); p.setColor(on ? Skin.s.ink : 0x59FFFFFF);
            q.set(0, 0, w, h);
            q.inset(p.getStrokeWidth() / 2, p.getStrokeWidth() / 2);
            c.drawRoundRect(q, r, r, p);
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    // ---- System ------------------------------------------------------------------------------

    @Override protected void onActivityResult(int q, int res, Intent i) {
        super.onActivityResult(q, res, i);
        if (q != 7 || res != RESULT_OK || i == null || i.getData() == null) return;
        Uri u = i.getData();
        int max = Pics.max(this);
        new Thread(() -> {
            boolean ok = savePhoto(u, max);
            runOnUiThread(() -> {
                if (!ok) { toast("That photo could not be opened. Try another one."); return; }
                FaceView.photoChanged();
                P.set(P.FACE, "photo");
                if (!isDestroyed()) redraw();
            });
        }).start();
    }

    private boolean savePhoto(Uri u, int max) {
        Bitmap b = Pics.open(this, u, max);
        if (b == null) return false;
        try (FileOutputStream f = new FileOutputStream(FaceView.photoFile(this))) { return b.compress(Bitmap.CompressFormat.JPEG, 88, f); }
        catch (IOException e) { return false; }
    }

    private final BroadcastReceiver tick = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { redraw(); } };

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        Ui.back = back;
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_POWER_DISCONNECTED);
        registerReceiver(tick, f);
        if (intro == null) back.start();
        AodService.sync(this);
        if (!fresh && pages[tab] != null) again(); // permissions may have changed while the user was in system settings
        fresh = false;
    }

    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        if (back != null) back.stop();
        unregisterReceiver(tick);
    }

    @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { super.onRequestPermissionsResult(q, p, r); again(); }

    @Override public void onConfigurationChanged(android.content.res.Configuration n) {
        super.onConfigurationChanged(n);
        Ui.d = getResources().getDisplayMetrics().density;
        intro = null; // turning the phone ends the opening
        build();
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (tab != 0 && nav != null) { nav.pick(0, true); show(0); } else super.onBackPressed();
    }
}
