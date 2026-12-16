package com.angkor.editor.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class VideoClipItem {
    public String id;
    public String uriString;
    public String displayName;
    public long originalDurationMs;
    public long trimStartMs;
    public long trimEndMs;
    public int rotationDegrees;
    public float speed;
    public float volume;
    public boolean muted;
    public String transitionType;
    public boolean isImageClip;

    public VideoClipItem() {
        this.id = UUID.randomUUID().toString();
        this.uriString = "";
        this.displayName = "Clip";
        this.originalDurationMs = 4000L;
        this.trimStartMs = 0L;
        this.trimEndMs = 4000L;
        this.rotationDegrees = 0;
        this.speed = 1.0f;
        this.volume = 1.0f;
        this.muted = false;
        this.transitionType = "None";
        this.isImageClip = false;
    }

    public VideoClipItem(String uriString, String displayName, long durationMs, boolean isImageClip) {
        this();
        this.uriString = uriString != null ? uriString : "";
        this.displayName = displayName != null ? displayName : "Video Clip";
        this.originalDurationMs = Math.max(500L, durationMs);
        this.trimStartMs = 0L;
        this.trimEndMs = this.originalDurationMs;
        this.isImageClip = isImageClip;
    }

    public long getTrimmedDurationMs() {
        return Math.max(200L, trimEndMs - trimStartMs);
    }

    public long getEffectiveDurationMs() {
        float safeSpeed = Math.max(0.25f, speed);
        return Math.max(200L, (long) (getTrimmedDurationMs() / safeSpeed));
    }

    public VideoClipItem copy() {
        VideoClipItem item = new VideoClipItem();
        item.id = UUID.randomUUID().toString();
        item.uriString = this.uriString;
        item.displayName = this.displayName;
        item.originalDurationMs = this.originalDurationMs;
        item.trimStartMs = this.trimStartMs;
        item.trimEndMs = this.trimEndMs;
        item.rotationDegrees = this.rotationDegrees;
        item.speed = this.speed;
        item.volume = this.volume;
        item.muted = this.muted;
        item.transitionType = this.transitionType;
        item.isImageClip = this.isImageClip;
        return item;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("uriString", uriString);
        obj.put("displayName", displayName);
        obj.put("originalDurationMs", originalDurationMs);
        obj.put("trimStartMs", trimStartMs);
        obj.put("trimEndMs", trimEndMs);
        obj.put("rotationDegrees", rotationDegrees);
        obj.put("speed", (double) speed);
        obj.put("volume", (double) volume);
        obj.put("muted", muted);
        obj.put("transitionType", transitionType);
        obj.put("isImageClip", isImageClip);
        return obj;
    }

    public static VideoClipItem fromJson(JSONObject obj) {
        VideoClipItem item = new VideoClipItem();
        item.id = obj.optString("id", UUID.randomUUID().toString());
        item.uriString = obj.optString("uriString", "");
        item.displayName = obj.optString("displayName", "Clip");
        item.originalDurationMs = obj.optLong("originalDurationMs", 4000L);
        item.trimStartMs = obj.optLong("trimStartMs", 0L);
        item.trimEndMs = obj.optLong("trimEndMs", item.originalDurationMs);
        item.rotationDegrees = obj.optInt("rotationDegrees", 0);
        item.speed = (float) obj.optDouble("speed", 1.0);
        item.volume = (float) obj.optDouble("volume", 1.0);
        item.muted = obj.optBoolean("muted", false);
        item.transitionType = obj.optString("transitionType", "None");
        item.isImageClip = obj.optBoolean("isImageClip", false);
        return item;
    }
}
