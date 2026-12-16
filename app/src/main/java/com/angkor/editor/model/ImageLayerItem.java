package com.angkor.editor.model;

import java.util.UUID;

public class ImageLayerItem {
    public String id;
    public String uriString;
    public String stickerEmoji;
    public String category; // IMAGE, EMOJI, GAMING, LOVE, FUNNY, SOCIAL, NEON, KHMER, CUSTOM
    public boolean isSticker;
    public float opacity;
    public float scale;
    public float rotationDegrees;
    public float xFraction;
    public float yFraction;
    public long startMs;
    public long endMs;
    public String filterPreset; // NORMAL, VIVID, NOIR, WARM
    public String loopAnim; // NONE, PULSE, FLOATING, SHAKE, SWING, BLINK

    public ImageLayerItem(String uriString, String stickerEmoji, boolean isSticker, String category) {
        this.id = UUID.randomUUID().toString();
        this.uriString = uriString == null ? "" : uriString;
        this.stickerEmoji = stickerEmoji == null ? "" : stickerEmoji;
        this.isSticker = isSticker;
        this.category = category == null ? "IMAGE" : category;
        this.opacity = 1.0f;
        this.scale = 1.0f;
        this.rotationDegrees = 0f;
        this.xFraction = 0.5f;
        this.yFraction = 0.35f;
        this.startMs = 0L;
        this.endMs = 5000L;
        this.filterPreset = "NORMAL";
        this.loopAnim = "NONE";
    }

    public ImageLayerItem copy() {
        ImageLayerItem item = new ImageLayerItem(uriString, stickerEmoji, isSticker, category);
        item.id = this.id;
        item.opacity = this.opacity;
        item.scale = this.scale;
        item.rotationDegrees = this.rotationDegrees;
        item.xFraction = this.xFraction;
        item.yFraction = this.yFraction;
        item.startMs = this.startMs;
        item.endMs = this.endMs;
        item.filterPreset = this.filterPreset;
        item.loopAnim = this.loopAnim;
        return item;
    }
}
