package app.jyot.aod;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import java.io.IOException;
import java.io.InputStream;

final class Pics {
    /** Opens a picked photo the right way up, no longer than max on its long side. Null if it cannot be read. */
    static Bitmap open(Context c, Uri u, int max) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream s = c.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(s, null, o); }
            if (o.outWidth <= 0) return null;
            int big = Math.max(o.outWidth, o.outHeight);
            o.inSampleSize = 1;
            while (big / (o.inSampleSize * 2) >= max) o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            Bitmap b;
            try (InputStream s = c.getContentResolver().openInputStream(u)) { b = BitmapFactory.decodeStream(s, null, o); }
            if (b == null) return null;
            int deg = 0;
            if (Build.VERSION.SDK_INT >= 24) try (InputStream s = c.getContentResolver().openInputStream(u)) {
                int t = new android.media.ExifInterface(s).getAttributeInt("Orientation", 1);
                deg = t == 6 ? 90 : t == 3 ? 180 : t == 8 ? 270 : 0;
            } catch (IOException ignored) { }
            float k = Math.min(1, max / (float) Math.max(b.getWidth(), b.getHeight()));
            Matrix m = new Matrix();
            m.postScale(k, k);
            m.postRotate(deg);
            b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            return b.getConfig() == Bitmap.Config.ARGB_8888 ? b : b.copy(Bitmap.Config.ARGB_8888, false);
        } catch (IOException | RuntimeException | OutOfMemoryError e) { return null; }
    }

    static int max(Context c) { return Math.min(1600, Math.max(c.getResources().getDisplayMetrics().heightPixels, 1280)); }
}
