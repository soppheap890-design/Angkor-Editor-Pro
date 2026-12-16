package com.angkor.editor.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.angkor.editor.model.EditorProject;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ProjectRepository {
    private static final String PREFS_NAME = "angkor_editor_prefs";
    private static final String KEY_PROJECTS = "recent_projects_json";
    private static final String KEY_DEFAULT_RES = "setting_default_res";
    private static final String KEY_DEFAULT_FPS = "setting_default_fps";
    private static final String KEY_AUTO_SAVE = "setting_auto_save";
    private static final String KEY_HW_ACCEL = "setting_hw_accel";
    private static final String KEY_TIMELINE_THUMBS = "setting_timeline_thumbs";
    private static final String KEY_HAPTICS = "setting_haptics";

    private static ProjectRepository instance;
    private EditorProject activeProject;
    private final List<EditorProject> recentProjects;

    private ProjectRepository() {
        this.recentProjects = new ArrayList<EditorProject>();
        this.activeProject = new EditorProject();
    }

    public static synchronized ProjectRepository getInstance() {
        if (instance == null) {
            instance = new ProjectRepository();
        }
        return instance;
    }

    public EditorProject getActiveProject() {
        if (activeProject == null) {
            activeProject = new EditorProject();
        }
        return activeProject;
    }

    public void setActiveProject(EditorProject project) {
        this.activeProject = project != null ? project : new EditorProject();
    }

    public EditorProject createNewProject(Context context, String title) {
        EditorProject project = new EditorProject();
        project.title = title;
        project.exportResolution = getDefaultResolution(context);
        project.exportFps = getDefaultFps(context);
        this.activeProject = project;
        return project;
    }

    public void loadRecentProjects(Context context) {
        recentProjects.clear();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_PROJECTS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    recentProjects.add(EditorProject.fromJson(obj));
                }
            }
        } catch (Exception ignored) {
        }
    }

    public List<EditorProject> getRecentProjects(Context context) {
        if (recentProjects.isEmpty()) {
            loadRecentProjects(context);
        }
        return new ArrayList<EditorProject>(recentProjects);
    }

    public void saveActiveProject(Context context) {
        if (activeProject == null || activeProject.clips.isEmpty()) {
            return;
        }
        activeProject.updatedAtMs = System.currentTimeMillis();
        loadRecentProjects(context);

        int existingIndex = -1;
        for (int i = 0; i < recentProjects.size(); i++) {
            if (recentProjects.get(i).id.equals(activeProject.id)) {
                existingIndex = i;
                break;
            }
        }
        if (existingIndex >= 0) {
            recentProjects.remove(existingIndex);
        }
        recentProjects.add(0, activeProject);
        while (recentProjects.size() > 15) {
            recentProjects.remove(recentProjects.size() - 1);
        }
        persistList(context);
    }

    public void deleteProject(Context context, String projectId) {
        loadRecentProjects(context);
        for (int i = recentProjects.size() - 1; i >= 0; i--) {
            if (recentProjects.get(i).id.equals(projectId)) {
                recentProjects.remove(i);
            }
        }
        persistList(context);
    }

    private void persistList(Context context) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < recentProjects.size(); i++) {
            try {
                arr.put(recentProjects.get(i).toJson());
            } catch (Exception ignored) {
            }
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_PROJECTS, arr.toString()).apply();
    }

    public int getDefaultResolution(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_DEFAULT_RES, 1080);
    }

    public void setDefaultResolution(Context context, int res) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putInt(KEY_DEFAULT_RES, res).apply();
    }

    public int getDefaultFps(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_DEFAULT_FPS, 30);
    }

    public void setDefaultFps(Context context, int fps) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putInt(KEY_DEFAULT_FPS, fps).apply();
    }

    public boolean isAutoSaveEnabled(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_SAVE, true);
    }

    public void setAutoSaveEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_AUTO_SAVE, enabled).apply();
    }

    public boolean isHardwareAccelEnabled(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_HW_ACCEL, true);
    }

    public void setHardwareAccelEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_HW_ACCEL, enabled).apply();
    }

    public boolean isTimelineThumbnailsEnabled(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_TIMELINE_THUMBS, true);
    }

    public void setTimelineThumbnailsEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_TIMELINE_THUMBS, enabled).apply();
    }

    public boolean isHapticsEnabled(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_HAPTICS, true);
    }

    public void setHapticsEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_HAPTICS, enabled).apply();
    }
}
