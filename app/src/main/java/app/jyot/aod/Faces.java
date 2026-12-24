package app.jyot.aod;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** The clock collection. Every design here is original to Jyot. */
final class Faces {
    interface Draw { void draw(Pen p); }

    static final class Face {
        final String id, name, tag;
        final float h;
        final Draw body;
        Draw back, scene;
        boolean ownDate, ownBatt, seconds, hindi;
        Face(String id, String name, String tag, float h, Draw body) { this.id = id; this.name = name; this.tag = tag; this.h = h; this.body = body; }
        Face date() { ownDate = true; return this; }
        Face batt() { ownBatt = true; return this; }
        Face secs() { seconds = true; return this; }
        Face hi() { hindi = true; return this; }
        Face back(Draw d) { back = d; return this; }
        /** A face that paints the whole screen itself, clock included. */
        static Face scene(String id, String name, Draw d) { Face f = new Face(id, name, "Depth", 100, null); f.scene = d; return f; }
    }

    static final int[][] COLORS = {
            {0xFFFFB03A, 0xFFFF5B2E}, {0xFFF4F1EC, 0xFFB9B4AB}, {0xFF6FE3C4, 0xFF1FA58F}, {0xFF8FC1FF, 0xFF3F6BFF},
            {0xFFFF8FB8, 0xFFFF3D77}, {0xFFD6F24B, 0xFF6CC51D}, {0xFFFF7A5C, 0xFFD7263D}, {0xFFC9A7FF, 0xFF7B4DFF},
            {0xFFFFE27A, 0xFFFFB800}, {0xFF7DEBFF, 0xFF12A5D6}, {0xFFFFC7A1, 0xFFE07B4F}, {0xFFFF6FD8, 0xFF5B7CFF}};
    static final String[] COLOR_NAMES = {"Flame", "Moonlight", "Mint", "Sky", "Rose", "Lime", "Chilli", "Violet", "Haldi", "Ice", "Clay", "Neon"};

    static final Paint.Align C = Paint.Align.CENTER, L = Paint.Align.LEFT, R = Paint.Align.RIGHT;

    private static Face anime(String id, String name, Draw d) { Face f = new Face(id, name, "Anime", 100, null); f.scene = d; return f; }

    static final Face[] ALL = {
            Face.scene("depth", "Your photo, in depth", Depth::own),
            anime("roshan", "Roshan", Anime::roshan),
            anime("toli", "Toli", Anime::toli),
            anime("samar", "Samar", Anime::samar),
            anime("agnika", "Agnika", Anime::agnika),
            anime("megh", "Megh", Anime::megh),
            anime("gopu", "Gopu", Anime::gopu),
            anime("chandrika", "Chandrika", Anime::chandrika),
            anime("vajra", "Vajra", Anime::vajra),
            Face.scene("kamal", "Kamal", Depth::kamal),
            Face.scene("himalaya", "Himalaya", Depth::himalaya),
            Face.scene("ghat", "Ghat", Depth::ghat),
            Face.scene("sheher", "Sheher", Depth::sheher),
            new Face("diya", "Diya", "Desi", 214, Faces::diya),
            new Face("pillar", "Pillar", "Bold", 322, Faces::pillar),
            new Face("drop", "Boond", "Info", 250, Faces::drop).batt(),
            new Face("hair", "Hairline", "Minimal", 104, Faces::hair).secs(),
            new Face("ghadi", "Ghadi", "Analog", 252, Faces::ghadi).secs(),
            new Face("ank", "Ank", "Desi", 132, Faces::ank).hi(),
            new Face("chaand", "Chaand", "Analog", 268, Faces::chaand),
            new Face("rangoli", "Rangoli", "Desi", 296, Faces::rangoli),
            new Face("outline", "Outline", "Bold", 250, Faces::outline),
            new Face("words", "Spoken", "Minimal", 190, Faces::words),
            new Face("bol", "Bol", "Desi", 216, Faces::bol).hi(),
            new Face("arena", "Arena", "Info", 214, Faces::arena).batt().date().secs(),
            new Face("orbit", "Orbit", "Analog", 270, Faces::orbit).secs(),
            new Face("platform", "Platform", "Desi", 196, Faces::platform).date().batt(),
            new Face("tower", "Sideways", "Bold", 420, Faces::tower),
            new Face("suraj", "Suraj", "Analog", 232, Faces::suraj),
            new Face("tuner", "Tuner", "Analog", 196, Faces::tuner),
            new Face("segment", "Segment", "Bold", 112, Faces::segment).secs(),
            new Face("month", "Month", "Info", 330, Faces::month).date(),
            new Face("dots", "Dotwork", "Minimal", 110, Faces::dots),
            new Face("tube", "Tube", "Bold", 126, Faces::tube),
            new Face("likha", "Likha", "Minimal", 176, Faces::likha),
            new Face("edge", "Kinara", "Info", 120, Faces::edge).back(Faces::edgeBack).batt(),
            new Face("photo", "Your photo", "Info", 100, Faces::photo).back(Faces::photoBack),
    };

    static Face byId(String id) {
        for (Face f : ALL) if (f.id.equals(id)) return f;
        return byId("diya");
    }

    // ---- faces -------------------------------------------------------------------------------

    static void flame(Pen p, float cx, float base, float h, int in, int out) {
        float w = h * .33f;
        Path f = p.path;
        f.rewind();
        f.moveTo(cx + h * .04f, base - h);
        f.cubicTo(cx + h * .08f, base - h * .72f, cx + w * 1.25f, base - h * .52f, cx + w, base - h * .24f);
        f.cubicTo(cx + w * .85f, base - h * .02f, cx + w * .35f, base, cx, base);
        f.cubicTo(cx - w * .35f, base, cx - w * .9f, base - h * .04f, cx - w, base - h * .26f);
        f.cubicTo(cx - w * 1.1f, base - h * .52f, cx - h * .06f, base - h * .66f, cx + h * .04f, base - h);
        f.close();
        p.fill(out).setShader(new RadialGradient(cx, base - h * .22f, h * .78f, new int[]{Pen.mix(in, 0xFFFFFFFF, .75f), in, out}, new float[]{0, .38f, 1}, Shader.TileMode.CLAMP));
        p.c.drawPath(f, p.p);
    }

    static void diya(Pen p) {
        Moment t = p.t;
        flame(p, 180, 84, 80, t.a, t.b);
        Path b = p.path;
        b.rewind();
        b.moveTo(132, 92); b.quadTo(180, 104, 228, 92); b.cubicTo(222, 118, 202, 126, 180, 126); b.cubicTo(158, 126, 138, 118, 132, 92); b.close();
        p.fill(t.b).setShader(p.grad(180, 92, 180, 126, t.b, Pen.mix(t.b, 0xFF000000, .72f)));
        p.c.drawPath(b, p.p);
        p.num(t.hh + ":" + t.mm, 180, 154, 60, 300, Type.thin, Pen.INK, C);
    }

    static void pillar(Pen p) {
        Moment t = p.t;
        p.num(t.hh, 180, 0, 154, 300, Type.tower, t.a, C, p.grad(0, 0, 0, 154, t.a, t.b), 0);
        p.num(t.mm, 180, 168, 154, 300, Type.tower, Pen.INK, C);
    }

    static void drop(Pen p) {
        Moment t = p.t;
        Canvas c = p.c;
        float cx = 180, cy = 125, r = 118, lv = cy + r - 2 * r * Math.max(.04f, Math.min(.97f, t.batt / 100f));
        c.save();
        Path k = p.path;
        k.rewind(); k.addCircle(cx, cy, r - 7, Path.Direction.CW);
        c.clipPath(k);
        for (int i = 0; i < 2; i++) {
            Path w = new Path();
            float ph = i * 140 + t.m * 36, amp = i == 0 ? 8 : 6, y0 = lv - (i == 0 ? 7 : 0);
            w.moveTo(cx - r, cy + r);
            for (float x = -r; x <= r; x += 6) w.lineTo(cx + x, y0 + Pen.sin(x * 1.9 + ph) * amp);
            w.lineTo(cx + r, cy + r); w.close();
            p.fill(t.a).setShader(p.grad(0, lv - 10, 0, cy + r, Pen.alpha(i == 0 ? t.b : t.a, i == 0 ? .45f : .85f), Pen.alpha(t.b, .55f)));
            c.drawPath(w, p.p);
        }
        c.restore();
        p.arc(cx, cy, r, 0, 360, 2, Pen.alpha(t.a, .75f));
        p.arc(cx, cy, r - 15, 198, 44, 4, 0x66FFFFFF);
        p.num(t.hh + ":" + t.mm, cx, 92, 50, 180, Type.bold, 0xFFFFFFFF, C);
        p.text(t.d(t.batt + "%") + (t.charging ? " charging" : ""), cx, 172, 17, Type.medium, 0xE6FFFFFF, C);
    }

    static void hair(Pen p) {
        Moment t = p.t;
        p.num(t.hh + ":" + t.mm, 180, 0, 74, 316, Type.thin, Pen.INK, C);
        float k = t.seconds ? t.s / 60f : (t.h * 60 + t.m) / 1440f;
        p.line(24, 102, 336, 102, 1, 0x40FFFFFF);
        p.line(24, 102, 24 + 312 * k, 102, 2, t.a);
        p.dot(24 + 312 * k, 102, 3.6f, t.a);
    }

    static void hand(Pen p, float cx, float cy, float deg, float from, float to, float w, int col) {
        p.line(cx + Pen.sin(deg) * from, cy - Pen.cos(deg) * from, cx + Pen.sin(deg) * to, cy - Pen.cos(deg) * to, w, col);
    }

    static void ghadi(Pen p) {
        Moment t = p.t;
        float cx = 180, cy = 126;
        for (int i = 0; i < 60; i++) {
            boolean big = i % 5 == 0;
            if (i % 15 == 0) continue;
            hand(p, cx, cy, i * 6, big ? 104 : 117, 121, big ? 3 : 1.2f, big ? 0xCCFFFFFF : 0x59FFFFFF);
        }
        String[] n = {"12", "3", "6", "9"};
        for (int i = 0; i < 4; i++) p.num(t.d(n[i]), cx + Pen.sin(i * 90) * 107, cy - Pen.cos(i * 90) * 107 - 11, 22, 0, Type.bold, Pen.INK, C);
        float mn = t.m * 6, hr = (t.h % 12) * 30 + t.m * .5f;
        hand(p, cx, cy, hr, 0, 24, 3, Pen.INK);
        hand(p, cx, cy, hr, 24, 60, 12, t.a);
        hand(p, cx, cy, mn, 0, 24, 3, Pen.INK);
        hand(p, cx, cy, mn, 24, 92, 7, Pen.INK);
        if (t.seconds) hand(p, cx, cy, t.s * 6, -18, 98, 1.6f, t.b);
        p.dot(cx, cy, 6, Pen.INK);
        p.dot(cx, cy, 2.4f, 0xFF000000);
    }

    static void ank(Pen p) {
        Moment t = p.t;
        p.num(Words.nagari(t.hh), 166, 8, 104, 142, Type.rozha, t.a, R, p.grad(0, 8, 0, 112, t.a, t.b), 0);
        p.num(Words.nagari(t.mm), 194, 8, 104, 142, Type.rozha, Pen.INK, L);
        p.line(180, 10, 180, 122, 2.4f, Pen.alpha(t.a, .8f));
    }

    static void chaand(Pen p) {
        Moment t = p.t;
        double ph = Moment.moon(t.cal.getTimeInMillis());
        float cx = 180, cy = 84, r = 80;
        p.dot(cx, cy, r, 0xFF17191F);
        // Lit part: a half disc plus or minus the ellipse of the terminator.
        boolean waxing = ph < .5;
        float k = (float) Math.cos(ph * 2 * Math.PI);
        Path m = new Path();
        m.addArc(new android.graphics.RectF(cx - r, cy - r, cx + r, cy + r), -90, waxing ? 180 : -180);
        float ex = Math.max(.5f, Math.abs(k) * r);
        boolean bulge = k < 0; // gibbous
        m.arcTo(new android.graphics.RectF(cx - ex, cy - r, cx + ex, cy + r), 90, (waxing ? 1 : -1) * (bulge ? 180 : -180), false);
        m.close();
        p.c.save();
        p.c.clipPath(m);
        p.fill(Pen.INK).setShader(new RadialGradient(cx - 20, cy - 24, r * 1.7f, Pen.mix(t.a, 0xFFFFFFFF, .72f), Pen.mix(t.b, 0xFF807A72, .5f), Shader.TileMode.CLAMP));
        p.c.drawCircle(cx, cy, r, p.p);
        float[][] cr = {{-28, -30, 17}, {24, -12, 12}, {-8, 22, 20}, {36, 30, 10}, {-46, 14, 9}, {10, -50, 8}, {8, 56, 9}};
        for (float[] q : cr) { p.dot(cx + q[0], cy + q[1], q[2], 0x1F000000); p.arc(cx + q[0], cy + q[1], q[2], 20, 120, 1.2f, 0x40FFFFFF); }
        p.c.restore();
        p.num(t.hh + ":" + t.mm, 180, 204, 58, 300, Type.light, Pen.INK, C);
    }

    static void rangoli(Pen p) {
        Moment t = p.t;
        Canvas c = p.c;
        float cx = 180, cy = 148;
        int hr = t.h % 12 == 0 ? 12 : t.h % 12;
        for (int i = 0; i < 12; i++) {
            c.save();
            c.rotate(i * 30, cx, cy);
            boolean on = i < hr;
            Path q = p.path;
            q.rewind(); q.moveTo(cx, cy - 68); q.cubicTo(cx + 27, cy - 88, cx + 18, cy - 112, cx, cy - 124); q.cubicTo(cx - 18, cy - 112, cx - 27, cy - 88, cx, cy - 68); q.close();
            if (on) { p.fill(t.a).setShader(p.grad(cx, cy - 124, cx, cy - 68, t.a, t.b)); c.drawPath(q, p.p); p.dot(cx, cy - 98, 3, 0xCC000000); }
            else { c.drawPath(q, p.stroke(Pen.alpha(t.a, .42f), 1.4f)); }
            c.restore();
        }
        for (int i = 0; i < 60; i++) {
            float r = 140;
            boolean on = i < t.m || i == 0 && t.m == 0;
            p.dot(cx + Pen.sin(i * 6) * r, cy - Pen.cos(i * 6) * r, i % 5 == 0 ? 3 : 1.9f, on ? Pen.INK : 0x40FFFFFF);
        }
        p.num(t.hh + ":" + t.mm, cx, cy - 16, 32, 106, Type.bold, Pen.INK, C);
    }

    static void outline(Pen p) {
        Moment t = p.t;
        p.num(t.hh, 28, 0, 140, 230, Type.wide, t.a, L, p.grad(0, 0, 0, 140, t.a, t.b), 0);
        p.num(t.mm, 332, 108, 140, 230, Type.wide, 0xFF000000, R);
        p.num(t.mm, 332, 108, 140, 230, Type.wide, Pen.INK, R, null, 2.2f);
    }

    static void words(Pen p) {
        Moment t = p.t;
        String[] w = Words.english(t.h, t.m);
        float lh = 58, y = (190 - w.length * lh) / 2 + 44;
        for (int i = 0; i < w.length; i++, y += lh) p.fit(w[i], 34, y, 62, 296, Type.medium, i == w.length - 1 ? t.a : Pen.INK, L);
    }

    static void bol(Pen p) {
        Moment t = p.t;
        String[] w = Words.hindi(t.h, t.m);
        float lh = 70, y = (216 - w.length * lh) / 2 + 52;
        for (int i = 0; i < w.length; i++, y += lh) p.fit(w[i], 34, y, 58, 296, Type.rozha, i == (w.length == 3 ? 1 : 0) ? t.a : Pen.INK, L);
    }

    static void arena(Pen p) {
        Moment t = p.t;
        Path q = p.path;
        q.rewind();
        q.moveTo(28, 40); q.lineTo(28, 14); q.lineTo(42, 0); q.lineTo(140, 0);
        q.moveTo(332, 174); q.lineTo(332, 200); q.lineTo(318, 214); q.lineTo(220, 214);
        p.stroke(t.a, 2.4f); p.c.drawPath(q, p.p);
        p.num(t.hh, 164, 46, 78, 126, Type.chakra, t.a, R);
        p.num(t.mm, 196, 46, 78, 126, Type.chakra, Pen.INK, L);
        for (int i = 0; i < 2; i++) p.round(175, 66 + i * 30, 185, 76 + i * 30, 1, p.fill(t.b));
        SimpleDateFormat f = new SimpleDateFormat("EEE dd MMM", Locale.ENGLISH);
        if (t.showDate) p.text(f.format(t.cal.getTime()).toUpperCase(Locale.ENGLISH), 38, 26, 15, Type.chakra, 0xCCFFFFFF, L);
        p.text(t.seconds ? t.ss : t.h < 12 ? "AM" : "PM", 322, 26, 15, Type.chakra, t.a, R);
        int n = 20, on = Math.round(t.batt / 5f);
        for (int i = 0; i < n; i++) {
            float x = 38 + i * 11.6f;
            Path b = new Path();
            b.moveTo(x + 5, 152); b.lineTo(x + 13, 152); b.lineTo(x + 8, 168); b.lineTo(x, 168); b.close();
            p.c.drawPath(b, p.fill(i < on ? Pen.mix(t.b, t.a, i / 19f) : 0x2BFFFFFF));
        }
        p.text(t.batt + "%", 324, 166, 18, Type.chakra, Pen.INK, R);
        p.text(t.charging ? "CHARGING" : "BATTERY", 38, 196, 12, Type.chakra, 0x99FFFFFF, L);
    }

    static void orbit(Pen p) {
        Moment t = p.t;
        float cx = 180, cy = 135, mn = t.m * 6, hr = (t.h % 12) * 30 + t.m * .5f;
        p.arc(cx, cy, 124, 0, 360, 1.2f, 0x4DFFFFFF);
        p.arc(cx, cy, 90, 0, 360, 1.2f, 0x4DFFFFFF);
        if (mn > 0) p.arc(cx, cy, 124, -90, mn, 3, Pen.alpha(Pen.INK, .85f));
        if (hr > 0) p.arc(cx, cy, 90, -90, hr, 3, t.a);
        p.dot(cx + Pen.sin(mn) * 124, cy - Pen.cos(mn) * 124, 8, Pen.INK);
        p.fill(t.a).setShader(p.grad(0, cy - 90, 0, cy + 90, t.a, t.b));
        p.c.drawCircle(cx + Pen.sin(hr) * 90, cy - Pen.cos(hr) * 90, 13, p.p);
        if (t.seconds) p.dot(cx + Pen.sin(t.s * 6) * 107, cy - Pen.cos(t.s * 6) * 107, 3, t.b);
        p.num(t.hh + ":" + t.mm, cx, cy - 16, 32, 124, Type.wide, Pen.INK, C);
    }

    static void platform(Pen p) {
        Moment t = p.t;
        p.round(18, 0, 342, 196, 8, p.stroke(Pen.alpha(t.a, .4f), 1.6f));
        SimpleDateFormat f = new SimpleDateFormat("EEE dd MMM", Locale.ENGLISH);
        if (t.showDate) DotFont.draw(p, f.format(t.cal.getTime()).toUpperCase(Locale.ENGLISH), 180, 18, 3.6f, t.a, 0);
        DotFont.draw(p, Moment.two(t.h24 ? t.h : t.h % 12 == 0 ? 12 : t.h % 12) + ":" + Moment.two(t.m), 180, 60, 9.6f, t.a, .1f);
        if (t.showBatt) DotFont.draw(p, (t.charging ? "CHARGING " : "BATTERY ") + t.batt + "%", 180, 152, 3.1f, t.b, 0);
    }

    static void tower(Pen p) {
        Moment t = p.t;
        p.c.save();
        p.c.translate(180, 210);
        p.c.rotate(-90);
        p.num(t.hh, -14, -118, 236, 190, Type.tower, t.a, R, p.grad(-200, 0, 0, 0, t.b, t.a), 0);
        p.num(t.mm, 14, -118, 236, 190, Type.tower, Pen.INK, L);
        p.c.restore();
    }

    static void suraj(Pen p) {
        Moment t = p.t;
        // Six in the morning at the left horizon, noon at the top, six in the evening at the right.
        float hrs = t.h + t.m / 60f, deg = (hrs - 6) * 15, cx = 180, cy = 128, r = 116;
        p.c.save();
        p.c.clipRect(0, -20, 360, cy);
        p.stroke(0x66FFFFFF, 1.6f).setPathEffect(new DashPathEffect(new float[]{2, 6}, 0));
        p.r.set(cx - r, cy - r, cx + r, cy + r);
        p.c.drawArc(p.r, 180, 180, false, p.p);
        boolean day = deg >= 0 && deg <= 180;
        float a = day ? deg : (deg + 360) % 180; // at night the moon travels the same arc
        float x = cx - Pen.cos(a) * r, y = cy - Pen.sin(a) * r;
        if (day) {
            p.arc(cx, cy, r, 180, a, 2.4f, t.a);
            p.fill(t.a).setShader(new RadialGradient(x, y, 20, Pen.mix(t.a, 0xFFFFFFFF, .5f), t.b, Shader.TileMode.CLAMP));
            p.c.drawCircle(x, y, 17, p.p);
        } else {
            p.dot(x, y, 14, Pen.INK);
            p.dot(x + 6, y - 4, 12, 0xFF000000);
        }
        p.c.restore();
        p.line(24, cy, 336, cy, 1.4f, 0x80FFFFFF);
        p.num(t.hh + ":" + t.mm, 180, 160, 64, 300, Type.medium, Pen.INK, C);
    }

    static void tuner(Pen p) {
        Moment t = p.t;
        float now = t.h + t.m / 60f, per = 92;
        for (int q = (int) Math.floor((now - 2) * 12); q <= (now + 2) * 12; q++) {
            float v = q / 12f, x = 180 + (v - now) * per;
            if (x < 16 || x > 344) continue;
            float fade = 1 - Math.abs(x - 180) / 180;
            boolean hr = q % 12 == 0, half = q % 6 == 0;
            p.line(x, 34, x, hr ? 74 : half ? 60 : 50, hr ? 2.4f : 1.2f, Pen.alpha(0xFFFFFFFF, (hr ? 1 : .6f) * fade));
            if (hr) {
                int h = Math.floorMod(Math.round(v), 24);
                if (!t.h24) h = h % 12 == 0 ? 12 : h % 12;
                p.text(t.d(String.valueOf(h)), x, 100, 22, Type.medium, Pen.alpha(0xFFFFFFFF, fade), C);
            }
        }
        p.line(180, 12, 180, 80, 3.4f, t.b);
        p.dot(180, 10, 5.5f, t.a);
        p.num(t.hh + ":" + t.mm, 180, 134, 60, 300, Type.wide, t.a, C);
    }

    private static final int[] SEG = {0x77, 0x24, 0x5D, 0x6D, 0x2E, 0x6B, 0x7B, 0x25, 0x7F, 0x6F};

    static void seg(Pen p, int d, float x, float y, float w, float h, float th) {
        // bit 0 top, 1 upper left, 2 upper right, 3 middle, 4 lower left, 5 lower right, 6 bottom
        float g = 1.6f, m = y + h / 2, e = th / 2;
        for (int i = 0; i < 7; i++) {
            boolean on = (SEG[d] >> i & 1) == 1;
            Path s = p.path;
            s.rewind();
            if (i == 0 || i == 3 || i == 6) {
                float cy = i == 0 ? y + e : i == 3 ? m : y + h - e, l = x + e + g, r = x + w - e - g;
                s.moveTo(l, cy); s.lineTo(l + e, cy - e); s.lineTo(r - e, cy - e); s.lineTo(r, cy); s.lineTo(r - e, cy + e); s.lineTo(l + e, cy + e);
            } else {
                float cx = i == 1 || i == 4 ? x + e : x + w - e, a = (i < 3 ? y + e : m) + g, b = (i < 3 ? m : y + h - e) - g;
                s.moveTo(cx, a); s.lineTo(cx + e, a + e); s.lineTo(cx + e, b - e); s.lineTo(cx, b); s.lineTo(cx - e, b - e); s.lineTo(cx - e, a + e);
            }
            s.close();
            p.c.drawPath(s, p.fill(on ? p.t.a : Pen.alpha(p.t.a, .11f)));
        }
    }

    static void segment(Pen p) {
        Moment t = p.t;
        int h = t.h24 ? t.h : t.h % 12 == 0 ? 12 : t.h % 12;
        int[] d = {h / 10, h % 10, t.m / 10, t.m % 10};
        float[] x = {26, 100, 196, 270};
        p.c.save();
        p.c.skew(-.07f, 0);
        p.c.translate(4, 0);
        for (int i = 0; i < 4; i++) seg(p, d[i], x[i], 0, 62, 112, 13);
        boolean blink = !t.seconds || t.s % 2 == 0;
        for (int i = 0; i < 2; i++) p.round(173, 32 + i * 38, 185, 44 + i * 38, 2, p.fill(Pen.alpha(t.a, blink ? 1 : .15f)));
        p.c.restore();
    }

    static void month(Pen p) {
        Moment t = p.t;
        p.num(t.hh + ":" + t.mm, 30, 0, 58, 230, Type.bold, Pen.INK, L);
        p.text(new SimpleDateFormat("MMMM", Locale.ENGLISH).format(t.cal.getTime()), 30, 100, 22, Type.medium, t.a, L);
        Calendar k = (Calendar) t.cal.clone();
        int today = k.get(Calendar.DAY_OF_MONTH), days = k.getActualMaximum(Calendar.DAY_OF_MONTH);
        k.set(Calendar.DAY_OF_MONTH, 1);
        int first = k.get(Calendar.DAY_OF_WEEK) - 1;
        String wd = "SMTWTFS";
        for (int i = 0; i < 7; i++) p.text(wd.substring(i, i + 1), 44 + i * 45.4f, 136, 14, Type.medium, i == 0 ? t.b : 0x80FFFFFF, C);
        for (int d = 1; d <= days; d++) {
            int q = first + d - 1;
            float x = 44 + q % 7 * 45.4f, y = 166 + q / 7 * 32;
            if (d == today) p.dot(x, y - 5.5f, 15, t.a);
            p.text(t.d(String.valueOf(d)), x, y, 17, d == today ? Type.bold : Type.medium, d == today ? 0xFF000000 : d < today ? 0x73FFFFFF : 0xE6FFFFFF, C);
        }
    }

    static void dots(Pen p) {
        Moment t = p.t;
        String s = Moment.two(t.h24 ? t.h : t.h % 12 == 0 ? 12 : t.h % 12) + ":" + Moment.two(t.m);
        DotFont.draw(p, s, 180, 8, 12.4f, t.a, .13f);
    }

    // Single-stroke digits on a 50 x 100 grid, used by the glass-tube face.
    static Path tubeDigit(int d) {
        Path q = new Path();
        android.graphics.RectF r = new android.graphics.RectF();
        switch (d) {
            case 0: r.set(0, 0, 50, 100); q.addRoundRect(r, 25, 25, Path.Direction.CW); break;
            case 1: q.moveTo(10, 16); q.lineTo(30, 0); q.lineTo(30, 100); break;
            case 2: q.moveTo(0, 25); r.set(0, 0, 50, 50); q.arcTo(r, 180, 205); q.lineTo(0, 100); q.lineTo(50, 100); break;
            case 3: q.moveTo(2, 0); q.lineTo(48, 0); q.lineTo(22, 40); r.set(-10, 40, 50, 100); q.arcTo(r, -84, 224); break;
            case 4: q.moveTo(36, 100); q.lineTo(36, 0); q.lineTo(0, 68); q.lineTo(50, 68); break;
            case 5: q.moveTo(46, 0); q.lineTo(6, 0); q.lineTo(3, 44); r.set(-10, 38, 50, 100); q.arcTo(r, -118, 258); break;
            case 6: q.moveTo(36, 0); q.quadTo(0, 36, 0, 72); r.set(0, 47, 50, 100); q.arcTo(r, 180, 359.9f); break;
            case 7: q.moveTo(0, 0); q.lineTo(50, 0); q.lineTo(16, 100); break;
            case 8: r.set(4, 0, 46, 45); q.addOval(r, Path.Direction.CW); r.set(0, 45, 50, 100); q.addOval(r, Path.Direction.CW); break;
            default: q.moveTo(14, 100); q.quadTo(50, 64, 50, 28); r.set(0, 0, 50, 53); q.arcTo(r, 0, -359.9f);
        }
        return q;
    }

    static void tube(Pen p) {
        Moment t = p.t;
        int h = t.h24 ? t.h : t.h % 12 == 0 ? 12 : t.h % 12;
        int[] d = {h / 10, h % 10, t.m / 10, t.m % 10};
        float[] x = {33, 107, 203, 277};
        for (int i = 0; i < 4; i++) {
            p.c.save();
            p.c.translate(x[i], 13);
            Path q = tubeDigit(d[i]);
            int col = i < 2 ? t.a : t.b;
            float[] w = {19, 13, 8, 2.6f};
            int[] k = {Pen.alpha(col, .22f), Pen.alpha(col, .5f), col, Pen.mix(col, 0xFFFFFFFF, .85f)};
            for (int j = 0; j < 4; j++) {
                p.stroke(k[j], w[j]).setStrokeCap(Paint.Cap.ROUND);
                p.p.setStrokeJoin(Paint.Join.ROUND);
                p.c.drawPath(q, p.p);
            }
            p.c.restore();
        }
        p.dot(180, 44, 5, Pen.INK);
        p.dot(180, 82, 5, Pen.INK);
    }

    static void likha(Pen p) {
        Moment t = p.t;
        String s = t.text.trim().isEmpty() ? "Your words here" : t.text.trim();
        android.text.TextPaint tp = new android.text.TextPaint(p.fill(t.a));
        tp.setTypeface(Type.kalam);
        android.text.StaticLayout l = null;
        for (float z = 44; z >= 18; z -= 3) {
            tp.setTextSize(z);
            l = lay(s, tp);
            boolean broken = false; // a word split across lines means the size is still too big
            for (int i = 0; i < l.getLineCount() - 1; i++) { int e = l.getLineEnd(i); if (e > 0 && !Character.isWhitespace(s.charAt(e - 1))) broken = true; }
            if (l.getHeight() <= 116 && !broken) break;
        }
        p.c.save();
        p.c.translate(24, Math.max(0, (112 - l.getHeight()) / 2f));
        p.c.clipRect(0, 0, 312, 120);
        l.draw(p.c);
        p.c.restore();
        p.num(t.hh + ":" + t.mm, 180, 140, 34, 200, Type.light, Pen.INK, C);
    }

    @SuppressWarnings("deprecation")
    private static android.text.StaticLayout lay(String s, android.text.TextPaint tp) {
        return new android.text.StaticLayout(s, tp, 312, android.text.Layout.Alignment.ALIGN_CENTER, .95f, 0, false);
    }

    static void edgeBack(Pen p) {
        Moment t = p.t;
        float in = 9, r = 30;
        p.round(in, in, p.W - in, p.H - in, r, p.stroke(0x33FFFFFF, 3));
        Path q = new Path(), part = new Path();
        q.addRoundRect(new android.graphics.RectF(in, in, p.W - in, p.H - in), r, r, Path.Direction.CW);
        android.graphics.PathMeasure pm = new android.graphics.PathMeasure(q, true);
        pm.getSegment(0, pm.getLength() * Math.max(.02f, t.batt / 100f), part, true);
        p.stroke(t.a, 5).setStrokeCap(Paint.Cap.ROUND);
        p.p.setShader(p.grad(0, 0, p.W, p.H, t.a, t.b));
        p.c.drawPath(part, p.p);
    }

    static void edge(Pen p) {
        Moment t = p.t;
        p.num(t.hh + ":" + t.mm, 180, 0, 72, 280, Type.wide, Pen.INK, C);
        p.text(t.d(t.batt + "%") + (t.charging ? " and charging" : " battery"), 180, 112, 18, Type.medium, t.a, C);
    }

    static void photoBack(Pen p) {
        if (p.photo == null) return;
        p.fill(0x99FFFFFF);
        FaceView.cover(p.c, p.photo, p.W, p.H, p.p);
        p.fill(0).setShader(null);
        p.c.drawRect(0, 0, p.W, p.H, p.fill(0x40000000));
    }

    static void photo(Pen p) {
        Moment t = p.t;
        p.num(t.hh + ":" + t.mm, 180, 0, p.photo == null ? 60 : 82, 310, Type.bold, 0xFFFFFFFF, C);
        if (p.photo == null) p.text("Pick a photo in Style", 180, 94, 16, Type.medium, t.a, C);
    }
}
