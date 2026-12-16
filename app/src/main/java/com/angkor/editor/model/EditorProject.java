package com.angkor.editor.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class EditorProject {
    public String id;
    public String title;
    public long updatedAtMs;
    public List<VideoClipItem> clips;
    public String aspectRatio;
    public String musicUriString;
    public String musicName;
    public float musicVolume;
    public boolean musicLoop;
    public String voiceUriString;
    public float voiceVolume;
    public String filterPreset;
    public float brightness;
    public float contrast;
    public float saturation;
    public float warmth;
    public List<TextOverlayItem> textOverlays;
    public List<StickerOverlayItem> stickerOverlays;
    public int exportResolution;
    public int exportFps;

    public EditorProject() {
        this.id = UUID.randomUUID().toString();
        this.title = "Angkor Cut";
        this.updatedAtMs = System.currentTimeMillis();
        this.clips = new ArrayList<VideoClipItem>();
        this.aspectRatio = "Original";
        this.musicUriString = "";
        this.musicName = "";
        this.musicVolume = 0.65f;
        this.musicLoop = true;
        this.voiceUriString = "";
        this.voiceVolume = 1.0f;
        this.filterPreset = "Original";
        this.brightness = 0.0f;
        this.contrast = 1.0f;
        this.saturation = 1.0f;
        this.warmth = 0.0f;
        this.textOverlays = new ArrayList<TextOverlayItem>();
        this.stickerOverlays = new ArrayList<StickerOverlayItem>();
        this.exportResolution = 1080;
        this.exportFps = 30;
    }

    public long getTotalDurationMs() {
        long total = 0L;
        for (int i = 0; i < clips.size(); i++) {
            total += clips.get(i).getEffectiveDurationMs();
        }
        return total;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("title", title);
        obj.put("updatedAtMs", updatedAtMs);
        obj.put("aspectRatio", aspectRatio);
        obj.put("musicUriString", musicUriString);
        obj.put("musicName", musicName);
        obj.put("musicVolume", (double) musicVolume);
        obj.put("musicLoop", musicLoop);
        obj.put("voiceUriString", voiceUriString);
        obj.put("voiceVolume", (double) voiceVolume);
        obj.put("filterPreset", filterPreset);
        obj.put("brightness", (double) brightness);
        obj.put("contrast", (double) contrast);
        obj.put("saturation", (double) saturation);
        obj.put("warmth", (double) warmth);
        obj.put("exportResolution", exportResolution);
        obj.put("exportFps", exportFps);

        JSONArray clipArr = new JSONArray();
        for (int i = 0; i < clips.size(); i++) {
            clipArr.put(clips.get(i).toJson());
        }
        obj.put("clips", clipArr);

        JSONArray textArr = new JSONArray();
        for (int i = 0; i < textOverlays.size(); i++) {
            textArr.put(textOverlays.get(i).toJson());
        }
        obj.put("textOverlays", textArr);

        JSONArray stickerArr = new JSONArray();
        for (int i = 0; i < stickerOverlays.size(); i++) {
            stickerArr.put(stickerOverlays.get(i).toJson());
        }
        obj.put("stickerOverlays", stickerArr);

        return obj;
    }

    public static EditorProject fromJson(JSONObject obj) {
        EditorProject p = new EditorProject();
        p.id = obj.optString("id", UUID.randomUUID().toString());
        p.title = obj.optString("title", "Angkor Cut");
        p.updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis());
        p.aspectRatio = obj.optString("aspectRatio", "Original");
        p.musicUriString = obj.optString("musicUriString", "");
        p.musicName = obj.optString("musicName", "");
        p.musicVolume = (float) obj.optDouble("musicVolume", 0.65);
        p.musicLoop = obj.optBoolean("musicLoop", true);
        p.voiceUriString = obj.optString("voiceUriString", "");
        p.voiceVolume = (float) obj.optDouble("voiceVolume", 1.0);
        p.filterPreset = obj.optString("filterPreset", "Original");
        p.brightness = (float) obj.optDouble("brightness", 0.0);
        p.contrast = (float) obj.optDouble("contrast", 1.0);
        p.saturation = (float) obj.optDouble("saturation", 1.0);
        p.warmth = (float) obj.optDouble("warmth", 0.0);
        p.exportResolution = obj.optInt("exportResolution", 1080);
        p.exportFps = obj.optInt("exportFps", 30);

        JSONArray clipArr = obj.optJSONArray("clips");
        if (clipArr != null) {
            for (int i = 0; i < clipArr.length(); i++) {
                JSONObject cObj = clipArr.optJSONObject(i);
                if (cObj != null) {
                    p.clips.add(VideoClipItem.fromJson(cObj));
                }
            }
        }

        JSONArray textArr = obj.optJSONArray("textOverlays");
        if (textArr != null) {
            for (int i = 0; i < textArr.length(); i++) {
                JSONObject tObj = textArr.optJSONObject(i);
                if (tObj != null) {
                    p.textOverlays.add(TextOverlayItem.fromJson(tObj));
                }
            }
        }

        JSONArray stickerArr = obj.optJSONArray("stickerOverlays");
        if (stickerArr != null) {
            for (int i = 0; i < stickerArr.length(); i++) {
                JSONObject sObj = stickerArr.optJSONObject(i);
                if (sObj != null) {
                    p.stickerOverlays.add(StickerOverlayItem.fromJson(sObj));
                }
            }
        }
        return p;
    }
}
