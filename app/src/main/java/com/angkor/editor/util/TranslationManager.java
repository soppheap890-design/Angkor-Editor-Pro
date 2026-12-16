package com.angkor.editor.util;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

public class TranslationManager {

    public static final String LANG_KHMER = "km";
    public static final String LANG_ENGLISH = "en";
    private static final String PREFS_NAME = "angkor_editor_prefs";
    private static final String KEY_LANGUAGE = "selected_language";

    private static TranslationManager instance;
    private final SharedPreferences prefs;
    private String currentLanguage;
    private final Map<String, String> kmMap = new HashMap<String, String>();
    private final Map<String, String> enMap = new HashMap<String, String>();

    private TranslationManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.currentLanguage = prefs.getString(KEY_LANGUAGE, LANG_KHMER);
        initTranslations();
    }

    public static synchronized TranslationManager getInstance(Context context) {
        if (instance == null) {
            instance = new TranslationManager(context);
        }
        return instance;
    }

    public String getLanguage() {
        return currentLanguage;
    }

    public boolean isKhmer() {
        return LANG_KHMER.equals(currentLanguage);
    }

    public void setLanguage(String langCode) {
        if (LANG_ENGLISH.equals(langCode)) {
            this.currentLanguage = LANG_ENGLISH;
        } else {
            this.currentLanguage = LANG_KHMER;
        }
        prefs.edit().putString(KEY_LANGUAGE, this.currentLanguage).apply();
    }

    public String get(String key) {
        Map<String, String> active = isKhmer() ? kmMap : enMap;
        String value = active.get(key);
        if (value == null) {
            value = enMap.get(key);
        }
        return value != null ? value : key;
    }

    private void put(String key, String km, String en) {
        kmMap.put(key, km);
        enMap.put(key, en);
    }

    private void initTranslations() {
        put("app_name", "Angkor Editor", "Angkor Editor");
        put("splash_tagline", "កម្មវិធីកាត់តវីដេអូ AI កម្រិតខ្ពស់", "AI-Powered Pro Video Editor");
        put("nav_home", "ទំព័រដើម", "Home");
        put("nav_ai", "AI Editor", "AI Editor");
        put("nav_projects", "គម្រោង", "Projects");
        put("nav_stickers", "ស្ទីកឃ័រ", "Stickers");
        put("nav_settings", "ការកំណត់", "Settings");

        put("home_title", "ទំព័រដើម", "Home Dashboard");
        put("new_project", "គម្រោងថ្មី", "New Project");
        put("recent_projects", "គម្រោងថ្មីៗ", "Recent Projects");
        put("ai_editor", "AI Editor", "AI Editor");
        put("video_editor", "កាត់តវីដេអូ", "Video Editor");
        put("import_video", "នាំចូលវីដេអូ", "Import Video");
        put("photo_import", "នាំចូលរូបភាព", "Photo Import");
        put("audio_editor", "កាត់តសំឡេង", "Audio Editor");
        put("text_editor", "កែសម្រួលអក្សរ", "Text Editor");
        put("sticker_studio", "ស្ទូឌីយោស្ទីកឃ័រ", "Sticker Studio");
        put("export_history", "ប្រវត្តិការរក្សាទុក", "Export History");
        put("export_video", "រក្សាទុកវីដេអូ", "Export Video");
        put("settings", "ការកំណត់", "Settings");

        put("trim", "កាត់ប្រវែង", "Trim");
        put("split", "បំបែកវីដេអូ", "Split");
        put("merge", "បញ្ចូលវីដេអូ", "Merge");
        put("crop", "កាត់ប្លង់", "Crop");
        put("rotate", "បង្វិល", "Rotate");
        put("flip", "ត្រឡប់", "Flip");
        put("speed", "ល្បឿន", "Speed");
        put("reverse", "ត្រឡប់ក្រោយ", "Reverse");
        put("volume", "សំឡេង", "Volume");
        put("mute", "បិទសំឡេង", "Mute");
        put("transitions", "ផ្លាស់ប្តូរឈុត", "Transitions");
        put("brightness", "ពន្លឺ", "Brightness");
        put("contrast", "កម្រិតពណ៌", "Contrast");
        put("saturation", "ភាពឆ្អែត", "Saturation");
        put("undo", "ត្រឡប់ក្រោយ", "Undo");
        put("redo", "ធ្វើឡើងវិញ", "Redo");
        put("play", "ចាក់", "Play");
        put("pause", "ផ្អាក", "Pause");

        put("font_library", "បណ្ណាល័យពុម្ពអក្សរ", "Font Library");
        put("import_font", "នាំចូលពុម្ពអក្សរ (.TTF/.OTF)", "Import Font (.TTF/.OTF)");
        put("add_text", "បន្ថែមអក្សរ", "Add Text");
        put("image_editor", "កែសម្រួលរូបភាព", "Image Editor");
        put("bg_remover", "លុបផ្ទៃខាងក្រោយ AI", "AI Background Remover");
        put("speech_to_text", "បម្លែងសំឡេងទៅអក្សរ", "AI Speech to Text");
        put("text_to_speech", "បម្លែងអក្សរទៅសំឡេង", "AI Text to Speech");
        put("ai_auto_gen", "បង្កើតវីដេអូដោយ AI", "AI Auto Generation");

        put("export_settings", "ការកំណត់រក្សាទុកវីដេអូ", "Export Settings");
        put("start_export", "រក្សាទុក MP4 ទៅ Gallery", "Export MP4 to Gallery");
        put("cancel_export", "បោះបង់ការរក្សាទុក", "Cancel Export");
        put("export_success", "រក្សាទុកវីដេអូជោគជ័យ!", "Export saved to Gallery!");
        put("export_failed", "ការរក្សាទុកបរាជ័យ៖ ", "Export failed: ");
        put("no_clips", "សូមនាំចូលវីដេអូយ៉ាងហោចណាស់ ១ ឈុត។", "Please import at least one video clip.");
        put("unsupported_4k_120", "ឧបករណ៍មិនគាំទ្រកម្រិត 4K 120 FPS ទេ។", "This device encoder does not support 4K 120 FPS.");

        put("google_account", "គណនី Google", "Google Account");
        put("sign_in_google", "ចូលដោយប្រើ Google", "Sign in with Google");
        put("sign_out", "ចាកចេញ", "Sign Out");
        put("about_me", "អំពីអ្នកអភិវឌ្ឍន៍", "About Developer");
        put("language_label", "ភាសា / Language", "Language / ភាសា");
        put("khmer_option", "ភាសាខ្មែរ 🇰🇭", "ភាសាខ្មែរ 🇰🇭");
        put("english_option", "English 🇬🇧", "English 🇬🇧");
        put("clear_cache", "សម្អាតឃ្លាំងសម្ងាត់ (Cache)", "Clear Cache");
        put("cache_cleared", "បានសម្អាត Cache រួចរាល់", "Cache cleared");
        put("save", "រក្សាទុក", "Save");
        put("delete", "លុប", "Delete");
        put("rename", "ប្តូរឈ្មោះ", "Rename");
        put("cancel", "បោះបង់", "Cancel");
        put("ok", "យល់ព្រម", "OK");
    }
}
