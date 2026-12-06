package com.dsh.ac4;

import android.content.Context;
import android.graphics.*;
import android.os.Environment;
import android.view.View;
import java.io.File;
import java.io.InputStream;

public class Bg extends View {
    private final Paint img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap bg;

    public Bg(Context c) {
        super(c);
        try {
            File f = new File(Environment.getExternalStorageDirectory(), "AC4Launcher/bg.jpg");
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2;
            if (f.isFile()) bg = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (bg == null) try (InputStream in = c.getAssets().open("bg.jpg")) {
                bg = BitmapFactory.decodeStream(in);
            }
        } catch (Throwable ignored) {}
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            try { setRenderEffect(RenderEffect.createBlurEffect(bg != null ? 40 : 90, 90, Shader.TileMode.CLAMP)); }
            catch (Throwable ignored) {}
        }
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        if (bg != null) {
            float s = Math.max((float) w / bg.getWidth(), (float) h / bg.getHeight());
            float dw = bg.getWidth() * s, dh = bg.getHeight() * s;
            cv.save(); cv.translate((w - dw) / 2, (h - dh) / 2);
            cv.drawBitmap(bg, null, new RectF(0, 0, dw, dh), img); cv.restore();
        } else {
            dim.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xFF0A0D16, 0xFF121A2B, 0xFF1A1430}, null, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, dim);
        }
        dim.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xD8070A12, 0xA80A0D18, 0xD0100A18}, null, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, dim); dim.setShader(null);
    }
}
