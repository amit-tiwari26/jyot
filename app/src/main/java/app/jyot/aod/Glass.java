package app.jyot.aod;

import android.annotation.TargetApi;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;

/** Paints one pane of liquid glass. Android 13+ bends light with a shader; older phones use a layered lens. */
final class Glass {
    /** Light bends hardest where the edge of the pane curves away, with a little colour fringing. */
    private static final String LENS =
            "uniform shader bg; uniform float2 size; uniform float2 org; uniform float k; uniform float rad; uniform float band;"
          + "uniform float bend; uniform float4 tint; uniform float glow;"
          + "float sd(float2 p){ float2 q=abs(p-size*.5)-(size*.5-rad); return length(max(q,0.))+min(max(q.x,q.y),0.)-rad; }"
          + "half4 main(float2 p){"
          + " float d=sd(p); float cover=clamp(.5-d,0.,1.); if(cover<=0.) return half4(0.);"
          + " float2 g=float2(sd(p+float2(1.,0.))-sd(p-float2(1.,0.)), sd(p+float2(0.,1.))-sd(p-float2(0.,1.)));"
          + " float2 n=g/max(length(g),.001);"
          + " float t=clamp(1.+d/band,0.,1.); float w=t*t*t;"
          + " float2 o=-n*w*bend;"
          + " float3 c=float3(bg.eval((p+o*1.12+org)*k).r, bg.eval((p+o+org)*k).g, bg.eval((p+o*.88+org)*k).b);"
          + " c=mix(c,tint.rgb,tint.a);"
          + " float l=dot(n,normalize(float2(-.55,-.83)));"
          + " float rim=smoothstep(-2.6,-.4,d);"
          + " c+=glow*(rim*(.10+.62*pow(max(l,0.),2.)+.34*pow(max(-l,0.),3.)) + w*.10*max(l,0.) + .05*(1.-p.y/size.y));"
          + " return half4(half3(clamp(c,0.,1.)),1.)*half(cover); }";

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF(), q = new RectF();
    private final int[] loc = new int[2];
    private final Matrix m = new Matrix();
    private Object lens;
    private Shader rim, sheen;
    private float rw, rh;
    private Skin rs;

    static float dp(View v, float d) { return d * v.getResources().getDisplayMetrics().density; }

    /** tint 0..1 is how milky the pane is. */
    void draw(Canvas c, View v, Backdrop b, float l, float t, float rr, float bt, float rad, float tint) {
        if (b == null || b.now == null) return;
        v.getLocationInWindow(loc);
        float w = rr - l, h = bt - t, ox = loc[0] + l, oy = loc[1] + t;
        rad = Math.min(rad, Math.min(w, h) / 2);
        r.set(l, t, rr, bt);
        if (Build.VERSION.SDK_INT >= 33 && Skin.tier == 2 && c.isHardwareAccelerated()) { shader(c, v, b, w, h, ox, oy, rad, tint); return; }

        BitmapShader s = b.shader;
        float z = 1 / b.k;
        m.setScale(z, z); m.postTranslate(l - ox, t - oy);
        s.setLocalMatrix(m);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); p.setShader(s);
        c.drawRoundRect(r, rad, rad, p);
        // The lens: rings near the edge show the scene shrunk towards the centre, stronger further out.
        float band = Math.min(dp(v, 13), Math.min(w, h) * .3f);
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 3; i++) {
            float in = band * (2 - i) / 3 + band / 6, zz = z * (1.18f + i * .2f);
            BitmapShader x = new BitmapShader(b.now, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR);
            Matrix mm = new Matrix();
            mm.setScale(zz, zz);
            mm.postTranslate(l + w / 2 - (ox + w / 2) * b.k * zz, t + h / 2 - (oy + h / 2) * b.k * zz);
            x.setLocalMatrix(mm);
            p.setShader(x);
            p.setStrokeWidth(band / 3 + 1);
            q.set(l + in, t + in, rr - in, bt - in);
            c.drawRoundRect(q, Math.max(1, rad - in), Math.max(1, rad - in), p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        boolean lt = Skin.s.light;
        p.setColor(Pen.alpha(0xFFFFFFFF, lt ? .22f + tint : tint));
        c.drawRoundRect(r, rad, rad, p);
        if (rim == null || rw != w || rh != h || rs != Skin.s) {
            rw = w; rh = h; rs = Skin.s;
            sheen = new LinearGradient(0, 0, 0, h, new int[]{0x24FFFFFF, 0x05FFFFFF, 0x00FFFFFF}, new float[]{0, .4f, 1}, Shader.TileMode.CLAMP);
            rim = new LinearGradient(0, 0, w * .7f, h, new int[]{lt ? 0xF2FFFFFF : 0xB3FFFFFF, 0x1FFFFFFF, lt ? 0xB3FFFFFF : 0x66FFFFFF}, new float[]{0, .5f, 1}, Shader.TileMode.CLAMP);
        }
        c.save();
        c.translate(l, t);
        p.setColor(0xFFFFFFFF);
        p.setShader(sheen);
        r.set(0, 0, w, h);
        c.drawRoundRect(r, rad, rad, p);
        float e = Math.max(1, dp(v, 1.1f));
        p.setShader(rim); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(e);
        r.inset(e / 2, e / 2);
        c.drawRoundRect(r, rad - e / 2, rad - e / 2, p);
        c.restore();
        p.setShader(null); p.setStyle(Paint.Style.FILL);
    }

    @TargetApi(33)
    private void uniforms(RuntimeShader s, View v, float w, float h, float ox, float oy, float k, float rad, float tint) {
        s.setFloatUniform("size", w, h);
        s.setFloatUniform("org", ox, oy);
        s.setFloatUniform("k", k);
        s.setFloatUniform("rad", rad);
        s.setFloatUniform("band", Math.min(dp(v, 24), Math.min(w, h) * .48f));
        s.setFloatUniform("bend", Math.min(dp(v, 70), Math.min(w, h) * .9f));
        s.setFloatUniform("tint", 1, 1, 1, Skin.s.light ? .22f + tint : tint);
        s.setFloatUniform("glow", Skin.s.light ? .8f : .85f);
    }

    @TargetApi(33)
    private void shader(Canvas c, View v, Backdrop b, float w, float h, float ox, float oy, float rad, float tint) {
        RuntimeShader s = (RuntimeShader) lens;
        if (s == null) lens = s = new RuntimeShader(LENS);
        b.shader.setLocalMatrix(null);
        uniforms(s, v, w, h, ox, oy, b.k, rad, tint);
        s.setInputShader("bg", b.shader);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); p.setShader(s);
        c.save();
        c.translate(r.left, r.top);
        c.drawRect(-1, -1, w + 1, h + 1, p);
        c.restore();
        p.setShader(null);
    }

    /** The same lens as an effect over live content (used by the bar that floats above the pages). */
    @TargetApi(33)
    RenderEffect effect(View v, float w, float h, float pad, float rad, float tint) {
        RuntimeShader s = new RuntimeShader(LENS.replace("half4 main(float2 p){", "half4 main(float2 q0){ float2 p=q0-float2(" + pad + ");"));
        uniforms(s, v, w, h, pad, pad, 1, rad, tint);
        return RenderEffect.createRuntimeShaderEffect(s, "bg");
    }
}
