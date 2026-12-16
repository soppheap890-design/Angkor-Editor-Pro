package com.angkor.editor.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import com.angkor.editor.util.VideoUtils;

public class IosSwitchView extends View {

    public interface OnCheckedChangeListener {
        void onCheckedChanged(IosSwitchView view, boolean isChecked);
    }

    private boolean checked = false;
    private float thumbProgress = 0f;
    private int activeColor = 0xFF287BFF;
    private final int inactiveColor = 0x33FFFFFF;
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private OnCheckedChangeListener listener;
    private ValueAnimator animator;

    public IosSwitchView(Context context) {
        super(context);
        init();
    }

    public IosSwitchView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public IosSwitchView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setClickable(true);
        setFocusable(true);
        thumbPaint.setColor(Color.WHITE);
        shadowPaint.setColor(0x44000000);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2f);
        strokePaint.setColor(0x33FFFFFF);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(getContext());
                setChecked(!checked, true);
                if (listener != null) {
                    listener.onCheckedChanged(IosSwitchView.this, checked);
                }
            }
        });
    }

    public void setActiveColor(int color) {
        this.activeColor = color;
        invalidate();
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        this.listener = listener;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean isChecked) {
        setChecked(isChecked, false);
    }

    public void setChecked(boolean isChecked, boolean animate) {
        this.checked = isChecked;
        float target = isChecked ? 1f : 0f;
        if (animator != null) {
            animator.cancel();
        }
        if (!animate) {
            thumbProgress = target;
            invalidate();
            return;
        }
        animator = ValueAnimator.ofFloat(thumbProgress, target);
        animator.setDuration(240L);
        animator.setInterpolator(new OvershootInterpolator(1.1f));
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                thumbProgress = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float density = getResources().getDisplayMetrics().density;
        int desiredW = (int) (54 * density);
        int desiredH = (int) (48 * density);
        setMeasuredDimension(resolveSize(desiredW, widthMeasureSpec), resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float trackW = 50f * density;
        float trackH = 30f * density;
        float left = (getWidth() - trackW) / 2f;
        float top = (getHeight() - trackH) / 2f;
        trackRect.set(left, top, left + trackW, top + trackH);

        float clamped = Math.max(0f, Math.min(1f, thumbProgress));
        trackPaint.setColor(blendColor(inactiveColor, activeColor, clamped));
        float radius = trackH / 2f;
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint);
        canvas.drawRoundRect(trackRect, radius, radius, strokePaint);

        float padding = 3f * density;
        float thumbRadius = (trackH - padding * 2f) / 2f;
        float startX = left + padding + thumbRadius;
        float endX = left + trackW - padding - thumbRadius;
        float cx = startX + (endX - startX) * clamped;
        float cy = top + trackH / 2f;

        canvas.drawCircle(cx, cy + 1.5f * density, thumbRadius, shadowPaint);
        canvas.drawCircle(cx, cy, thumbRadius, thumbPaint);
    }

    private int blendColor(int from, int to, float ratio) {
        int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * ratio);
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * ratio);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * ratio);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * ratio);
        return Color.argb(a, r, g, b);
    }
}
