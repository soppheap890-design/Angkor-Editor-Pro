package com.angkor.editor.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.VideoUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TimelineView extends View {

    public interface OnTimelineInteractionListener {
        void onSeekRequested(long timelinePositionMs);
        void onClipSelected(int clipIndex);
    }

    private EditorProject project;
    private int selectedClipIndex = 0;
    private long currentPositionMs = 0L;
    private OnTimelineInteractionListener listener;

    private final Paint rulerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rulerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipSelectedStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipNormalStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint audioTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint audioWavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint overlayTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playheadGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playheadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tempRect = new RectF();
    private final Rect srcRect = new Rect();
    private final Rect dstRect = new Rect();

    private final Map<String, Bitmap> thumbnailCache = new HashMap<String, Bitmap>();
    private final ExecutorService thumbExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean isDragging = false;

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
        float density = getResources().getDisplayMetrics().density;

        rulerPaint.setColor(0x33FFFFFF);
        rulerPaint.setStrokeWidth(1.5f * density);

        rulerTextPaint.setColor(0x99FFFFFF);
        rulerTextPaint.setTextSize(10f * density);

        clipBgPaint.setColor(0xFF171C2B);

        clipSelectedStroke.setStyle(Paint.Style.STROKE);
        clipSelectedStroke.setStrokeWidth(2.2f * density);
        clipSelectedStroke.setColor(0xFFFF304F);

        clipNormalStroke.setStyle(Paint.Style.STROKE);
        clipNormalStroke.setStrokeWidth(1f * density);
        clipNormalStroke.setColor(0x40FFFFFF);

        clipLabelPaint.setColor(Color.WHITE);
        clipLabelPaint.setTextSize(10.5f * density);

        audioTrackPaint.setColor(0x2E287BFF);
        audioWavePaint.setColor(0xFF287BFF);
        audioWavePaint.setStrokeWidth(2f * density);

        overlayTrackPaint.setColor(0x33FFD166);

        playheadGlowPaint.setColor(0x4DFF304F);
        playheadGlowPaint.setStrokeWidth(7f * density);

        playheadPaint.setColor(0xFFFF304F);
        playheadPaint.setStrokeWidth(2.4f * density);

        handlePaint.setColor(0xFFFF304F);
    }

    public void setProject(EditorProject project) {
        this.project = project;
        if (project != null && ProjectRepository.getInstance().isTimelineThumbnailsEnabled(getContext())) {
            loadMissingThumbnails();
        }
        invalidate();
    }

    public void setSelectedClipIndex(int index) {
        this.selectedClipIndex = index;
        invalidate();
    }

    public void setCurrentPositionMs(long posMs) {
        if (!isDragging) {
            this.currentPositionMs = posMs;
            invalidate();
        }
    }

    public void setOnTimelineInteractionListener(OnTimelineInteractionListener listener) {
        this.listener = listener;
    }

    private void loadMissingThumbnails() {
        if (project == null) {
            return;
        }
        for (int i = 0; i < project.clips.size(); i++) {
            final VideoClipItem clip = project.clips.get(i);
            if (clip.uriString == null || clip.uriString.isEmpty() || clip.isImageClip) {
                continue;
            }
            if (thumbnailCache.containsKey(clip.uriString)) {
                continue;
            }
            thumbnailCache.put(clip.uriString, null);
            thumbExecutor.execute(new Runnable() {
                @Override
                public void run() {
                    Bitmap frame = extractThumb(clip.uriString, clip.trimStartMs + 300L);
                    if (frame != null) {
                        thumbnailCache.put(clip.uriString, frame);
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                invalidate();
                            }
                        });
                    }
                }
            });
        }
    }

    private Bitmap extractThumb(String uriStr, long timeMs) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(getContext(), Uri.parse(uriStr));
            Bitmap raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (raw != null) {
                Bitmap scaled = Bitmap.createScaledBitmap(raw, 160, 90, true);
                if (scaled != raw) {
                    raw.recycle();
                }
                return scaled;
            }
        } catch (Exception ignored) {
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float padH = 14f * density;
        float trackW = Math.max(1f, w - padH * 2f);

        long totalMs = (project != null && project.getTotalDurationMs() > 0)
                ? project.getTotalDurationMs()
                : 10000L;

        // 1. Time Ruler
        float rulerY = 20f * density;
        canvas.drawLine(padH, rulerY, w - padH, rulerY, rulerPaint);
        int tickCount = 5;
        for (int i = 0; i <= tickCount; i++) {
            float ratio = (float) i / tickCount;
            float x = padH + trackW * ratio;
            canvas.drawLine(x, rulerY - 5f * density, x, rulerY, rulerPaint);
            long tickTime = (long) (totalMs * ratio);
            String label = VideoUtils.formatDuration(tickTime);
            float tw = rulerTextPaint.measureText(label);
            float tx = Math.max(padH, Math.min(w - padH - tw, x - tw / 2f));
            canvas.drawText(label, tx, 12f * density, rulerTextPaint);
        }

        // 2. Video Clip Track
        float videoTop = 28f * density;
        float videoBottom = videoTop + 48f * density;
        if (project != null && !project.clips.isEmpty()) {
            float cursorX = padH;
            for (int i = 0; i < project.clips.size(); i++) {
                VideoClipItem clip = project.clips.get(i);
                float fraction = (float) clip.getEffectiveDurationMs() / (float) totalMs;
                float segW = Math.max(24f * density, trackW * fraction);
                float rightX = (i == project.clips.size() - 1) ? (w - padH) : Math.min(w - padH, cursorX + segW);

                tempRect.set(cursorX + 2f * density, videoTop, rightX - 2f * density, videoBottom);
                canvas.drawRoundRect(tempRect, 10f * density, 10f * density, clipBgPaint);

                Bitmap thumb = thumbnailCache.get(clip.uriString);
                if (thumb != null && !thumb.isRecycled()) {
                    canvas.save();
                    android.graphics.Path path = new android.graphics.Path();
                    path.addRoundRect(tempRect, 10f * density, 10f * density, android.graphics.Path.Direction.CW);
                    canvas.clipPath(path);
                    srcRect.set(0, 0, thumb.getWidth(), thumb.getHeight());
                    float tileW = tempRect.height() * 1.4f;
                    for (float tx = tempRect.left; tx < tempRect.right; tx += tileW) {
                        dstRect.set((int) tx, (int) tempRect.top, (int) (tx + tileW), (int) tempRect.bottom);
                        canvas.drawBitmap(thumb, srcRect, dstRect, null);
                    }
                    Paint dim = new Paint();
                    dim.setColor(0x5508090D);
                    canvas.drawRect(tempRect, dim);
                    canvas.restore();
                }

                if (i == selectedClipIndex) {
                    canvas.drawRoundRect(tempRect, 10f * density, 10f * density, clipSelectedStroke);
                    // Trim handle pills on left/right of active clip
                    RectF leftHandle = new RectF(tempRect.left, tempRect.top + 8f * density,
                            tempRect.left + 6f * density, tempRect.bottom - 8f * density);
                    RectF rightHandle = new RectF(tempRect.right - 6f * density, tempRect.top + 8f * density,
                            tempRect.right, tempRect.bottom - 8f * density);
                    canvas.drawRoundRect(leftHandle, 3f * density, 3f * density, handlePaint);
                    canvas.drawRoundRect(rightHandle, 3f * density, 3f * density, handlePaint);
                } else {
                    canvas.drawRoundRect(tempRect, 10f * density, 10f * density, clipNormalStroke);
                }

                String badge = "#" + (i + 1) + " • " + VideoUtils.formatDuration(clip.getEffectiveDurationMs());
                if (tempRect.width() > 54f * density) {
                    canvas.drawText(badge, tempRect.left + 10f * density, videoBottom - 10f * density, clipLabelPaint);
                }
                cursorX = rightX;
            }
        }

        rulerTextPaint.setTypeface(com.angkor.editor.util.TranslationManager.getUiTypeface(getContext()));
        clipLabelPaint.setTypeface(com.angkor.editor.util.TranslationManager.getUiTypeface(getContext()));

        // 3. Audio Track (Music / Voiceover)
        float audioTop = videoBottom + 8f * density;
        float audioBottom = audioTop + 26f * density;
        tempRect.set(padH, audioTop, w - padH, audioBottom);
        boolean hasAudio = project != null
                && ((project.musicUriString != null && !project.musicUriString.isEmpty())
                || (project.voiceUriString != null && !project.voiceUriString.isEmpty()));
        if (hasAudio) {
            canvas.drawRoundRect(tempRect, 8f * density, 8f * density, audioTrackPaint);
            float midY = (audioTop + audioBottom) / 2f;
            float step = 6f * density;
            for (float x = padH + 6f * density; x < w - padH - 6f * density; x += step) {
                float amp = (float) (0.25 + 0.75 * Math.abs(Math.sin(x * 0.11))) * (10f * density);
                canvas.drawLine(x, midY - amp, x, midY + amp, audioWavePaint);
            }
        } else {
            Paint emptyAudio = new Paint(Paint.ANTI_ALIAS_FLAG);
            emptyAudio.setColor(0x14FFFFFF);
            canvas.drawRoundRect(tempRect, 8f * density, 8f * density, emptyAudio);
            canvas.drawText(
                    com.angkor.editor.util.TranslationManager.get(getContext(), "timeline_add_audio"),
                    padH + 10f * density, audioBottom - 8f * density, rulerTextPaint);
        }

        // 4. Overlay Track (Text & Stickers)
        float fxTop = audioBottom + 6f * density;
        float fxBottom = fxTop + 18f * density;
        if (project != null && (!project.textOverlays.isEmpty() || !project.stickerOverlays.isEmpty())) {
            tempRect.set(padH, fxTop, w - padH, fxBottom);
            canvas.drawRoundRect(tempRect, 6f * density, 6f * density, overlayTrackPaint);
            int count = project.textOverlays.size() + project.stickerOverlays.size();
            canvas.drawText(
                    com.angkor.editor.util.TranslationManager.format(getContext(), "timeline_overlays_count", count),
                    padH + 10f * density, fxBottom - 4f * density, clipLabelPaint);
        }

        // 5. Glowing Playhead
        float progress = Math.max(0f, Math.min(1f, (float) currentPositionMs / (float) totalMs));
        float headX = padH + trackW * progress;
        canvas.drawLine(headX, rulerY - 4f * density, headX, h - 4f * density, playheadGlowPaint);
        canvas.drawLine(headX, rulerY - 4f * density, headX, h - 4f * density, playheadPaint);
        canvas.drawCircle(headX, rulerY - 4f * density, 5.5f * density, playheadPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (project == null || project.clips.isEmpty()) {
            return false;
        }
        float density = getResources().getDisplayMetrics().density;
        float padH = 14f * density;
        float trackW = Math.max(1f, getWidth() - padH * 2f);
        long totalMs = Math.max(500L, project.getTotalDurationMs());

        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            isDragging = true;
            getParent().requestDisallowInterceptTouchEvent(true);
            handleTouchPosition(event.getX(), event.getY(), padH, trackW, totalMs, true);
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            handleTouchPosition(event.getX(), event.getY(), padH, trackW, totalMs, false);
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            isDragging = false;
            getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void handleTouchPosition(float x, float y, float padH, float trackW, long totalMs, boolean checkClipTap) {
        float ratio = Math.max(0f, Math.min(1f, (x - padH) / trackW));
        long seekMs = (long) (totalMs * ratio);
        currentPositionMs = seekMs;
        invalidate();

        if (checkClipTap) {
            long acc = 0L;
            for (int i = 0; i < project.clips.size(); i++) {
                long dur = project.clips.get(i).getEffectiveDurationMs();
                if (seekMs >= acc && seekMs <= acc + dur) {
                    if (selectedClipIndex != i) {
                        selectedClipIndex = i;
                        if (listener != null) {
                            listener.onClipSelected(i);
                        }
                    }
                    break;
                }
                acc += dur;
            }
        }
        if (listener != null) {
            listener.onSeekRequested(seekMs);
        }
    }
}
