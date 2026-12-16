package com.angkor.editor.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.TextOverlayItem;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;

public class TextTimelineView extends View {

    public interface OnTextTimelineListener {
        void onPlayheadScrubbed(long timeMs);
        void onTextLayerSelected(TextOverlayItem item);
        void onTextLayerTimingChanged(TextOverlayItem item);
    }

    private static final int MODE_NONE = 0;
    private static final int MODE_SCRUB = 1;
    private static final int MODE_MOVE_LAYER = 2;
    private static final int MODE_RESIZE_START = 3;
    private static final int MODE_RESIZE_END = 4;

    private EditorProject project;
    private String selectedId;
    private long currentTimeMs = 0L;
    private OnTextTimelineListener listener;

    private final Paint rulerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rulerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rowBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barSelectedFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barAnimZonePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playheadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playheadGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tempRect = new RectF();

    private int dragMode = MODE_NONE;
    private TextOverlayItem dragTarget;
    private float dragStartX;
    private long origStartMs;
    private long origEndMs;

    public TextTimelineView(Context context) {
        super(context);
        init();
    }

    public TextTimelineView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TextTimelineView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float d = getResources().getDisplayMetrics().density;
        rulerPaint.setColor(0x33FFFFFF);
        rulerPaint.setStrokeWidth(1.2f * d);

        rulerTextPaint.setColor(0x99FFFFFF);
        rulerTextPaint.setTextSize(10f * d);

        rowBgPaint.setColor(0x14FFFFFF);
        barFillPaint.setColor(0x881A233A);
        barSelectedFillPaint.setColor(0xAA287BFF);

        barStrokePaint.setStyle(Paint.Style.STROKE);
        barStrokePaint.setStrokeWidth(1.6f * d);
        barStrokePaint.setColor(0xFFFF304F);

        barAnimZonePaint.setColor(0x44FF304F);
        handlePaint.setColor(0xFFFFFFFF);

        labelPaint.setColor(Color.WHITE);
        labelPaint.setTextSize(11f * d);

        playheadGlowPaint.setColor(0x55FF304F);
        playheadGlowPaint.setStrokeWidth(6f * d);
        playheadPaint.setColor(0xFFFF304F);
        playheadPaint.setStrokeWidth(2f * d);
    }

    public void setProject(EditorProject project) {
        this.project = project;
        requestLayout();
        invalidate();
    }

    public void setSelectedTextId(String id) {
        this.selectedId = id;
        invalidate();
    }

    public void setCurrentTimeMs(long timeMs) {
        if (dragMode == MODE_NONE) {
            this.currentTimeMs = Math.max(0L, timeMs);
            invalidate();
        }
    }

    public void setOnTextTimelineListener(OnTextTimelineListener listener) {
        this.listener = listener;
    }

    private long getTotalTimelineMs() {
        long projDur = project != null ? project.getTotalDurationMs() : 0L;
        long maxOverlay = 0L;
        if (project != null) {
            for (int i = 0; i < project.textOverlays.size(); i++) {
                maxOverlay = Math.max(maxOverlay, project.textOverlays.get(i).endTimeMs);
            }
        }
        return Math.max(5000L, Math.max(projDur, maxOverlay));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float d = getResources().getDisplayMetrics().density;
        int count = (project != null && project.textOverlays != null) ? Math.max(1, project.textOverlays.size()) : 1;
        int desiredH = (int) ((28f + count * 40f + 12f) * d);
        int w = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(w, Math.max((int) (92 * d), desiredH));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float padH = 12f * d;
        float trackW = Math.max(1f, w - padH * 2f);
        long totalMs = getTotalTimelineMs();

        rulerTextPaint.setTypeface(TranslationManager.getUiTypeface(getContext()));
        labelPaint.setTypeface(TranslationManager.getUiTypeface(getContext()));

        // Ruler
        float rulerY = 20f * d;
        canvas.drawLine(padH, rulerY, w - padH, rulerY, rulerPaint);
        for (int i = 0; i <= 4; i++) {
            float r = i / 4f;
            float x = padH + trackW * r;
            canvas.drawLine(x, rulerY - 4f * d, x, rulerY, rulerPaint);
            String t = VideoUtils.formatDurationPrecise((long) (totalMs * r));
            float tw = rulerTextPaint.measureText(t);
            canvas.drawText(t, Math.max(padH, Math.min(w - padH - tw, x - tw / 2f)), 12f * d, rulerTextPaint);
        }

        if (project == null || project.textOverlays.isEmpty()) {
            tempRect.set(padH, 28f * d, w - padH, 66f * d);
            canvas.drawRoundRect(tempRect, 10f * d, 10f * d, rowBgPaint);
            String emptyTxt = TranslationManager.get(getContext(), "txt_timeline_empty");
            canvas.drawText(emptyTxt, padH + 12f * d, 51f * d, rulerTextPaint);
        } else {
            float rowH = 34f * d;
            float gap = 6f * d;
            for (int i = 0; i < project.textOverlays.size(); i++) {
                TextOverlayItem item = project.textOverlays.get(i);
                float top = 26f * d + i * (rowH + gap);
                float bottom = top + rowH;

                // Track lane background
                tempRect.set(padH, top, w - padH, bottom);
                canvas.drawRoundRect(tempRect, 8f * d, 8f * d, rowBgPaint);

                long start = Math.max(0L, item.startTimeMs);
                long end = Math.min(totalMs, Math.max(start + 300L, item.endTimeMs));
                float leftX = padH + (start / (float) totalMs) * trackW;
                float rightX = Math.max(leftX + 26f * d, padH + (end / (float) totalMs) * trackW);
                rightX = Math.min(w - padH, rightX);

                boolean isSel = item.id.equals(selectedId);
                tempRect.set(leftX, top + 1f * d, rightX, bottom - 1f * d);
                canvas.drawRoundRect(tempRect, 8f * d, 8f * d, isSel ? barSelectedFillPaint : barFillPaint);

                // Animation in/out zones
                float animSpanPx = Math.min(tempRect.width() * 0.35f,
                        ((item.animDurationMs / Math.max(0.25f, item.animSpeed)) / (float) totalMs) * trackW);
                if (!TextOverlayItem.ANIM_NONE.equals(item.entranceAnim) && animSpanPx > 3f * d) {
                    RectF inRect = new RectF(tempRect.left, tempRect.top, tempRect.left + animSpanPx, tempRect.bottom);
                    canvas.drawRoundRect(inRect, 6f * d, 6f * d, barAnimZonePaint);
                }
                if (!TextOverlayItem.ANIM_NONE.equals(item.exitAnim) && animSpanPx > 3f * d) {
                    RectF outRect = new RectF(tempRect.right - animSpanPx, tempRect.top, tempRect.right, tempRect.bottom);
                    canvas.drawRoundRect(outRect, 6f * d, 6f * d, barAnimZonePaint);
                }

                if (isSel) {
                    canvas.drawRoundRect(tempRect, 8f * d, 8f * d, barStrokePaint);
                    canvas.drawRoundRect(new RectF(tempRect.left + 2f * d, tempRect.top + 6f * d,
                            tempRect.left + 6f * d, tempRect.bottom - 6f * d), 2f * d, 2f * d, handlePaint);
                    canvas.drawRoundRect(new RectF(tempRect.right - 6f * d, tempRect.top + 6f * d,
                            tempRect.right - 2f * d, tempRect.bottom - 6f * d), 2f * d, 2f * d, handlePaint);
                }

                String timeInfo = VideoUtils.formatDurationPrecise(start) + "–" + VideoUtils.formatDurationPrecise(end);
                String label = (i + 1) + ". " + item.text + " (" + timeInfo + ")";
                float maxLblW = Math.max(10f, tempRect.width() - 18f * d);
                CharSequence ellipsized = TextUtils.ellipsize(label, labelPaint, maxLblW, TextUtils.TruncateAt.END);
                canvas.drawText(ellipsized.toString(), tempRect.left + 10f * d, bottom - 12f * d, labelPaint);
            }
        }

        // Playhead
        float prog = Math.max(0f, Math.min(1f, currentTimeMs / (float) totalMs));
        float headX = padH + trackW * prog;
        canvas.drawLine(headX, rulerY - 4f * d, headX, h - 2f * d, playheadGlowPaint);
        canvas.drawLine(headX, rulerY - 4f * d, headX, h - 2f * d, playheadPaint);
        canvas.drawCircle(headX, rulerY - 4f * d, 5f * d, playheadPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (project == null || getWidth() <= 0) return false;
        float d = getResources().getDisplayMetrics().density;
        float padH = 12f * d;
        float trackW = Math.max(1f, getWidth() - padH * 2f);
        long totalMs = getTotalTimelineMs();

        int action = event.getActionMasked();
        float x = event.getX();
        float y = event.getY();

        if (action == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            dragStartX = x;
            dragTarget = null;
            dragMode = MODE_NONE;

            if (y < 24f * d || project.textOverlays.isEmpty()) {
                dragMode = MODE_SCRUB;
                scrubToX(x, padH, trackW, totalMs);
                return true;
            }

            float rowH = 34f * d;
            float gap = 6f * d;
            int idx = (int) ((y - 26f * d) / (rowH + gap));
            if (idx >= 0 && idx < project.textOverlays.size()) {
                TextOverlayItem item = project.textOverlays.get(idx);
                selectedId = item.id;
                if (listener != null) {
                    listener.onTextLayerSelected(item);
                }

                long start = Math.max(0L, item.startTimeMs);
                long end = Math.min(totalMs, Math.max(start + 300L, item.endTimeMs));
                float leftX = padH + (start / (float) totalMs) * trackW;
                float rightX = Math.max(leftX + 26f * d, padH + (end / (float) totalMs) * trackW);

                dragTarget = item;
                origStartMs = start;
                origEndMs = end;
                float handleHit = 18f * d;
                if (Math.abs(x - leftX) <= handleHit) {
                    dragMode = MODE_RESIZE_START;
                } else if (Math.abs(x - rightX) <= handleHit) {
                    dragMode = MODE_RESIZE_END;
                } else if (x >= leftX && x <= rightX) {
                    dragMode = MODE_MOVE_LAYER;
                } else {
                    dragMode = MODE_SCRUB;
                    scrubToX(x, padH, trackW, totalMs);
                }
                invalidate();
                return true;
            }
            dragMode = MODE_SCRUB;
            scrubToX(x, padH, trackW, totalMs);
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (dragMode == MODE_SCRUB) {
                scrubToX(x, padH, trackW, totalMs);
                return true;
            } else if (dragTarget != null) {
                long deltaMs = (long) (((x - dragStartX) / trackW) * totalMs);
                if (dragMode == MODE_MOVE_LAYER) {
                    long dur = Math.max(300L, origEndMs - origStartMs);
                    long newStart = Math.max(0L, Math.min(totalMs - dur, origStartMs + deltaMs));
                    dragTarget.startTimeMs = newStart;
                    dragTarget.endTimeMs = newStart + dur;
                } else if (dragMode == MODE_RESIZE_START) {
                    long newStart = Math.max(0L, Math.min(origEndMs - 300L, origStartMs + deltaMs));
                    dragTarget.startTimeMs = newStart;
                } else if (dragMode == MODE_RESIZE_END) {
                    long newEnd = Math.max(origStartMs + 300L, Math.min(totalMs, origEndMs + deltaMs));
                    dragTarget.endTimeMs = newEnd;
                }
                invalidate();
                if (listener != null) {
                    listener.onTextLayerTimingChanged(dragTarget);
                }
                return true;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            dragMode = MODE_NONE;
            dragTarget = null;
            getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void scrubToX(float x, float padH, float trackW, long totalMs) {
        float r = Math.max(0f, Math.min(1f, (x - padH) / trackW));
        currentTimeMs = (long) (totalMs * r);
        invalidate();
        if (listener != null) {
            listener.onPlayheadScrubbed(currentTimeMs);
        }
    }
}
