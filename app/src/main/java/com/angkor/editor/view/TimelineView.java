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
        void onClipTrimAdjusted(int clipIndex, long trimStartMs, long trimEndMs);
    }

    private EditorProject project = new EditorProject();
    private long playheadMs = 0L;
    private int selectedClipIndex = 0;
    private OnTimelineInteractionListener listener;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stripTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imageTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint audioTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tempRect = new RectF();

    private float selectedLeftX = -1f;
    private float selectedRightX = -1f;
    private int dragMode = 0; // 0 = scrub, 1 = left trim handle, 2 = right trim handle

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
        clipPaint.setColor(0xFF1B2436);
        stripTickPaint.setColor(0x28FFFFFF);
        clipBorderPaint.setStyle(Paint.Style.STROKE);
        clipBorderPaint.setStrokeWidth(4f);
        clipBorderPaint.setColor(0xFF287BFF);
        handlePaint.setColor(0xFFFFFFFF);
        textTrackPaint.setColor(0xCCFF304F);
        imageTrackPaint.setColor(0xCC10B981);
        audioTrackPaint.setColor(0xCC7C3AED);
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
        canvas.drawRoundRect(tempRect, 22f, 22f, bgPaint);

        long totalMs = Math.max(1000L, project.getTotalDurationMs());
        float pad = 20f;
        float usableW = Math.max(1f, w - pad * 2f);

        // Video thumbnail filmstrip track
        float clipTop = 18f;
        float clipBottom = clipTop + 68f;
        selectedLeftX = -1f;
        selectedRightX = -1f;
        long cursorMs = 0L;

        if (project.clips.isEmpty()) {
            tempRect.set(pad, clipTop, w - pad, clipBottom);
            canvas.drawRoundRect(tempRect, 14f, 14f, clipPaint);
            canvas.drawText("+ Video", pad + 18f, clipTop + 42f, labelPaint);
        } else {
            for (int i = 0; i < project.clips.size(); i++) {
                VideoClipItem c = project.clips.get(i);
                long dur = c.getEffectiveDurationMs();
                float left = pad + (cursorMs / (float) totalMs) * usableW + 2f;
                float right = Math.max(left + 32f, pad + ((cursorMs + dur) / (float) totalMs) * usableW - 2f);
                tempRect.set(left, clipTop, right, clipBottom);
                canvas.drawRoundRect(tempRect, 14f, 14f, clipPaint);

                // Filmstrip thumbnail dividers
                float segW = 36f;
                for (float tx = left + segW; tx < right - 12f; tx += segW) {
                    canvas.drawLine(tx, clipTop + 8f, tx, clipBottom - 8f, stripTickPaint);
                }

                canvas.drawText(c.displayName, left + 16f, clipTop + 42f, labelPaint);

                if (i == selectedClipIndex) {
                    selectedLeftX = left;
                    selectedRightX = right;
                    canvas.drawRoundRect(tempRect, 14f, 14f, clipBorderPaint);
                    // Left & Right Trim Handles
                    tempRect.set(left - 6f, clipTop + 4f, left + 8f, clipBottom - 4f);
                    canvas.drawRoundRect(tempRect, 6f, 6f, handlePaint);
                    tempRect.set(right - 8f, clipTop + 4f, right + 6f, clipBottom - 4f);
                    canvas.drawRoundRect(tempRect, 6f, 6f, handlePaint);
                }
                cursorMs += dur;
            }
        }

        // Secondary track bars (Text, Image/Stickers, Audio)
        float textTop = clipBottom + 10f;
        float textBottom = textTop + 20f;
        for (int i = 0; i < project.textLayers.size(); i++) {
            TextLayerItem t = project.textLayers.get(i);
            float left = pad + (Math.min(t.startMs, totalMs) / (float) totalMs) * usableW;
            float right = pad + (Math.min(t.endMs, totalMs) / (float) totalMs) * usableW;
            tempRect.set(left, textTop, Math.max(left + 28f, right), textBottom);
            canvas.drawRoundRect(tempRect, 6f, 6f, textTrackPaint);
        }

        float imgTop = textBottom + 6f;
        float imgBottom = imgTop + 20f;
        for (int i = 0; i < project.imageLayers.size(); i++) {
            ImageLayerItem m = project.imageLayers.get(i);
            float left = pad + (Math.min(m.startMs, totalMs) / (float) totalMs) * usableW;
            float right = pad + (Math.min(m.endMs, totalMs) / (float) totalMs) * usableW;
            tempRect.set(left, imgTop, Math.max(left + 28f, right), imgBottom);
            canvas.drawRoundRect(tempRect, 6f, 6f, imageTrackPaint);
        }

        if ((project.bgmUriString != null && !project.bgmUriString.isEmpty())
                || (project.voiceoverPath != null && !project.voiceoverPath.isEmpty())) {
            float audioTop = imgBottom + 6f;
            float audioBottom = audioTop + 18f;
            tempRect.set(pad, audioTop, w - pad, audioBottom);
            canvas.drawRoundRect(tempRect, 6f, 6f, audioTrackPaint);
        }

        // Playhead
        float headX = pad + (Math.min(playheadMs, totalMs) / (float) totalMs) * usableW;
        headPaint.setShader(new LinearGradient(headX, 0f, headX, h, 0xFFFF304F, 0xFF287BFF, Shader.TileMode.CLAMP));
        canvas.drawLine(headX, 6f, headX, h - 6f, headPaint);
        canvas.drawCircle(headX, 12f, 9f, headPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        float x = event.getX();
        float y = event.getY();
        float pad = 20f;
        float usableW = Math.max(1f, getWidth() - pad * 2f);
        long totalMs = Math.max(1000L, project.getTotalDurationMs());

        if (action == MotionEvent.ACTION_DOWN) {
            dragMode = 0;
            if (selectedLeftX >= 0f && y < 100f) {
                if (Math.abs(x - selectedLeftX) < 34f) {
                    dragMode = 1;
                    return true;
                } else if (Math.abs(x - selectedRightX) < 34f) {
                    dragMode = 2;
                    return true;
                }
            }
            handleScrubAndSelect(x, y, pad, usableW, totalMs, true);
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (dragMode != 0 && selectedClipIndex >= 0 && selectedClipIndex < project.clips.size()) {
                VideoClipItem clip = project.clips.get(selectedClipIndex);
                float frac = Math.max(0f, Math.min(1f, (x - pad) / usableW));
                long newVal = (long) (frac * clip.durationMs);
                if (dragMode == 1) {
                    clip.trimStartMs = Math.max(0L, Math.min(clip.trimEndMs - 500L, newVal));
                } else {
                    clip.trimEndMs = Math.max(clip.trimStartMs + 500L, Math.min(clip.durationMs, newVal));
                }
                invalidate();
                if (listener != null) {
                    listener.onClipTrimAdjusted(selectedClipIndex, clip.trimStartMs, clip.trimEndMs);
                }
            } else {
                handleScrubAndSelect(x, y, pad, usableW, totalMs, false);
            }
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            dragMode = 0;
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void handleScrubAndSelect(float x, float y, float pad, float usableW, long totalMs, boolean selectClip) {
        float frac = Math.max(0f, Math.min(1f, (x - pad) / usableW));
        long targetMs = (long) (frac * totalMs);
        playheadMs = targetMs;
        invalidate();

        if (listener != null) {
            listener.onPlayheadScrubbed(targetMs);
            if (selectClip && y < 95f) {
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
    }
}
