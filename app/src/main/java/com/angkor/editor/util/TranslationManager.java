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
        put("app_name", "ANGKOR EDITOR", "ANGKOR EDITOR");
        put("splash_tagline", "កាត់តវីដេអូងាយស្រួល និងកម្រិតខ្ពស់", "Easy & Premium Video Studio");
        put("nav_home", "ទំព័រដើម", "Home");
        put("nav_projects", "គម្រោង", "Projects");
        put("nav_ai", "ឧបករណ៍ AI", "AI Tools");
        put("nav_settings", "ការកំណត់", "Settings");

        put("home_title", "ទំព័រដើម", "Home");
        put("new_project", "+ គម្រោងថ្មី", "+ New Project");
        put("ai_auto_edit", "AI កាត់តស្វ័យប្រវត្តិ", "AI Auto Edit");
        put("recent_projects", "គម្រោងថ្មីៗ", "Recent Projects");
        put("ai_editor", "ឧបករណ៍ AI", "AI Tools");
        put("video_editor", "កាត់តវីដេអូ", "Video Editor");
        put("import_video", "នាំចូលវីដេអូ", "Import Video");
        put("import_image", "នាំចូលរូបភាព", "Import Image");
        put("photo_import", "នាំចូលរូបភាព", "Import Image");
        put("media_panel", "បណ្ណាល័យមេឌៀ", "Media Panel");
        put("videos_tab", "វីដេអូ", "Videos");
        put("photos_tab", "រូបភាព", "Photos");
        put("audio_tab", "សំឡេង", "Audio");
        put("audio_editor", "សំឡេង", "Audio");
        put("text_editor", "អក្សរ", "Text Editor");
        put("sticker_panel", "ស្ទីកឃ័រ", "Sticker Panel");
        put("sticker_studio", "ស្ទីកឃ័រ", "Sticker Panel");
        put("export_history", "ប្រវត្តិរក្សាទុក", "Export History");
        put("export_video", "រក្សាទុកវីដេអូ", "Export");
        put("settings", "ការកំណត់", "Settings");

        put("add_video", "+ វីដេអូ", "+ Video");
        put("add_audio", "+ សំឡេង", "+ Audio");
        put("add_text", "+ អក្សរ", "+ Text");
        put("add_sticker", "+ ស្ទីកឃ័រ", "+ Sticker");

        put("trim", "កាត់ប្រវែង", "Trim");
        put("split", "បំបែក", "Split");
        put("delete", "លុប", "Delete");
        put("crop", "កាត់ប្លង់", "Crop");
        put("rotate", "បង្វិល", "Rotate");
        put("flip", "ត្រឡប់", "Flip");
        put("speed", "ល្បឿន", "Speed");
        put("volume", "សំឡេង", "Volume");
        put("mute", "បិទសំឡេង", "Mute");
        put("filter", "តម្រងពណ៌", "Filter");
        put("transitions", "ផ្លាស់ប្តូរឈុត", "Transition");
        put("brightness", "ពន្លឺ", "Brightness");
        put("contrast", "កម្រិតពណ៌", "Contrast");
        put("saturation", "ភាពឆ្អែត", "Saturation");
        put("undo", "ត្រឡប់ក្រោយ", "Undo");
        put("redo", "ធ្វើឡើងវិញ", "Redo");
        put("play", "ចាក់", "Play");
        put("pause", "ផ្អាក", "Pause");
        put("fullscreen", "ពេញអេក្រង់", "Fullscreen");

        put("font_library", "បណ្ណាល័យពុម្ពអក្សរ", "Font Library");
        put("import_font", "នាំចូលពុម្ពអក្សរ (.TTF/.OTF)", "Import Custom Font");
        put("image_editor", "កែសម្រួលរូបភាព", "Image Editor");
        put("ai_auto_gen", "AI បង្កើតវីដេអូស្វ័យប្រវត្តិ", "AI Auto Generation");
        put("ai_auto_captions", "AI បង្កើតចំណងជើងស្វ័យប្រវត្តិ", "AI Auto Captions");
        put("bg_remover", "AI លុបផ្ទៃខាងក្រោយ", "AI Background Remover");
        put("ai_video_enhance", "AI កែលម្អគុណភាពវីដេអូ", "AI Video Enhancement");
        put("speech_to_text", "AI បម្លែងសំឡេងទៅអក្សរ", "AI Speech-to-Text");
        put("text_to_speech", "AI បម្លែងអក្សរទៅសំឡេង", "AI Text-to-Speech");

        put("export_settings", "រក្សាទុកវីដេអូ MP4", "Export MP4");
        put("resolution_label", "កម្រិតច្បាស់ (Resolution)", "Resolution");
        put("fps_label", "អត្រាស៊ុម (FPS)", "FPS");
        put("quality_label", "គុណភាព (Quality)", "Quality");
        put("bitrate_label", "អត្រាប៊ីត (Bitrate)", "Bitrate");
        put("start_export", "រក្សាទុក MP4", "Export MP4");
        put("cancel_export", "បោះបង់", "Cancel");
        put("export_success", "រក្សាទុកវីដេអូជោគជ័យ!", "Export saved to Gallery!");
        put("export_failed", "ការរក្សាទុកបរាជ័យ៖ ", "Export failed: ");
        put("no_clips", "សូមនាំចូលវីដេអូយ៉ាងហោចណាស់ ១ ឈុត។", "Please import at least one video clip.");
        put("unsupported_4k_120", "ឧបករណ៍មិនគាំទ្រកម្រិត 4K 120 FPS ទេ។", "This device encoder does not support 4K 120 FPS.");

        put("google_account", "គណនី Google", "Google Account");
        put("sign_in_google", "ចូលដោយប្រើ Google", "Sign in with Google");
        put("sign_out", "ចាកចេញ", "Sign Out");
        put("about_me", "អំពីខ្ញុំ (PHEAP CG)", "About Me (PHEAP CG)");
        put("language_label", "ភាសា / Language", "Language");
        put("khmer_option", "ភាសាខ្មែរ 🇰🇭", "ភាសាខ្មែរ 🇰🇭");
        put("english_option", "English 🇬🇧", "English 🇬🇧");
        put("auto_save_label", "រក្សាទុកស្វ័យប្រវត្តិ (Auto Save)", "Auto Save Projects");
        put("clear_cache", "សម្អាត Cache", "Clear Cache");
        put("cache_cleared", "បានសម្អាត Cache រួចរាល់", "Cache cleared");
        put("save", "រក្សាទុក", "Save");
        put("rename", "ប្តូរឈ្មោះ", "Rename");
        put("cancel", "បោះបង់", "Cancel");
        put("ok", "យល់ព្រម", "OK");
    }
}
