package com.angkor.editor.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class EditorProject {
    public String id;
    public String title;
    public List<VideoClipItem> clips;
    public List<TextLayerItem> textLayers;
    public List<ImageLayerItem> imageLayers;
    public String bgmUriString;
    public String bgmName;
    public float bgmVolume;
    public float videoVolume;
    public String voiceoverPath;
    public float voiceoverVolume;
    public boolean audioFadeIn;
    public boolean audioFadeOut;
    public boolean noiseReduction;
    public boolean extractAudioOnly;
    public String filterPreset;     // NORMAL, VIVID, NOIR, WARM, NEON, COOL
    public String transitionPreset; // NONE, CROSSFADE, SLIDE, ZOOM
    public float brightness;        // -0.5 .. 0.5
    public float contrast;          // 0.5 .. 1.8
    public float saturation;        // 0.0 .. 2.0
    public String targetResolution; // 480p, 720p, 1080p, 2K, 4K
    public long updatedAtMillis;

    public EditorProject() {
        this.id = UUID.randomUUID().toString();
        this.title = "Angkor Project";
        this.clips = new ArrayList<VideoClipItem>();
        this.textLayers = new ArrayList<TextLayerItem>();
        this.imageLayers = new ArrayList<ImageLayerItem>();
        this.bgmUriString = "";
        this.bgmName = "";
        this.bgmVolume = 0.7f;
        this.videoVolume = 1.0f;
        this.voiceoverPath = "";
        this.voiceoverVolume = 1.0f;
        this.audioFadeIn = false;
        this.audioFadeOut = false;
        this.noiseReduction = false;
        this.extractAudioOnly = false;
        this.filterPreset = "NORMAL";
        this.transitionPreset = "CROSSFADE";
        this.brightness = 0.0f;
        this.contrast = 1.0f;
        this.saturation = 1.0f;
        this.targetResolution = "1080p";
        this.updatedAtMillis = System.currentTimeMillis();
    }

    public EditorProject deepCopy() {
        EditorProject p = new EditorProject();
        p.id = this.id;
        p.title = this.title;
        for (int i = 0; i < this.clips.size(); i++) {
            p.clips.add(this.clips.get(i).copy());
        }
        for (int i = 0; i < this.textLayers.size(); i++) {
            p.textLayers.add(this.textLayers.get(i).copy());
        }
        for (int i = 0; i < this.imageLayers.size(); i++) {
            p.imageLayers.add(this.imageLayers.get(i).copy());
        }
        p.bgmUriString = this.bgmUriString;
        p.bgmName = this.bgmName;
        p.bgmVolume = this.bgmVolume;
        p.videoVolume = this.videoVolume;
        p.voiceoverPath = this.voiceoverPath;
        p.voiceoverVolume = this.voiceoverVolume;
        p.audioFadeIn = this.audioFadeIn;
        p.audioFadeOut = this.audioFadeOut;
        p.noiseReduction = this.noiseReduction;
        p.extractAudioOnly = this.extractAudioOnly;
        p.filterPreset = this.filterPreset;
        p.transitionPreset = this.transitionPreset;
        p.brightness = this.brightness;
        p.contrast = this.contrast;
        p.saturation = this.saturation;
        p.targetResolution = this.targetResolution;
        p.updatedAtMillis = this.updatedAtMillis;
        return p;
    }

    public long getTotalDurationMs() {
        long total = 0L;
        for (int i = 0; i < clips.size(); i++) {
            total += clips.get(i).getEffectiveDurationMs();
        }
        return total;
    }
}
