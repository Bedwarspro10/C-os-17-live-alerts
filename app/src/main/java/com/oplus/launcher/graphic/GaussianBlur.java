package com.oplus.launcher.graphic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;

/**
 * JNI bridge to the unmodified OEM libgaussgraphic.so, ported 1:1 from oplus-framework's
 * com.oplus.launcher.graphic.GaussianBlur. Package, class name and native method signatures must stay
 * exactly like this so System.loadLibrary("gaussgraphic") binds the library's JNI symbols.
 *
 * OEM defaults: scale 0.25f (scaleBitmap), radius 25 (DEFAULT_RADIUS = 0x19), brightness 0.8f.
 */
public class GaussianBlur {
    private static final float DEFAULT_BRIGHTNESS = 0.8f;
    private static final int DEFAULT_RADIUS = 25;
    public static final float MAX_BRIGHTNESS = 1.0f;
    public static final float MINIM_BRIGHTNESS = 0.0f;

    public static int sScreenWidth = -1;
    public static int sScreenHeight = -1;

    private static GaussianBlur sGaussianBlur = null;

    static {
        System.loadLibrary("gaussgraphic");
    }

    private GaussianBlur() {}

    public static GaussianBlur getInstance() {
        if (sGaussianBlur == null) {
            sGaussianBlur = new GaussianBlur();
        }
        return sGaussianBlur;
    }

    /** OEM: scaleBitmap(bm) = scaleBitmap(bm, 0.25f). */
    public static Bitmap scaleBitmap(Bitmap bm) {
        return scaleBitmap(bm, 0.25f);
    }

    /** OEM: crops to the last sScreenWidth columns (or the full width when narrower), then scales. */
    public static Bitmap scaleBitmap(Bitmap bm, float scale) {
        Bitmap bmp = null;
        if (bm != null) {
            Matrix matrix = new Matrix();
            matrix.postScale(scale, scale);
            int beginX = bm.getWidth() - sScreenWidth;
            int width = sScreenWidth;
            if (beginX < 0) {
                beginX = 0;
                width = bm.getWidth();
            }
            bmp = Bitmap.createBitmap(bm, beginX, 0, width, bm.getHeight(), matrix, true);
        }
        return bmp;
    }

    /** OEM: sScreenWidth = min(real w, real h), sScreenHeight = max(real w, real h). */
    public static void setScreenWidth(Context context) {
        if (sScreenWidth == -1 || sScreenHeight == -1) {
            WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            Display display = wm.getDefaultDisplay();
            DisplayMetrics metrics = new DisplayMetrics();
            display.getRealMetrics(metrics);
            int w = metrics.widthPixels;
            int h = metrics.heightPixels;
            sScreenWidth = w < h ? w : h;
            sScreenHeight = w < h ? h : w;
        }
    }

    // ---- native (libgaussgraphic.so) ----
    public native void blurBrightness_native(int[] inout, int width, int height, float brightness);
    public native void blurIterationAlpha_native(int[] inout, int width, int height, int radius, int a, int b, int c);
    public native void blurIteration_native(int[] inout, int width, int height, int radius, int a, int b, int c);

    /** OEM: two passes (pass 1 and pass 2), with the alpha-aware variant when the bitmap has alpha. */
    public void blurIteration_native(int[] inout, int width, int height, int radius, boolean hasAlpha) {
        if (hasAlpha) {
            blurIterationAlpha_native(inout, width, height, radius, 1, 0, 1);
            blurIterationAlpha_native(inout, width, height, radius, 1, 0, 2);
        } else {
            blurIteration_native(inout, width, height, radius, 1, 0, 1);
            blurIteration_native(inout, width, height, radius, 1, 0, 2);
        }
    }

    public Bitmap generateGaussianBitmap(Bitmap bmp, float brightness, boolean recycle) {
        return generateGaussianBitmap(bmp, DEFAULT_RADIUS, brightness, recycle);
    }

    public Bitmap generateGaussianBitmap(Bitmap bmp, boolean recycle) {
        return generateGaussianBitmap(bmp, DEFAULT_RADIUS, DEFAULT_BRIGHTNESS, recycle);
    }

    public Bitmap generateGaussianBitmap(Bitmap bmp, int radius, float brightness, boolean recycle) {
        return generateGaussianBitmap(bmp, radius, brightness, false, recycle);
    }

    /**
     * OEM: pull ARGB pixels, run the 2-pass native blur, apply native brightness when 0 < brightness < 1,
     * write the pixels back into a fresh ARGB_8888 bitmap. Returns null for a null/recycled input.
     */
    public Bitmap generateGaussianBitmap(Bitmap bmp, int radius, float brightness, boolean hasAlpha, boolean recycle) {
        if (bmp == null || bmp.isRecycled()) {
            return null;
        }
        boolean alpha = bmp.hasAlpha() ? hasAlpha : false;
        int width = bmp.getWidth();
        int height = bmp.getHeight();
        int[] pixels = new int[width * height];
        Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Bitmap src = bmp;
        if (src.getConfig() == Bitmap.Config.HARDWARE) {
            src = src.copy(Bitmap.Config.ARGB_8888, true);
        }
        src.getPixels(pixels, 0, width, 0, 0, width, height);
        blurIteration_native(pixels, width, height, radius, alpha);
        if (brightness > 0.0f && brightness < 1.0f) {
            blurBrightness_native(pixels, height, width, brightness);
        }
        out.setPixels(pixels, 0, width, 0, 0, width, height);
        if (recycle) {
            src.recycle();
        }
        return out;
    }
}
