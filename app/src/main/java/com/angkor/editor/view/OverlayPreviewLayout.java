package com.angkor.editor.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.StickerOverlayItem;
import com.angkor.editor.model.TextOverlayItem;
import com.angkor.editor.util.TextAnimationRenderer;

import java.util.ArrayList;
import java.util.List;

public class OverlayPreviewLayout extends View {

    public interface OnOverlaySelectedListener {
        void onTextOverlaySelected(TextOverlayItem item);
        void onStickerOverlaySelected(StickerOverlayItem item);
        void onTextSizePinched(TextOverlayItem item, float newSizePx);
    }

    private EditorProject project;
    private boolean interactive = false;
    private String selectedOverlayId = null;
    private long currentTimeMs = 0L;
    private OnOverlaySelectedListener listener;

    private final List<TextAnimationRenderer.HitBox> hitBoxes = new ArrayList<TextAnimationRenderer.HitBox>();
    private TextOverlayItem activeDragText;
    private StickerOverlayItem activeDragSticker;
    private float lastTouchX;
    private float lastTouchY;
    private boolean isScaling = false;
    private ScaleGestureDetector scaleDetector;

    public OverlayPreviewLayout(Context context) {
        super(context);
        init(context);
    }

    public OverlayPreviewLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public OverlayPreviewLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector detector) {
                isScaling = true;
                return findSelectedText() != null || findSelectedSticker() != null;
            }

            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                TextOverlayItem textItem = findSelectedText();
                if (textItem != null) {
                    float updated = Math.max(8f, Math.min(200f, textItem.fontSizePx * factor));
                    textItem.fontSizePx = updated;
                    invalidate();
                    if (listener != null) {
                        listener.onTextSizePinched(textItem, updated);
                    }
                    return true;
                }
                StickerOverlayItem sticker = findSelectedSticker();
                if (sticker != null) {
                    sticker.scale = Math.max(0.3f, Math.min(2.5f, sticker.scale * factor));
                    invalidate();
                    return true;
                }
                return false;
            }

            @Override
            public void onScaleEnd(ScaleGestureDetector detector) {
                isScaling = false;
            }
        });
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        invalidate();
    }

    public void setSelectedOverlayId(String id) {
        this.selectedOverlayId = id;
        invalidate();
    }

    public void setCurrentTimeMs(long timeMs) {
        this.currentTimeMs = Math.max(0L, timeMs);
        invalidate();
    }

    public void setOnOverlaySelectedListener(OnOverlaySelectedListener listener) {
        this.listener = listener;
    }

    public void bindProject(EditorProject project) {
        this.project = project;
        invalidate();
    }

    public void refreshOverlays() {
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (project == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        TextAnimationRenderer.drawProjectOverlaysAtTime(
                canvas,
                getContext(),
                project,
                getWidth(),
                getHeight(),
                currentTimeMs,
                selectedOverlayId,
                interactive,
                hitBoxes
        );
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!interactive || project == null || getWidth() <= 0 || getHeight() <= 0) {
            return false;
        }
        scaleDetector.onTouchEvent(event);

        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            float x = event.getX();
            float y = event.getY();
            lastTouchX = x;
            lastTouchY = y;
            activeDragText = null;
            activeDragSticker = null;

            for (int i = hitBoxes.size() - 1; i >= 0; i--) {
                TextAnimationRenderer.HitBox hb = hitBoxes.get(i);
                float expand = 24f;
                if (x >= hb.bounds.left - expand && x <= hb.bounds.right + expand
                        && y >= hb.bounds.top - expand && y <= hb.bounds.bottom + expand) {
                    selectedOverlayId = hb.id;
                    if (hb.isText) {
                        activeDragText = findTextById(hb.id);
                        if (activeDragText != null && listener != null) {
                            listener.onTextOverlaySelected(activeDragText);
                        }
                    } else {
                        activeDragSticker = findStickerById(hb.id);
                        if (activeDragSticker != null && listener != null) {
                            listener.onStickerOverlaySelected(activeDragSticker);
                        }
                    }
                    invalidate();
                    return true;
                }
            }
            return false;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (isScaling || event.getPointerCount() > 1) {
                return true;
            }
            float dx = event.getX() - lastTouchX;
            float dy = event.getY() - lastTouchY;
            lastTouchX = event.getX();
            lastTouchY = event.getY();

            if (activeDragText != null) {
                activeDragText.normX = clamp01(activeDragText.normX + dx / getWidth());
                activeDragText.normY = clamp01(activeDragText.normY + dy / getHeight());
                invalidate();
                return true;
            } else if (activeDragSticker != null) {
                activeDragSticker.normX = clamp01(activeDragSticker.normX + dx / getWidth());
                activeDragSticker.normY = clamp01(activeDragSticker.normY + dy / getHeight());
                invalidate();
                return true;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            activeDragText = null;
            activeDragSticker = null;
        }
        return super.onTouchEvent(event);
    }

    private TextOverlayItem findSelectedText() {
        return selectedOverlayId != null ? findTextById(selectedOverlayId) : null;
    }

    private StickerOverlayItem findSelectedSticker() {
        return selectedOverlayId != null ? findStickerById(selectedOverlayId) : null;
    }

    private TextOverlayItem findTextById(String id) {
        if (project == null || id == null) return null;
        for (int i = 0; i < project.textOverlays.size(); i++) {
            if (id.equals(project.textOverlays.get(i).id)) {
                return project.textOverlays.get(i);
            }
        }
        return null;
    }

    private StickerOverlayItem findStickerById(String id) {
        if (project == null || id == null) return null;
        for (int i = 0; i < project.stickerOverlays.size(); i++) {
            if (id.equals(project.stickerOverlays.get(i).id)) {
                return project.stickerOverlays.get(i);
            }
        }
        return null;
    }

    private float clamp01(float v) {
        return Math.max(0.05f, Math.min(0.95f, v));
    }

    public static Bitmap renderOverlaysToBitmapAtTime(
            Context context, EditorProject project, int width, int height, long timeMs) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.TRANSPARENT);
        TextAnimationRenderer.drawProjectOverlaysAtTime(
                canvas, context, project, width, height, timeMs, null, false, null);
        return bitmap;
    }
}
