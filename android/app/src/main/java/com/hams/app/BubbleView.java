package com.hams.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/** فقاعة مائية تُرسم بالكود + حلقة نبض + عدّاد الهمسات الجديدة. */
public class BubbleView extends View {
    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private int count = 0;
    private float wave = -1f;          // 0..1 أثناء النبض، -1 = لا نبض
    private ValueAnimator anim;

    public BubbleView(Context c) {
        super(c);
        rim.setStyle(Paint.Style.STROKE);
        rim.setColor(0xAA9FF5E0);
        glint.setStyle(Paint.Style.FILL);
        glint.setColor(0xCCFFFFFF);
        ring.setStyle(Paint.Style.STROKE);
        badge.setStyle(Paint.Style.FILL);
        badge.setColor(0xFFE53935);
        txt.setColor(0xFFFFFFFF);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void setCount(int n) { count = n; invalidate(); }

    /** نبضة: حلقة تتسع وتتلاشى ثلاث مرات. */
    public void pulse() {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(900);
        anim.setRepeatCount(2);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) { wave = (Float) a.getAnimatedValue(); invalidate(); }
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            public void onAnimationEnd(android.animation.Animator a) { wave = -1f; invalidate(); }
            public void onAnimationCancel(android.animation.Animator a) { wave = -1f; }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float full = Math.min(w, h) / 2f - 1f;
        float r = full * 0.80f;
        if (wave >= 0f) {
            ring.setColor(((int) (200 * (1f - wave)) << 24) | 0x9FF5E0);
            ring.setStrokeWidth(Math.max(2f, r * 0.08f));
            canvas.drawCircle(cx, cy, r + (full - r) * wave, ring);
        }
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
        if (count > 0) {
            float br = r * 0.42f, bx = cx + r * 0.72f, by = cy - r * 0.72f;
            canvas.drawCircle(bx, by, br, badge);
            txt.setTextSize(br * 1.25f);
            canvas.drawText(count > 9 ? "9+" : String.valueOf(count), bx, by + br * 0.45f, txt);
        }
    }
}
