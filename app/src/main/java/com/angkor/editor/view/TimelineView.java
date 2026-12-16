package com.angkor.editor.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.model.VideoClipItem;

public class TimelineView extends View {

    public interface OnTimelineInteractionListener {
        void onPlayheadScrubbed(long positionMs);
        void onClipSelected(int clipIndex);
    }

    private EditorProject project = new EditorProject();
    private long playheadMs = 0L;
    private int selectedClipIndex = 0;
    private OnTimelineInteractionListener listener;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipSelectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imageTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint audioTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tempRect = new RectF();

    public TimelineView(Context context) {
        super(context);
        init();
    }

    public TimelineView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TimelineView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        bgPaint.setColor(0xFF10131B);
        clipPaint.setColor(0xFF1E3A6E);
        clipSelectedPaint.setColor(0xFF287BFF);
        textTrackPaint.setColor(0xCCFF304F);
        imageTrackPaint.setColor(0xCC10B981);
        audioTrackPaint.setColor(0xAA7C3AED);
        labelPaint.setColor(Color.WHITE);
        labelPaint.setTextSize(26f);
        headPaint.setColor(0xFFFF304F);
        headPaint.setStrokeWidth(5f);
    }

    public void setProject(EditorProject project, int selectedClipIndex, long playheadMs) {
        this.project = project != null ? project : new EditorProject();
        this.selectedClipIndex = selectedClipIndex;
        this.playheadMs = playheadMs;
        invalidate();
    }

    public void setPlayheadMs(long playheadMs) {
        this.playheadMs = playheadMs;
        invalidate();
    }

    public void setListener(OnTimelineInteractionListener listener) {
        this.listener = listener;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        tempRect.set(0f, 0f, w, h);
        canvas.drawRoundRect(tempRect, 20f, 20f, bgPaint);

        long totalMs = Math.max(1000L, project.getTotalDurationMs());
        float pad = 16f;
        float usableW = Math.max(1f, w - pad * 2f);

        // Track 1: Video Clips
        float clipTop = 18f;
        float clipBottom = clipTop + 56f;
        long cursorMs = 0L;
        for (int i = 0; i < project.clips.size(); i++) {
            VideoClipItem c = project.clips.get(i);
            long dur = c.getEffectiveDurationMs();
            float left = pad + (cursorMs / (float) totalMs) * usableW;
            float right = pad + ((cursorMs + dur) / (float) totalMs) * usableW;
            tempRect.set(left + 2f, clipTop, Math.max(left + 12f, right - 2f), clipBottom);
            canvas.drawRoundRect(tempRect, 12f, 12f, i == selectedClipIndex ? clipSelectedPaint : clipPaint);
            canvas.drawText(c.displayName, left + 10f, clipTop + 36f, labelPaint);
            cursorMs += dur;
        }

        // Track 2: Text Layers
        float textTop = clipBottom + 12f;
        float textBottom = textTop + 34f;
        for (int i = 0; i < project.textLayers.size(); i++) {
            TextLayerItem t = project.textLayers.get(i);
            float left = pad + (Math.min(t.startMs, totalMs) / (float) totalMs) * usableW;
            float right = pad + (Math.min(t.endMs, totalMs) / (float) totalMs) * usableW;
            tempRect.set(left, textTop, Math.max(left + 28f, right), textBottom);
            canvas.drawRoundRect(tempRect, 8f, 8f, textTrackPaint);
        }

        // Track 3: Image & Sticker Layers
        float imgTop = textBottom + 10f;
        float imgBottom = imgTop + 34f;
        for (int i = 0; i < project.imageLayers.size(); i++) {
            ImageLayerItem m = project.imageLayers.get(i);
            float left = pad + (Math.min(m.startMs, totalMs) / (float) totalMs) * usableW;
            float right = pad + (Math.min(m.endMs, totalMs) / (float) totalMs) * usableW;
            tempRect.set(left, imgTop, Math.max(left + 28f, right), imgBottom);
            canvas.drawRoundRect(tempRect, 8f, 8f, imageTrackPaint);
        }

        // Track 4: Audio
        if ((project.bgmUriString != null && !project.bgmUriString.isEmpty())
                || (project.voiceoverPath != null && !project.voiceoverPath.isEmpty())) {
            float audioTop = imgBottom + 10f;
            float audioBottom = audioTop + 26f;
            tempRect.set(pad, audioTop, w - pad, audioBottom);
            canvas.drawRoundRect(tempRect, 8f, 8f, audioTrackPaint);
        }

        // Neon Playhead
        float headX = pad + (Math.min(playheadMs, totalMs) / (float) totalMs) * usableW;
        headPaint.setShader(new LinearGradient(headX, 0f, headX, h, 0xFFFF304F, 0xFF287BFF, Shader.TileMode.CLAMP));
        canvas.drawLine(headX, 6f, headX, h - 6f, headPaint);
        canvas.drawCircle(headX, 12f, 9f, headPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
            float w = Math.max(1f, getWidth() - 32f);
            float frac = Math.max(0f, Math.min(1f, (event.getX() - 16f) / w));
            long totalMs = Math.max(1000L, project.getTotalDurationMs());
            long targetMs = (long) (frac * totalMs);
            playheadMs = targetMs;
            invalidate();

            if (listener != null) {
                listener.onPlayheadScrubbed(targetMs);
                if (event.getAction() == MotionEvent.ACTION_DOWN && event.getY() < 80f) {
                    long cursor = 0L;
                    for (int i = 0; i < project.clips.size(); i++) {
                        long dur = project.clips.get(i).getEffectiveDurationMs();
                        if (targetMs >= cursor && targetMs <= cursor + dur) {
                            listener.onClipSelected(i);
                            break;
                        }
                        cursor += dur;
                    }
                }
            }
            return true;
        }
        return super.onTouchEvent(event);
    }
}
