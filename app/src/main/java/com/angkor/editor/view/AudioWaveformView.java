package com.angkor.editor.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class AudioWaveformView extends View {

    private final float[] levels = new float[36];
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private boolean recordingActive = false;

    public AudioWaveformView(Context context) {
        super(context);
        init();
    }

    public AudioWaveformView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AudioWaveformView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        for (int i = 0; i < levels.length; i++) {
            levels[i] = 0.15f + (float) Math.abs(Math.sin(i * 0.45)) * 0.25f;
        }
    }

    public void setRecordingActive(boolean active) {
        this.recordingActive = active;
        invalidate();
    }

    public void pushAmplitude(float normalized) {
        float clamped = Math.max(0.12f, Math.min(1.0f, normalized));
        for (int i = 0; i < levels.length - 1; i++) {
            levels[i] = levels[i + 1];
        }
        levels[levels.length - 1] = clamped;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            barPaint.setShader(new LinearGradient(
                    0f, 0f, w, 0f,
                    new int[]{0xFFFF304F, 0xFF8E3BFF, 0xFF287BFF},
                    null,
                    Shader.TileMode.CLAMP
            ));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        float count = levels.length;
        float step = (float) w / count;
        float barW = step * 0.55f;
        float midY = h / 2f;

        for (int i = 0; i < levels.length; i++) {
            float amp = levels[i];
            if (!recordingActive) {
                amp *= 0.7f;
            }
            float halfH = Math.max(6f, (h * 0.42f) * amp);
            float left = i * step + (step - barW) / 2f;
            barRect.set(left, midY - halfH, left + barW, midY + halfH);
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
        }
    }
}
