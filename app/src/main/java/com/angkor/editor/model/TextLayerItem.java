package com.angkor.editor.model;

import java.util.UUID;

public class TextLayerItem {
    public String id;
    public String text;
    public String fontKey;
    public String customFontPath;
    public String fontStyle; // REGULAR, BOLD, ITALIC, THIN, LIGHT, MEDIUM, SEMI_BOLD, EXTRA_BOLD
    public float fontSizePx; // 8 .. 200
    public int textColor;
    public boolean useGradient;
    public int gradientEndColor;
    public int backgroundColor;
    public int strokeColor;
    public float strokeWidth;
    public boolean shadowEnabled;
    public float letterSpacing;
    public float lineSpacingMultiplier;
    public int alignment; // 0 = LEFT, 1 = CENTER, 2 = RIGHT
    public float opacity; // 0.1 .. 1.0
    public float rotationDegrees;
    public float xFraction;
    public float yFraction;
    public long startMs;
    public long endMs;
    public String entranceAnim; // NONE, FADE_IN, SLIDE_UP, SLIDE_DOWN, SLIDE_LEFT, SLIDE_RIGHT, ZOOM_IN, BOUNCE_IN, TYPEWRITER
    public String exitAnim;     // NONE, FADE_OUT, SLIDE_OUT, ZOOM_OUT, BOUNCE_OUT
    public String loopAnim;     // NONE, PULSE, FLOATING, SHAKE, SWING, BLINK
    public long animDurationMs;
    public long animDelayMs;
    public float animSpeed;

    public TextLayerItem(String text) {
        this.id = UUID.randomUUID().toString();
        this.text = text;
        this.fontKey = "kantumruy";
        this.customFontPath = "";
        this.fontStyle = "BOLD";
        this.fontSizePx = 32f;
        this.textColor = 0xFFFFFFFF;
        this.useGradient = false;
        this.gradientEndColor = 0xFFFF304F;
        this.backgroundColor = 0x00000000;
        this.strokeColor = 0xFF08090D;
        this.strokeWidth = 3f;
        this.shadowEnabled = true;
        this.letterSpacing = 0.0f;
        this.lineSpacingMultiplier = 1.2f;
        this.alignment = 1;
        this.opacity = 1.0f;
        this.rotationDegrees = 0f;
        this.xFraction = 0.5f;
        this.yFraction = 0.78f;
        this.startMs = 0L;
        this.endMs = 5000L;
        this.entranceAnim = "FADE_IN";
        this.exitAnim = "FADE_OUT";
        this.loopAnim = "NONE";
        this.animDurationMs = 700L;
        this.animDelayMs = 0L;
        this.animSpeed = 1.0f;
    }

    public TextLayerItem copy() {
        TextLayerItem t = new TextLayerItem(this.text);
        t.id = this.id;
        t.fontKey = this.fontKey;
        t.customFontPath = this.customFontPath;
        t.fontStyle = this.fontStyle;
        t.fontSizePx = this.fontSizePx;
        t.textColor = this.textColor;
        t.useGradient = this.useGradient;
        t.gradientEndColor = this.gradientEndColor;
        t.backgroundColor = this.backgroundColor;
        t.strokeColor = this.strokeColor;
        t.strokeWidth = this.strokeWidth;
        t.shadowEnabled = this.shadowEnabled;
        t.letterSpacing = this.letterSpacing;
        t.lineSpacingMultiplier = this.lineSpacingMultiplier;
        t.alignment = this.alignment;
        t.opacity = this.opacity;
        t.rotationDegrees = this.rotationDegrees;
        t.xFraction = this.xFraction;
        t.yFraction = this.yFraction;
        t.startMs = this.startMs;
        t.endMs = this.endMs;
        t.entranceAnim = this.entranceAnim;
        t.exitAnim = this.exitAnim;
        t.loopAnim = this.loopAnim;
        t.animDurationMs = this.animDurationMs;
        t.animDelayMs = this.animDelayMs;
        t.animSpeed = this.animSpeed;
        return t;
    }
}
