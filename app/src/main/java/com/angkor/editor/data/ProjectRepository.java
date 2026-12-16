package com.angkor.editor.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.model.VideoClipItem;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

public class ProjectRepository {

    private static final String PREFS_NAME = "angkor_projects_store";
    private static final String KEY_PROJECTS = "projects_json";
    private static final String KEY_ACTIVE_PROJECT = "active_project_json";
    private static final String KEY_EXPORT_HISTORY = "export_history_json";

    private static ProjectRepository instance;
    private final SharedPreferences prefs;
    private EditorProject activeProject;
    private final Stack<EditorProject> undoStack = new Stack<EditorProject>();
    private final Stack<EditorProject> redoStack = new Stack<EditorProject>();

    private ProjectRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String activeJson = prefs.getString(KEY_ACTIVE_PROJECT, null);
        if (activeJson != null) {
            try {
                this.activeProject = decodeProject(new JSONObject(activeJson));
            } catch (Exception e) {
                this.activeProject = new EditorProject();
            }
        } else {
            this.activeProject = new EditorProject();
        }
    }

    public static synchronized ProjectRepository getInstance(Context context) {
        if (instance == null) {
            instance = new ProjectRepository(context);
        }
        return instance;
    }

    public EditorProject getActiveProject() {
        return activeProject;
    }

    public void setActiveProject(EditorProject project) {
        undoStack.clear();
        redoStack.clear();
        this.activeProject = project.deepCopy();
        autoSaveActive();
    }

    public EditorProject createNewProject(String title) {
        EditorProject p = new EditorProject();
        p.title = title;
        setActiveProject(p);
        return p;
    }

    public void pushUndoSnapshot() {
        if (undoStack.size() >= 25) {
            undoStack.remove(0);
        }
        undoStack.push(activeProject.deepCopy());
        redoStack.clear();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public EditorProject undo() {
        if (undoStack.isEmpty()) return activeProject;
        redoStack.push(activeProject.deepCopy());
        activeProject = undoStack.pop();
        autoSaveActive();
        return activeProject;
    }

    public EditorProject redo() {
        if (redoStack.isEmpty()) return activeProject;
        undoStack.push(activeProject.deepCopy());
        activeProject = redoStack.pop();
        autoSaveActive();
        return activeProject;
    }

    public void autoSaveActive() {
        activeProject.updatedAtMillis = System.currentTimeMillis();
        try {
            prefs.edit().putString(KEY_ACTIVE_PROJECT, encodeProject(activeProject).toString()).apply();
            saveProjectToList(activeProject);
        } catch (Exception ignored) {
        }
    }

    public void saveProjectToList(EditorProject project) {
        List<EditorProject> all = loadAllProjects();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(project.id)) {
                all.set(i, project.deepCopy());
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            all.add(0, project.deepCopy());
        }
        persistProjectList(all);
    }

    public void renameProject(String id, String newTitle) {
        List<EditorProject> all = loadAllProjects();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(id)) {
                all.get(i).title = newTitle;
                break;
            }
        }
        if (activeProject.id.equals(id)) {
            activeProject.title = newTitle;
            try {
                prefs.edit().putString(KEY_ACTIVE_PROJECT, encodeProject(activeProject).toString()).apply();
            } catch (Exception ignored) {
            }
        }
        persistProjectList(all);
    }

    public void deleteProject(String id) {
        List<EditorProject> all = loadAllProjects();
        for (int i = all.size() - 1; i >= 0; i--) {
            if (all.get(i).id.equals(id)) {
                all.remove(i);
            }
        }
        persistProjectList(all);
    }

    public List<EditorProject> loadAllProjects() {
        List<EditorProject> list = new ArrayList<EditorProject>();
        String raw = prefs.getString(KEY_PROJECTS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                list.add(decodeProject(arr.getJSONObject(i)));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public void addExportHistory(String entry) {
        List<String> history = getExportHistory();
        history.add(0, entry);
        JSONArray arr = new JSONArray();
        for (int i = 0; i < Math.min(history.size(), 30); i++) {
            arr.put(history.get(i));
        }
        prefs.edit().putString(KEY_EXPORT_HISTORY, arr.toString()).apply();
    }

    public List<String> getExportHistory() {
        List<String> list = new ArrayList<String>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_EXPORT_HISTORY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                list.add(arr.getString(i));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private void persistProjectList(List<EditorProject> list) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < list.size(); i++) {
            try {
                arr.put(encodeProject(list.get(i)));
            } catch (Exception ignored) {
            }
        }
        prefs.edit().putString(KEY_PROJECTS, arr.toString()).apply();
    }

    private JSONObject encodeProject(EditorProject p) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", p.id);
        o.put("title", p.title);
        o.put("bgmUri", p.bgmUriString);
        o.put("bgmName", p.bgmName);
        o.put("bgmVol", p.bgmVolume);
        o.put("vidVol", p.videoVolume);
        o.put("voicePath", p.voiceoverPath);
        o.put("voiceVol", p.voiceoverVolume);
        o.put("fadeIn", p.audioFadeIn);
        o.put("fadeOut", p.audioFadeOut);
        o.put("nr", p.noiseReduction);
        o.put("extract", p.extractAudioOnly);
        o.put("filter", p.filterPreset);
        o.put("trans", p.transitionPreset);
        o.put("bright", p.brightness);
        o.put("contrast", p.contrast);
        o.put("sat", p.saturation);
        o.put("res", p.targetResolution);
        o.put("updated", p.updatedAtMillis);

        JSONArray clips = new JSONArray();
        for (int i = 0; i < p.clips.size(); i++) {
            VideoClipItem c = p.clips.get(i);
            JSONObject co = new JSONObject();
            co.put("id", c.id);
            co.put("uri", c.uriString);
            co.put("name", c.displayName);
            co.put("dur", c.durationMs);
            co.put("start", c.trimStartMs);
            co.put("end", c.trimEndMs);
            co.put("speed", c.speed);
            co.put("vol", c.volume);
            co.put("muted", c.muted);
            co.put("rot", c.rotationDegrees);
            co.put("fh", c.flipHorizontal);
            co.put("fv", c.flipVertical);
            co.put("rev", c.reverseFlag);
            co.put("crop", c.cropRatio);
            clips.put(co);
        }
        o.put("clips", clips);

        JSONArray texts = new JSONArray();
        for (int i = 0; i < p.textLayers.size(); i++) {
            TextLayerItem t = p.textLayers.get(i);
            JSONObject to = new JSONObject();
            to.put("id", t.id);
            to.put("text", t.text);
            to.put("fontKey", t.fontKey);
            to.put("cPath", t.customFontPath);
            to.put("style", t.fontStyle);
            to.put("size", t.fontSizePx);
            to.put("color", t.textColor);
            to.put("grad", t.useGradient);
            to.put("gEnd", t.gradientEndColor);
            to.put("bg", t.backgroundColor);
            to.put("stroke", t.strokeColor);
            to.put("sw", t.strokeWidth);
            to.put("shadow", t.shadowEnabled);
            to.put("ls", t.letterSpacing);
            to.put("lsm", t.lineSpacingMultiplier);
            to.put("align", t.alignment);
            to.put("op", t.opacity);
            to.put("rot", t.rotationDegrees);
            to.put("xf", t.xFraction);
            to.put("yf", t.yFraction);
            to.put("s", t.startMs);
            to.put("e", t.endMs);
            to.put("in", t.entranceAnim);
            to.put("out", t.exitAnim);
            to.put("loop", t.loopAnim);
            to.put("adur", t.animDurationMs);
            to.put("adel", t.animDelayMs);
            to.put("aspd", t.animSpeed);
            texts.put(to);
        }
        o.put("texts", texts);

        JSONArray imgs = new JSONArray();
        for (int i = 0; i < p.imageLayers.size(); i++) {
            ImageLayerItem m = p.imageLayers.get(i);
            JSONObject mo = new JSONObject();
            mo.put("id", m.id);
            mo.put("uri", m.uriString);
            mo.put("emoji", m.stickerEmoji);
            mo.put("sticker", m.isSticker);
            mo.put("cat", m.category);
            mo.put("op", m.opacity);
            mo.put("sc", m.scale);
            mo.put("rot", m.rotationDegrees);
            mo.put("xf", m.xFraction);
            mo.put("yf", m.yFraction);
            mo.put("s", m.startMs);
            mo.put("e", m.endMs);
            mo.put("flt", m.filterPreset);
            mo.put("loop", m.loopAnim);
            imgs.put(mo);
        }
        o.put("images", imgs);
        return o;
    }

    private EditorProject decodeProject(JSONObject o) {
        EditorProject p = new EditorProject();
        p.id = o.optString("id", p.id);
        p.title = o.optString("title", "Angkor Project");
        p.bgmUriString = o.optString("bgmUri", "");
        p.bgmName = o.optString("bgmName", "");
        p.bgmVolume = (float) o.optDouble("bgmVol", 0.7);
        p.videoVolume = (float) o.optDouble("vidVol", 1.0);
        p.voiceoverPath = o.optString("voicePath", "");
        p.voiceoverVolume = (float) o.optDouble("voiceVol", 1.0);
        p.audioFadeIn = o.optBoolean("fadeIn", false);
        p.audioFadeOut = o.optBoolean("fadeOut", false);
        p.noiseReduction = o.optBoolean("nr", false);
        p.extractAudioOnly = o.optBoolean("extract", false);
        p.filterPreset = o.optString("filter", "NORMAL");
        p.transitionPreset = o.optString("trans", "CROSSFADE");
        p.brightness = (float) o.optDouble("bright", 0.0);
        p.contrast = (float) o.optDouble("contrast", 1.0);
        p.saturation = (float) o.optDouble("sat", 1.0);
        p.targetResolution = o.optString("res", "1080p");
        p.updatedAtMillis = o.optLong("updated", System.currentTimeMillis());

        JSONArray clips = o.optJSONArray("clips");
        if (clips != null) {
            for (int i = 0; i < clips.length(); i++) {
                JSONObject co = clips.optJSONObject(i);
                if (co == null) continue;
                VideoClipItem c = new VideoClipItem(
                        co.optString("uri", ""),
                        co.optString("name", "Clip"),
                        co.optLong("dur", 5000L)
                );
                c.id = co.optString("id", c.id);
                c.trimStartMs = co.optLong("start", 0L);
                c.trimEndMs = co.optLong("end", c.durationMs);
                c.speed = (float) co.optDouble("speed", 1.0);
                c.volume = (float) co.optDouble("vol", 1.0);
                c.muted = co.optBoolean("muted", false);
                c.rotationDegrees = co.optInt("rot", 0);
                c.flipHorizontal = co.optBoolean("fh", false);
                c.flipVertical = co.optBoolean("fv", false);
                c.reverseFlag = co.optBoolean("rev", false);
                c.cropRatio = co.optString("crop", "ORIGINAL");
                p.clips.add(c);
            }
        }

        JSONArray texts = o.optJSONArray("texts");
        if (texts != null) {
            for (int i = 0; i < texts.length(); i++) {
                JSONObject to = texts.optJSONObject(i);
                if (to == null) continue;
                TextLayerItem t = new TextLayerItem(to.optString("text", ""));
                t.id = to.optString("id", t.id);
                t.fontKey = to.optString("fontKey", "kantumruy");
                t.customFontPath = to.optString("cPath", "");
                t.fontStyle = to.optString("style", "BOLD");
                t.fontSizePx = (float) to.optDouble("size", 32.0);
                t.textColor = to.optInt("color", 0xFFFFFFFF);
                t.useGradient = to.optBoolean("grad", false);
                t.gradientEndColor = to.optInt("gEnd", 0xFFFF304F);
                t.backgroundColor = to.optInt("bg", 0x00000000);
                t.strokeColor = to.optInt("stroke", 0xFF08090D);
                t.strokeWidth = (float) to.optDouble("sw", 3.0);
                t.shadowEnabled = to.optBoolean("shadow", true);
                t.letterSpacing = (float) to.optDouble("ls", 0.0);
                t.lineSpacingMultiplier = (float) to.optDouble("lsm", 1.2);
                t.alignment = to.optInt("align", 1);
                t.opacity = (float) to.optDouble("op", 1.0);
                t.rotationDegrees = (float) to.optDouble("rot", 0.0);
                t.xFraction = (float) to.optDouble("xf", 0.5);
                t.yFraction = (float) to.optDouble("yf", 0.78);
                t.startMs = to.optLong("s", 0L);
                t.endMs = to.optLong("e", 5000L);
                t.entranceAnim = to.optString("in", "FADE_IN");
                t.exitAnim = to.optString("out", "FADE_OUT");
                t.loopAnim = to.optString("loop", "NONE");
                t.animDurationMs = to.optLong("adur", 700L);
                t.animDelayMs = to.optLong("adel", 0L);
                t.animSpeed = (float) to.optDouble("aspd", 1.0);
                p.textLayers.add(t);
            }
        }

        JSONArray imgs = o.optJSONArray("images");
        if (imgs != null) {
            for (int i = 0; i < imgs.length(); i++) {
                JSONObject mo = imgs.optJSONObject(i);
                if (mo == null) continue;
                ImageLayerItem m = new ImageLayerItem(
                        mo.optString("uri", ""),
                        mo.optString("emoji", ""),
                        mo.optBoolean("sticker", false),
                        mo.optString("cat", "IMAGE")
                );
                m.id = mo.optString("id", m.id);
                m.opacity = (float) mo.optDouble("op", 1.0);
                m.scale = (float) mo.optDouble("sc", 1.0);
                m.rotationDegrees = (float) mo.optDouble("rot", 0.0);
                m.xFraction = (float) mo.optDouble("xf", 0.5);
                m.yFraction = (float) mo.optDouble("yf", 0.35);
                m.startMs = mo.optLong("s", 0L);
                m.endMs = mo.optLong("e", 5000L);
                m.filterPreset = mo.optString("flt", "NORMAL");
                m.loopAnim = mo.optString("loop", "NONE");
                p.imageLayers.add(m);
            }
        }
        return p;
    }
}
