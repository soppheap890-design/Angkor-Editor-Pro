package com.angkor.editor.view;

import android.content.Context;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.util.FontManager;

public class OverlayPreviewLayout extends FrameLayout {

    public interface OverlayListener {
        void onTextLayerChanged(TextLayerItem item);
        void onImageLayerChanged(ImageLayerItem item);
    }

    private OverlayListener listener;

    public OverlayPreviewLayout(Context context) {
        super(context);
    }

    public OverlayPreviewLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public OverlayPreviewLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setOverlayListener(OverlayListener listener) {
        this.listener = listener;
    }

    public void renderProject(final EditorProject project, long playheadMs, boolean animateLoop) {
        removeAllViews();
        if (project == null) return;

        int w = getWidth() > 0 ? getWidth() : 800;
        int h = getHeight() > 0 ? getHeight() : 450;

        for (int i = 0; i < project.imageLayers.size(); i++) {
            final ImageLayerItem img = project.imageLayers.get(i);
            if (playheadMs > 0 && (playheadMs < img.startMs || playheadMs > img.endMs)) {
                continue;
            }
            View node;
            if (img.isSticker && img.stickerEmoji != null && !img.stickerEmoji.isEmpty()) {
                TextView tv = new TextView(getContext());
                tv.setText(img.stickerEmoji);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f);
                node = tv;
            } else {
                ImageView iv = new ImageView(getContext());
                iv.setLayoutParams(new LayoutParams(160, 160));
                if (img.uriString != null && !img.uriString.isEmpty()) {
                    iv.setImageURI(Uri.parse(img.uriString));
                }
                node = iv;
            }
            node.setAlpha(img.opacity);
            node.setScaleX(img.scale);
            node.setScaleY(img.scale);
            node.setRotation(img.rotationDegrees);
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.leftMargin = Math.max(0, (int) (img.xFraction * w) - 60);
            lp.topMargin = Math.max(0, (int) (img.yFraction * h) - 60);
            node.setLayoutParams(lp);
            attachDragHandler(node, null, img);
            addView(node);
            if (animateLoop) {
                applyLoopAnimation(node, img.loopAnim);
            }
        }

        for (int i = 0; i < project.textLayers.size(); i++) {
            final TextLayerItem t = project.textLayers.get(i);
            if (playheadMs > 0 && (playheadMs < t.startMs || playheadMs > t.endMs)) {
                continue;
            }
            final TextView tv = new TextView(getContext());
            tv.setText(t.text);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(8f, Math.min(200f, t.fontSizePx * 2f)));
            Typeface tf = FontManager.resolveTypeface(getContext(), t.fontKey, t.customFontPath, t.fontStyle);
            tv.setTypeface(tf);
            tv.setAlpha(t.opacity);
            tv.setRotation(t.rotationDegrees);
            tv.setLetterSpacing(t.letterSpacing);
            tv.setLineSpacing(0f, t.lineSpacingMultiplier);
            if (t.alignment == 0) tv.setGravity(Gravity.START);
            else if (t.alignment == 2) tv.setGravity(Gravity.END);
            else tv.setGravity(Gravity.CENTER);

            if (Color.alpha(t.backgroundColor) > 0) {
                tv.setBackgroundColor(t.backgroundColor);
                tv.setPadding(16, 8, 16, 8);
            }
            if (t.shadowEnabled) {
                tv.setShadowLayer(6f, 3f, 3f, t.strokeColor);
            }
            if (t.useGradient) {
                tv.getPaint().setShader(new LinearGradient(0f, 0f, 320f, 0f, t.textColor, t.gradientEndColor, Shader.TileMode.CLAMP));
            } else {
                tv.setTextColor(t.textColor);
            }

            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.leftMargin = Math.max(0, (int) (t.xFraction * w) - 140);
            lp.topMargin = Math.max(0, (int) (t.yFraction * h) - 40);
            tv.setLayoutParams(lp);
            attachDragHandler(tv, t, null);
            addView(tv);
            if (animateLoop) {
                applyLoopAnimation(tv, t.loopAnim);
            }
        }
    }

    private void attachDragHandler(final View view, final TextLayerItem textItem, final ImageLayerItem imgItem) {
        final ScaleGestureDetector scaleDetector = new ScaleGestureDetector(
                getContext(),
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        if (textItem != null) {
                            textItem.fontSizePx = Math.max(8f, Math.min(200f, textItem.fontSizePx * detector.getScaleFactor()));
                            if (view instanceof TextView) {
                                ((TextView) view).setTextSize(TypedValue.COMPLEX_UNIT_PX, textItem.fontSizePx * 2f);
                            }
                            if (listener != null) listener.onTextLayerChanged(textItem);
                        } else if (imgItem != null) {
                            imgItem.scale = Math.max(0.3f, Math.min(3.0f, imgItem.scale * detector.getScaleFactor()));
                            view.setScaleX(imgItem.scale);
                            view.setScaleY(imgItem.scale);
                            if (listener != null) listener.onImageLayerChanged(imgItem);
                        }
                        return true;
                    }
                }
        );

        view.setOnTouchListener(new OnTouchListener() {
            float dX = 0f;
            float dY = 0f;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                scaleDetector.onTouchEvent(event);
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    dX = v.getX() - event.getRawX();
                    dY = v.getY() - event.getRawY();
                    return true;
                } else if (action == MotionEvent.ACTION_MOVE && event.getPointerCount() == 1) {
                    float nx = event.getRawX() + dX;
                    float ny = event.getRawY() + dY;
                    v.setX(nx);
                    v.setY(ny);
                    float pw = Math.max(1f, getWidth());
                    float ph = Math.max(1f, getHeight());
                    if (textItem != null) {
                        textItem.xFraction = Math.max(0.05f, Math.min(0.95f, (nx + v.getWidth() / 2f) / pw));
                        textItem.yFraction = Math.max(0.05f, Math.min(0.95f, (ny + v.getHeight() / 2f) / ph));
                        if (listener != null) listener.onTextLayerChanged(textItem);
                    } else if (imgItem != null) {
                        imgItem.xFraction = Math.max(0.05f, Math.min(0.95f, (nx + v.getWidth() / 2f) / pw));
                        imgItem.yFraction = Math.max(0.05f, Math.min(0.95f, (ny + v.getHeight() / 2f) / ph));
                        if (listener != null) listener.onImageLayerChanged(imgItem);
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void applyLoopAnimation(View v, String loopAnim) {
        if ("PULSE".equals(loopAnim)) {
            ScaleAnimation anim = new ScaleAnimation(0.94f, 1.06f, 0.94f, 1.06f,
                    Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            anim.setDuration(750);
            anim.setRepeatMode(Animation.REVERSE);
            anim.setRepeatCount(Animation.INFINITE);
            v.startAnimation(anim);
        } else if ("FLOATING".equals(loopAnim)) {
            TranslateAnimation anim = new TranslateAnimation(0f, 0f, -8f, 8f);
            anim.setDuration(1000);
            anim.setRepeatMode(Animation.REVERSE);
            anim.setRepeatCount(Animation.INFINITE);
            v.startAnimation(anim);
        } else if ("BLINK".equals(loopAnim)) {
            AlphaAnimation anim = new AlphaAnimation(1.0f, 0.25f);
            anim.setDuration(550);
            anim.setRepeatMode(Animation.REVERSE);
            anim.setRepeatCount(Animation.INFINITE);
            v.startAnimation(anim);
        } else if ("SHAKE".equals(loopAnim)) {
            TranslateAnimation anim = new TranslateAnimation(-6f, 6f, 0f, 0f);
            anim.setDuration(120);
            anim.setRepeatMode(Animation.REVERSE);
            anim.setRepeatCount(Animation.INFINITE);
            v.startAnimation(anim);
        }
    }
}
