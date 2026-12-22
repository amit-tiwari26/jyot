package app.jyot.aod;

import android.content.Context;
import android.graphics.Typeface;

/** Bundled fonts, so every phone looks the same whatever its maker ships. */
final class Type {
    static Typeface thin, light, medium, bold, wide, tower, rozha, kalam, chakra;

    static void init(Context c) {
        thin = f(c, "thin"); light = f(c, "light"); medium = f(c, "medium"); bold = f(c, "bold");
        wide = f(c, "wide"); tower = f(c, "tower"); rozha = f(c, "rozha"); kalam = f(c, "kalam"); chakra = f(c, "chakra");
    }

    private static Typeface f(Context c, String n) {
        try { return Typeface.createFromAsset(c.getAssets(), "fonts/" + n + ".ttf"); }
        catch (RuntimeException e) { return Typeface.DEFAULT; }
    }
}
