package com.angkor.editor.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.core.content.ContextCompat;

import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.StickerOverlayItem;
import com.angkor.editor.model.TextOverlayItem;

import java.text.BreakIterator;
import java.util.List;
import java.util.Locale;

public class TextAnimationRenderer {

    public static class HitBox {
        public String id;
        public boolean isText;
        public RectF bounds = new RectF();
    }

    public static void drawProjectOverlaysAtTime(
            Canvas canvas,
            Context context,
            EditorProject project,
            int stageW,
            int stageH,
            long timeMs,
            String selectedId,
            boolean drawSelectionBox,
            List<HitBox> outHitBoxes
    ) {
        if (canvas == null || context == null || project == null || stageW <= 0 || stageH <= 0) {
            return;
        }
        if (outHitBoxes != null) {
            outHitBoxes.clear();
        }

        // 1. Stickers
        for (int i = 0; i < project.stickerOverlays.size(); i++) {
            StickerOverlayItem sticker = project.stickerOverlays.get(i);
            int sizePx = Math.max(16, (int) (Math.min(stageW, stageH) * 0.20f * sticker.scale));
            float left = Math.max(0f, Math.min(stageW - sizePx, sticker.normX * stageW - sizePx / 2f));
            float top = Math.max(0f, Math.min(stageH - sizePx, sticker.normY * stageH - sizePx / 2f));

            Drawable d = ContextCompat.getDrawable(context, sticker.drawableResId);
            if (d != null) {
                d.setBounds((int) left, (int) top, (int) (left + sizePx), (int) (top + sizePx));
                d.draw(canvas);
            } else {
                Bitmap bmp = BitmapFactory.decodeResource(context.getResources(), sticker.drawableResId);
                if (bmp != null) {
                    RectF dst = new RectF(left, top, left + sizePx, top + sizePx);
                    canvas.drawBitmap(bmp, null, dst, null);
                }
            }

            RectF box = new RectF(left, top, left + sizePx, top + sizePx);
            if (outHitBoxes != null) {
                HitBox hb = new HitBox();
                hb.id = sticker.id;
                hb.isText = false;
                hb.bounds.set(box);
                outHitBoxes.add(hb);
            }
            if (drawSelectionBox && sticker.id.equals(selectedId)) {
                drawSelectionRect(canvas, box, 0xFF287BFF, Math.min(stageW, stageH) / 360f);
            }
        }

        // 2. Animated Text Layers
        long projectDur = Math.max(4000L, project.getTotalDurationMs());
        for (int i = 0; i < project.textOverlays.size(); i++) {
            TextOverlayItem item = project.textOverlays.get(i);
            long start = Math.max(0L, item.startTimeMs);
            long end = item.endTimeMs > start ? item.endTimeMs : projectDur;
            if (timeMs < start || timeMs > end) {
                continue;
            }
            drawSingleTextOverlay(
                    canvas,
                    context,
                    item,
                    stageW,
                    stageH,
                    timeMs - start,
                    Math.max(300L, end - start),
                    drawSelectionBox && item.id.equals(selectedId),
                    outHitBoxes
            );
        }
    }

    public static void drawSingleTextOverlay(
            Canvas canvas,
            Context context,
            TextOverlayItem item,
            int stageW,
            int stageH,
            long relMs,
            long layerDurationMs,
            boolean isSelected,
            List<HitBox> outHitBoxes
    ) {
        if (item.text == null || item.text.trim().isEmpty()) {
            return;
        }

        float refScale = Math.min(stageW, stageH) / 360f;
        float speed = Math.max(0.25f, item.animSpeed);
        long delayMs = Math.min(Math.max(0L, layerDurationMs - 250L), (long) (item.animDelayMs / speed));
        long entDur = Math.max(120L, (long) (item.animDurationMs / speed));
        long extDur = Math.max(120L, (long) (item.animDurationMs / speed));
        long activeSpan = Math.max(200L, layerDurationMs - delayMs);
        if (entDur + extDur > activeSpan) {
            float ratio = (float) activeSpan / (float) (entDur + extDur);
            entDur = Math.max(80L, (long) (entDur * ratio));
            extDur = Math.max(80L, (long) (extDur * ratio));
        }

        boolean hasEntrance = item.entranceAnim != null && !TextOverlayItem.ANIM_NONE.equals(item.entranceAnim);
        if (relMs < delayMs && hasEntrance) {
            return;
        }

        float animAlpha = 1.0f;
        float offsetX = 0f;
        float offsetY = 0f;
        float scaleX = 1.0f;
        float scaleY = 1.0f;
        float extraRot = 0f;
        String renderText = item.text;

        // Entrance Animation
        long afterDelay = relMs - delayMs;
        if (hasEntrance && afterDelay >= 0L && afterDelay < entDur) {
            float pIn = clamp01((float) afterDelay / (float) entDur);
            if (TextOverlayItem.ENT_FADE_IN.equals(item.entranceAnim)) {
                animAlpha *= easeOutCubic(pIn);
            } else if (TextOverlayItem.ENT_SLIDE_UP.equals(item.entranceAnim)) {
                float e = easeOutCubic(pIn);
                animAlpha *= e;
                offsetY += (1f - e) * stageH * 0.16f;
            } else if (TextOverlayItem.ENT_SLIDE_DOWN.equals(item.entranceAnim)) {
                float e = easeOutCubic(pIn);
                animAlpha *= e;
                offsetY -= (1f - e) * stageH * 0.16f;
            } else if (TextOverlayItem.ENT_SLIDE_LEFT.equals(item.entranceAnim)) {
                float e = easeOutCubic(pIn);
                animAlpha *= e;
                offsetX += (1f - e) * stageW * 0.24f;
            } else if (TextOverlayItem.ENT_SLIDE_RIGHT.equals(item.entranceAnim)) {
                float e = easeOutCubic(pIn);
                animAlpha *= e;
                offsetX -= (1f - e) * stageW * 0.24f;
            } else if (TextOverlayItem.ENT_ZOOM_IN.equals(item.entranceAnim)) {
                float e = easeOutBack(pIn);
                animAlpha *= clamp01(pIn * 1.6f);
                float sc = Math.max(0.1f, 0.2f + 0.8f * e);
                scaleX *= sc;
                scaleY *= sc;
            } else if (TextOverlayItem.ENT_BOUNCE_IN.equals(item.entranceAnim)) {
                float e = bounceOut(pIn);
                animAlpha *= clamp01(pIn * 1.8f);
                float sc = Math.max(0.1f, e);
                scaleX *= sc;
                scaleY *= sc;
            } else if (TextOverlayItem.ENT_TYPEWRITER.equals(item.entranceAnim)) {
                renderText = sliceGraphemes(item.text, pIn);
                if (renderText.isEmpty()) {
                    return;
                }
            }
        }

        // Loop Animation (continuous during visible span)
        if (item.loopAnim != null && !TextOverlayItem.ANIM_NONE.equals(item.loopAnim)) {
            float sec = (Math.max(0L, afterDelay) / 1000f) * speed;
            float rad = sec * (float) (2.0 * Math.PI);
            if (TextOverlayItem.LOOP_PULSE.equals(item.loopAnim)) {
                float p = 1.0f + 0.085f * (float) Math.sin(rad * 1.25f);
                scaleX *= p;
                scaleY *= p;
            } else if (TextOverlayItem.LOOP_FLOATING.equals(item.loopAnim)) {
                offsetY += (float) Math.sin(rad * 0.9f) * stageH * 0.025f;
            } else if (TextOverlayItem.LOOP_SHAKE.equals(item.loopAnim)) {
                offsetX += (float) Math.sin(rad * 4.2f) * stageW * 0.011f;
                extraRot += (float) Math.cos(rad * 4.2f) * 2.2f;
            } else if (TextOverlayItem.LOOP_SWING.equals(item.loopAnim)) {
                extraRot += (float) Math.sin(rad * 1.05f) * 8.0f;
            } else if (TextOverlayItem.LOOP_BLINK.equals(item.loopAnim)) {
                float wave = 0.5f + 0.5f * (float) Math.cos(rad * 1.5f);
                animAlpha *= (0.28f + 0.72f * wave);
            }
        }

        // Exit Animation
        long exitStart = layerDurationMs - extDur;
        if (item.exitAnim != null && !TextOverlayItem.ANIM_NONE.equals(item.exitAnim) && relMs > exitStart) {
            float pOut = clamp01((float) (relMs - exitStart) / (float) extDur);
            if (TextOverlayItem.EXT_FADE_OUT.equals(item.exitAnim)) {
                animAlpha *= (1f - easeInCubic(pOut));
            } else if (TextOverlayItem.EXT_SLIDE_OUT.equals(item.exitAnim)) {
                float e = easeInCubic(pOut);
                animAlpha *= (1f - e);
                offsetY += e * stageH * 0.16f;
            } else if (TextOverlayItem.EXT_ZOOM_OUT.equals(item.exitAnim)) {
                float e = easeInCubic(pOut);
                animAlpha *= (1f - e);
                float sc = Math.max(0.05f, 1f - 0.8f * e);
                scaleX *= sc;
                scaleY *= sc;
            } else if (TextOverlayItem.EXT_BOUNCE_OUT.equals(item.exitAnim)) {
                float e = (float) Math.pow(pOut, 2);
                animAlpha *= (1f - e);
                float pop = 1.0f + 0.18f * (float) Math.sin(pOut * Math.PI) - 0.9f * e;
                float sc = Math.max(0.05f, pop);
                scaleX *= sc;
                scaleY *= sc;
            }
        }

        float totalAlpha = clamp01(item.opacity * animAlpha * FontManager.getWeightAlphaFactor(item.fontStyle));
        if (totalAlpha <= 0.01f) {
            return;
        }

        // Build TextPaint
        TextPaint fillPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        Typeface tf = FontManager.resolveStyledTypeface(context, item.fontName, item.fontStyle);
        fillPaint.setTypeface(tf);
        fillPaint.setFakeBoldText(FontManager.needsFakeBold(item.fontStyle));
        fillPaint.setTextSkewX(FontManager.getItalicSkewX(item.fontStyle));
        float textSizePx = Math.max(6f, item.fontSizePx * refScale);
        fillPaint.setTextSize(textSizePx);
        fillPaint.setLetterSpacing(item.letterSpacing);

        int maxWrapWidth = Math.max(40, (int) (stageW * 0.88f));
        Layout.Alignment align = Layout.Alignment.ALIGN_CENTER;
        if (item.textAlignment == TextOverlayItem.ALIGN_LEFT) {
            align = Layout.Alignment.ALIGN_NORMAL;
        } else if (item.textAlignment == TextOverlayItem.ALIGN_RIGHT) {
            align = Layout.Alignment.ALIGN_OPPOSITE;
        }

        StaticLayout measureLayout = buildStaticLayout(renderText, fillPaint, maxWrapWidth, align, item.lineSpacingMult);
        float tightW = 0f;
        for (int line = 0; line < measureLayout.getLineCount(); line++) {
            tightW = Math.max(tightW, measureLayout.getLineWidth(line));
        }
        int contentW = Math.max(12, Math.min(maxWrapWidth, (int) Math.ceil(tightW + 4f * refScale)));
        StaticLayout layout = buildStaticLayout(renderText, fillPaint, contentW, align, item.lineSpacingMult);
        int contentH = Math.max(12, layout.getHeight());

        float padH = item.hasBackgroundPill ? 14f * refScale : 6f * refScale;
        float padV = item.hasBackgroundPill ? 8f * refScale : 4f * refScale;
        float boxW = contentW + padH * 2f;
        float boxH = contentH + padV * 2f;

        float centerX = clamp(item.normX * stageW, boxW * 0.15f, stageW - boxW * 0.15f) + offsetX;
        float centerY = clamp(item.normY * stageH, boxH * 0.15f, stageH - boxH * 0.15f) + offsetY;

        RectF localBox = new RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f);

        if (outHitBoxes != null) {
            HitBox hb = new HitBox();
            hb.id = item.id;
            hb.isText = true;
            hb.bounds.set(
                    centerX - (boxW * scaleX) / 2f,
                    centerY - (boxH * scaleY) / 2f,
                    centerX + (boxW * scaleX) / 2f,
                    centerY + (boxH * scaleY) / 2f
            );
            outHitBoxes.add(hb);
        }

        canvas.save();
        canvas.translate(centerX, centerY);
        canvas.rotate(item.rotationDeg + extraRot);
        canvas.scale(scaleX, scaleY);

        // Background Pill
        if (item.hasBackgroundPill) {
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setColor(applyAlphaToColor(item.backgroundColor, totalAlpha));
            float radius = 14f * refScale;
            canvas.drawRoundRect(localBox, radius, radius, bgPaint);

            Paint bgStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgStroke.setStyle(Paint.Style.STROKE);
            bgStroke.setStrokeWidth(Math.max(1f, 1.3f * refScale));
            bgStroke.setColor(applyAlphaToColor(0x44FFFFFF, totalAlpha));
            canvas.drawRoundRect(localBox, radius, radius, bgStroke);
        }

        if (isSelected) {
            drawSelectionRect(canvas, localBox, 0xFFFF304F, refScale);
        }

        canvas.translate(-contentW / 2f, -contentH / 2f);

        // Shadow on fill
        if (item.shadowRadius > 0.2f) {
            fillPaint.setShadowLayer(
                    item.shadowRadius * refScale,
                    1.5f * refScale,
                    2.5f * refScale,
                    applyAlphaToColor(item.shadowColor, totalAlpha)
            );
        }

        // Extra stroke for bold simulation or user stroke
        float userStroke = item.strokeWidthPx * refScale;
        float weightStroke = FontManager.getExtraWeightStrokeRatio(item.fontStyle) * textSizePx;

        if (userStroke > 0.25f) {
            TextPaint strokePaint = new TextPaint(fillPaint);
            strokePaint.clearShadowLayer();
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeWidth(userStroke * 2f);
            strokePaint.setColor(applyAlphaToColor(item.strokeColor, totalAlpha));
            StaticLayout strokeLayout = buildStaticLayout(renderText, strokePaint, contentW, align, item.lineSpacingMult);
            strokeLayout.draw(canvas);
        }

        if (item.gradientEnabled) {
            int c1 = applyAlphaToColor(item.gradientStartColor, totalAlpha);
            int c2 = applyAlphaToColor(item.gradientEndColor, totalAlpha);
            fillPaint.setShader(new LinearGradient(0f, 0f, contentW, contentH, c1, c2, Shader.TileMode.CLAMP));
            fillPaint.setColor(Color.WHITE);
            fillPaint.setAlpha((int) (totalAlpha * 255f));
        } else {
            fillPaint.setShader(null);
            fillPaint.setColor(applyAlphaToColor(item.textColor, totalAlpha));
        }

        if (weightStroke > 0.4f && Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            TextPaint boldHelper = new TextPaint(fillPaint);
            boldHelper.clearShadowLayer();
            boldHelper.setStyle(Paint.Style.FILL_AND_STROKE);
            boldHelper.setStrokeWidth(weightStroke);
            StaticLayout boldLayout = buildStaticLayout(renderText, boldHelper, contentW, align, item.lineSpacingMult);
            boldLayout.draw(canvas);
        } else {
            layout.draw(canvas);
        }

        canvas.restore();
    }

    private static StaticLayout buildStaticLayout(
            String text,
            TextPaint paint,
            int width,
            Layout.Alignment align,
            float lineSpacingMult
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return StaticLayout.Builder.obtain(text, 0, text.length(), paint, Math.max(1, width))
                    .setAlignment(align)
                    .setLineSpacing(0f, Math.max(0.6f, lineSpacingMult))
                    .setIncludePad(false)
                    .build();
        } else {
            return new StaticLayout(
                    text, paint, Math.max(1, width), align,
                    Math.max(0.6f, lineSpacingMult), 0f, false);
        }
    }

    private static void drawSelectionRect(Canvas canvas, RectF rect, int color, float refScale) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, 2f * refScale));
        p.setColor(color);
        float r = 10f * refScale;
        canvas.drawRoundRect(rect, r, r, p);

        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(Color.WHITE);
        float dr = Math.max(3.5f, 4f * refScale);
        canvas.drawCircle(rect.left, rect.top, dr, dot);
        canvas.drawCircle(rect.right, rect.top, dr, dot);
        canvas.drawCircle(rect.left, rect.bottom, dr, dot);
        canvas.drawCircle(rect.right, rect.bottom, dr, dot);
    }

    public static String sliceGraphemes(String text, float progress01) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        float p = clamp01(progress01);
        if (p >= 0.99f) {
            return text;
        }
        BreakIterator it = BreakIterator.getCharacterInstance(Locale.getDefault());
        it.setText(text);
        int count = 0;
        int boundary = it.first();
        while (boundary != BreakIterator.DONE) {
            int next = it.next();
            if (next != BreakIterator.DONE) {
                count++;
            }
            boundary = next;
        }
        int target = Math.max(0, Math.round(count * p));
        if (target == 0) {
            return "";
        }
        it.first();
        int idx = 0;
        int endOffset = 0;
        while (idx < target) {
            int next = it.next();
            if (next == BreakIterator.DONE) {
                break;
            }
            endOffset = next;
            idx++;
        }
        return text.substring(0, Math.min(text.length(), endOffset));
    }

    private static int applyAlphaToColor(int color, float alphaFactor) {
        int baseA = Color.alpha(color);
        int newA = Math.max(0, Math.min(255, Math.round(baseA * clamp01(alphaFactor))));
        return Color.argb(newA, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float easeOutCubic(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float easeInCubic(float t) {
        return t * t * t;
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    private static float bounceOut(float t) {
        float n1 = 7.5625f;
        float d1 = 2.75f;
        if (t < 1f / d1) {
            return n1 * t * t;
        } else if (t < 2f / d1) {
            float u = t - 1.5f / d1;
            return n1 * u * u + 0.75f;
        } else if (t < 2.5f / d1) {
            float u = t - 2.25f / d1;
            return n1 * u * u + 0.9375f;
        } else {
            float u = t - 2.625f / d1;
            return n1 * u * u + 0.984375f;
        }
    }
}
