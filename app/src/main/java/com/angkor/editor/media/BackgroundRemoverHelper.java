package com.angkor.editor.media;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;

public class BackgroundRemoverHelper {

    public static Bitmap removeBackgroundChromaOrSubject(Bitmap source, boolean greenScreenMode, int replacementColor, boolean useTransparent) {
        int w = source.getWidth();
        int h = source.getHeight();
        Bitmap mutable = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] pixels = new int[w * h];
        source.getPixels(pixels, 0, w, 0, 0, w, h);

        // Estimate background border reference color for non-greenscreen subject separation
        int corner = pixels[0];
        int cr = Color.red(corner);
        int cg = Color.green(corner);
        int cb = Color.blue(corner);

        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            int r = Color.red(p);
            int g = Color.green(p);
            int b = Color.blue(p);
            boolean isBg;
            if (greenScreenMode) {
                isBg = (g > 90) && (g > r + 28) && (g > b + 28);
            } else {
                int dist = Math.abs(r - cr) + Math.abs(g - cg) + Math.abs(b - cb);
                int x = i % w;
                int y = i / w;
                boolean nearEdge = (x < w * 0.14f || x > w * 0.86f || y < h * 0.12f || y > h * 0.88f);
                isBg = dist < (nearEdge ? 95 : 58);
            }
            if (isBg) {
                pixels[i] = useTransparent ? Color.TRANSPARENT : replacementColor;
            }
        }
        mutable.setPixels(pixels, 0, w, 0, 0, w, h);
        return mutable;
    }

    public static Bitmap blurBackgroundComposite(Bitmap source, boolean greenScreenMode) {
        int w = source.getWidth();
        int h = source.getHeight();
        int dw = Math.max(8, w / 12);
        int dh = Math.max(8, h / 12);
        Bitmap small = Bitmap.createScaledBitmap(source, dw, dh, true);
        Bitmap blurredBg = Bitmap.createScaledBitmap(small, w, h, true);
        Bitmap fg = removeBackgroundChromaOrSubject(source, greenScreenMode, Color.TRANSPARENT, true);

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.drawBitmap(blurredBg, 0f, 0f, null);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_OVER));
        canvas.drawBitmap(fg, 0f, 0f, paint);
        return out;
    }
}
