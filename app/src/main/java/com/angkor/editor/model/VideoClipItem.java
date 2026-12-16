package com.angkor.editor.model;

import java.util.UUID;

public class VideoClipItem {
    public String id;
    public String uriString;
    public String displayName;
    public long durationMs;
    public long trimStartMs;
    public long trimEndMs;
    public float speed;
    public float volume;
    public boolean muted;
    public int rotationDegrees;
    public boolean flipHorizontal;
    public boolean flipVertical;
    public boolean reverseFlag;
    public String cropRatio; // ORIGINAL, 1:1, 9:16, 16:9, 4:3

    public VideoClipItem(String uriString, String displayName, long durationMs) {
        this.id = UUID.randomUUID().toString();
        this.uriString = uriString;
        this.displayName = displayName;
        this.durationMs = Math.max(1000L, durationMs);
        this.trimStartMs = 0L;
        this.trimEndMs = this.durationMs;
        this.speed = 1.0f;
        this.volume = 1.0f;
        this.muted = false;
        this.rotationDegrees = 0;
        this.flipHorizontal = false;
        this.flipVertical = false;
        this.reverseFlag = false;
        this.cropRatio = "ORIGINAL";
    }

    public VideoClipItem copy() {
        VideoClipItem c = new VideoClipItem(uriString, displayName, durationMs);
        c.id = this.id;
        c.trimStartMs = this.trimStartMs;
        c.trimEndMs = this.trimEndMs;
        c.speed = this.speed;
        c.volume = this.volume;
        c.muted = this.muted;
        c.rotationDegrees = this.rotationDegrees;
        c.flipHorizontal = this.flipHorizontal;
        c.flipVertical = this.flipVertical;
        c.reverseFlag = this.reverseFlag;
        c.cropRatio = this.cropRatio;
        return c;
    }

    public long getEffectiveDurationMs() {
        long trimmed = Math.max(300L, trimEndMs - trimStartMs);
        float safeSpeed = Math.max(0.25f, Math.min(4.0f, speed));
        return (long) (trimmed / safeSpeed);
    }
}
