package com.hams.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** فقاعة مائية تُرسم بالكود: كرة داكنة خضراء بحافة لامعة وبقعة ضوء. */
public class BubbleView extends View {
    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    public BubbleView(Context c) {
        super(c);
        rim.setStyle(Paint.Style.STROKE);
        rim.setColor(0xAA9FF5E0);
        glint.setStyle(Paint.Style.FILL);
        glint.setColor(0xCCFFFFFF);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f - 3f;
        float cx = w / 2f, cy = h / 2f;
        body.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.35f, r * 1.4f,
                new int[]{0xFF2A8F7C, 0xFF0F4A47, 0xFF061F26},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, body);
        rim.setStrokeWidth(Math.max(2f, r * 0.06f));
        canvas.drawCircle(cx, cy, r, rim);
        oval.set(cx - r * 0.55f, cy - r * 0.72f, cx - r * 0.05f, cy - r * 0.38f);
        canvas.save();
        canvas.rotate(-25f, oval.centerX(), oval.centerY());
        canvas.drawOval(oval, glint);
        canvas.restore();
    }
}
