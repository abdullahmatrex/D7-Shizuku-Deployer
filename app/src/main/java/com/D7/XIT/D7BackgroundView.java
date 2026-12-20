package com.D7.XIT;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

public class D7BackgroundView extends View {
    private Paint gridPaint, strokePaint, shinePaint, textPaint;
    private Path d7Path;
    private long lastShine = 0;
    private float shineX = -300;

    public D7BackgroundView(Context c) { super(c); init(); }
    public D7BackgroundView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        gridPaint = new Paint();
        gridPaint.setColor(Color.parseColor("#55FFFFFF"));
        gridPaint.setStrokeWidth(1.2f);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setAntiAlias(true);

        strokePaint = new Paint();
        strokePaint.setColor(Color.parseColor("#CCFFFFFF"));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2.5f);
        strokePaint.setAntiAlias(true);

        shinePaint = new Paint();
        shinePaint.setAntiAlias(true);

        textPaint = new Paint();
        textPaint.setAntiAlias(true);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setStyle(Paint.Style.FILL);

        d7Path = new Path();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        canvas.drawColor(Color.BLACK);

        float textSize = Math.min(w, h) * 0.5f;
        textPaint.setTextSize(textSize);
        d7Path.reset();
        float cx = w / 2f;
        float cy = h / 2f + textSize * 0.35f;
        textPaint.getTextPath("D7", 0, 2, cx, cy, d7Path);

        canvas.save();
        canvas.clipPath(d7Path);

        int step = (int)(textSize / 6);
        if (step < 25) step = 25;
        for (int x = 0; x < w; x += step) canvas.drawLine(x, 0, x, h, gridPaint);
        for (int y = 0; y < h; y += step) canvas.drawLine(0, y, w, y, gridPaint);

        long now = System.currentTimeMillis();
        if (now - lastShine > 7000) { lastShine = now; shineX = -400; }
        if (lastShine > 0) {
            shineX = (now - lastShine) / 3.5f;
            if (shineX > w + 400) shineX = -400;
            shinePaint.setShader(new LinearGradient(
                shineX, 0, shineX + 260, h,
                new int[]{0x00000000, 0xCCFFFFFF, 0x00000000},
                null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, shinePaint);
        }
        canvas.restore();

        canvas.drawPath(d7Path, strokePaint);
        invalidate();
    }
}
