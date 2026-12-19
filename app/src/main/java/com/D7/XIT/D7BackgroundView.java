package com.D7.XIT;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class D7BackgroundView extends View {
    private Paint gridPaint, textPaint, shinePaint;
    private long lastShine = 0;
    private float shineX = 0;

    public D7BackgroundView(Context c) { super(c); init(); }
    public D7BackgroundView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        gridPaint = new Paint();
        gridPaint.setColor(Color.parseColor("#22FFFFFF"));
        gridPaint.setStrokeWidth(1f);

        textPaint = new Paint();
        textPaint.setColor(Color.parseColor("#11FFFFFF"));
        textPaint.setTextSize(90);
        textPaint.setAntiAlias(true);
        textPaint.setTextAlign(Paint.Align.CENTER);

        shinePaint = new Paint();
        shinePaint.setAntiAlias(true);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(Color.BLACK);
        int w = getWidth(), h = getHeight();
        int step = 90;

        for (int x = 0; x < w; x += step) {
            for (int y = 0; y < h; y += step) {
                canvas.drawLine(x, y, x + step, y, gridPaint);
                canvas.drawLine(x, y, x, y + step, gridPaint);
                canvas.drawText("D7", x + step / 2f, y + step / 2f + 6, textPaint);
            }
        }

        long now = System.currentTimeMillis();
        if (now - lastShine > 7000) { lastShine = now; shineX = 0; }
        if (lastShine > 0 && shineX < w + 400) {
            shineX = (now - lastShine) / 3.5f;
            shinePaint.setShader(new LinearGradient(
                shineX, 0, shineX + 180, h,
                new int[]{0x00000000, 0x55FFFFFF, 0x00000000},
                null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, shinePaint);
        }
        invalidate();
    }
}
