package com.angkor.editor.model;

import android.graphics.Color;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class TextOverlayItem {

    // Font Styles
    public static final String STYLE_REGULAR = "REGULAR";
    public static final String STYLE_THIN = "THIN";
    public static final String STYLE_LIGHT = "LIGHT";
    public static final String STYLE_MEDIUM = "MEDIUM";
    public static final String STYLE_SEMI_BOLD = "SEMI_BOLD";
    public static final String STYLE_BOLD = "BOLD";
    public static final String STYLE_EXTRA_BOLD = "EXTRA_BOLD";
    public static final String STYLE_ITALIC = "ITALIC";
    public static final String STYLE_BOLD_ITALIC = "BOLD_ITALIC";

    // Text Alignment
    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_RIGHT = 2;

    // Entrance Animations
    public static final String ANIM_NONE = "NONE";
    public static final String ENT_FADE_IN = "FADE_IN";
    public static final String ENT_SLIDE_UP = "SLIDE_UP";
    public static final String ENT_SLIDE_DOWN = "SLIDE_DOWN";
    public static final String ENT_SLIDE_LEFT = "SLIDE_LEFT";
    public static final String ENT_SLIDE_RIGHT = "SLIDE_RIGHT";
    public static final String ENT_ZOOM_IN = "ZOOM_IN";
    public static final String ENT_BOUNCE_IN = "BOUNCE_IN";
    public static final String ENT_TYPEWRITER = "TYPEWRITER";

    // Exit Animations
    public static final String EXT_FADE_OUT = "FADE_OUT";
    public static final String EXT_SLIDE_OUT = "SLIDE_OUT";
    public static final String EXT_ZOOM_OUT = "ZOOM_OUT";
    public static final String EXT_BOUNCE_OUT = "BOUNCE_OUT";

    // Loop Animations
    public static final String LOOP_PULSE = "PULSE";
    public static final String LOOP_FLOATING = "FLOATING";
    public static final String LOOP_SHAKE = "SHAKE";
    public static final String LOOP_SWING = "SWING";
    public static final String LOOP_BLINK = "BLINK";

    public String id;
    public String text;
    public String fontName;
    public String fontStyle;
    public float fontSizePx; // 8px .. 200px
    public int textColor;
    public boolean gradientEnabled;
    public int gradientStartColor;
    public int gradientEndColor;
    public boolean hasBackgroundPill;
    public int backgroundColor;
    public float strokeWidthPx;
    public int strokeColor;
    public float shadowRadius;
    public int shadowColor;
    public float letterSpacing;
    public float lineSpacingMult;
    public int textAlignment;
    public float opacity;
    public float rotationDeg;
    public float normX;
    public float normY;

    // Timeline
    public long startTimeMs;
    public long endTimeMs;

    // Animations
    public String entranceAnim;
    public String exitAnim;
    public String loopAnim;
    public long animDurationMs;
    public float animSpeed;
    public long animDelayMs;

    public TextOverlayItem() {
        this.id = UUID.randomUUID().toString();
        this.text = "ANGKOR STUDIO";
        this.fontName = "Outfit";
        this.fontStyle = STYLE_BOLD;
        this.fontSizePx = 46f;
        this.textColor = Color.WHITE;
        this.gradientEnabled = false;
        this.gradientStartColor = 0xFFFF304F;
        this.gradientEndColor = 0xFF287BFF;
        this.hasBackgroundPill = true;
        this.backgroundColor = 0xAA08090D;
        this.strokeWidthPx = 0f;
        this.strokeColor = 0xFF08090D;
        this.shadowRadius = 6f;
        this.shadowColor = 0xCC000000;
        this.letterSpacing = 0.02f;
        this.lineSpacingMult = 1.15f;
        this.textAlignment = ALIGN_CENTER;
        this.opacity = 1.0f;
        this.rotationDeg = 0f;
        this.normX = 0.5f;
        this.normY = 0.5f;

        this.startTimeMs = 0L;
        this.endTimeMs = 4000L;

        this.entranceAnim = ENT_FADE_IN;
        this.exitAnim = EXT_FADE_OUT;
        this.loopAnim = ANIM_NONE;
        this.animDurationMs = 650L;
        this.animSpeed = 1.0f;
        this.animDelayMs = 0L;
    }

    public long getDurationMs() {
        return Math.max(300L, endTimeMs - startTimeMs);
    }

    public boolean isVisibleAt(long timeMs) {
        return timeMs >= startTimeMs && timeMs <= endTimeMs;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("text", text);
        obj.put("fontName", fontName);
        obj.put("fontStyle", fontStyle);
        obj.put("fontSizePx", (double) fontSizePx);
        obj.put("textColor", textColor);
        obj.put("gradientEnabled", gradientEnabled);
        obj.put("gradientStartColor", gradientStartColor);
        obj.put("gradientEndColor", gradientEndColor);
        obj.put("hasBackgroundPill", hasBackgroundPill);
        obj.put("backgroundColor", backgroundColor);
        obj.put("strokeWidthPx", (double) strokeWidthPx);
        obj.put("strokeColor", strokeColor);
        obj.put("shadowRadius", (double) shadowRadius);
        obj.put("shadowColor", shadowColor);
        obj.put("letterSpacing", (double) letterSpacing);
        obj.put("lineSpacingMult", (double) lineSpacingMult);
        obj.put("textAlignment", textAlignment);
        obj.put("opacity", (double) opacity);
        obj.put("rotationDeg", (double) rotationDeg);
        obj.put("normX", (double) normX);
        obj.put("normY", (double) normY);
        obj.put("startTimeMs", startTimeMs);
        obj.put("endTimeMs", endTimeMs);
        obj.put("entranceAnim", entranceAnim);
        obj.put("exitAnim", exitAnim);
        obj.put("loopAnim", loopAnim);
        obj.put("animDurationMs", animDurationMs);
        obj.put("animSpeed", (double) animSpeed);
        obj.put("animDelayMs", animDelayMs);
        return obj;
    }

    public static TextOverlayItem fromJson(JSONObject obj) {
        TextOverlayItem item = new TextOverlayItem();
        item.id = obj.optString("id", UUID.randomUUID().toString());
        item.text = obj.optString("text", "ANGKOR");
        item.fontName = obj.optString("fontName", "Outfit");
        item.fontStyle = obj.optString("fontStyle", STYLE_BOLD);
        if (obj.has("fontSizePx")) {
            item.fontSizePx = clamp((float) obj.optDouble("fontSizePx", 46.0), 8f, 200f);
        } else {
            float legacySp = (float) obj.optDouble("textSizeSp", 22.0);
            item.fontSizePx = clamp(legacySp * 2.0f, 8f, 200f);
        }
        item.textColor = obj.optInt("textColor", Color.WHITE);
        item.gradientEnabled = obj.optBoolean("gradientEnabled", false);
        item.gradientStartColor = obj.optInt("gradientStartColor", 0xFFFF304F);
        item.gradientEndColor = obj.optInt("gradientEndColor", 0xFF287BFF);
        item.hasBackgroundPill = obj.optBoolean("hasBackgroundPill", true);
        item.backgroundColor = obj.optInt("backgroundColor", 0xAA08090D);
        item.strokeWidthPx = (float) obj.optDouble("strokeWidthPx", 0.0);
        item.strokeColor = obj.optInt("strokeColor", 0xFF08090D);
        item.shadowRadius = (float) obj.optDouble("shadowRadius", 6.0);
        item.shadowColor = obj.optInt("shadowColor", 0xCC000000);
        item.letterSpacing = (float) obj.optDouble("letterSpacing", 0.02);
        item.lineSpacingMult = (float) obj.optDouble("lineSpacingMult", 1.15);
        item.textAlignment = obj.optInt("textAlignment", ALIGN_CENTER);
        item.opacity = clamp((float) obj.optDouble("opacity", 1.0), 0f, 1f);
        item.rotationDeg = (float) obj.optDouble("rotationDeg", 0.0);
        item.normX = (float) obj.optDouble("normX", 0.5);
        item.normY = (float) obj.optDouble("normY", 0.5);

        item.startTimeMs = Math.max(0L, obj.optLong("startTimeMs", 0L));
        item.endTimeMs = obj.optLong("endTimeMs", 5000L);
        if (item.endTimeMs <= item.startTimeMs) {
            item.endTimeMs = item.startTimeMs + 4000L;
        }

        item.entranceAnim = obj.optString("entranceAnim", ENT_FADE_IN);
        item.exitAnim = obj.optString("exitAnim", EXT_FADE_OUT);
        item.loopAnim = obj.optString("loopAnim", ANIM_NONE);
        item.animDurationMs = Math.max(200L, obj.optLong("animDurationMs", 650L));
        item.animSpeed = clamp((float) obj.optDouble("animSpeed", 1.0), 0.25f, 3.0f);
        item.animDelayMs = Math.max(0L, obj.optLong("animDelayMs", 0L));
        return item;
    }

    private static float clamp(float val, float min, float max) {
        return Math.max(min, Math.min(max, val));
    }
}
