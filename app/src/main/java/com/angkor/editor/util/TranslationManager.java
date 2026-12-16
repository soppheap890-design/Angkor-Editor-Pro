package com.angkor.editor.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.example.R;

import java.util.HashMap;
import java.util.Map;

public class TranslationManager {

    public static final String LANG_KHMER = "km";
    public static final String LANG_ENGLISH = "en";

    private static final String PREFS_NAME = "angkor_language_prefs";
    private static final String KEY_LANGUAGE = "selected_language";

    private static final Map<String, String> KM = new HashMap<String, String>();
    private static final Map<String, String> EN = new HashMap<String, String>();

    static {
        // Brand & Splash
        put("app_title", "Angkor Editor", "Angkor Editor");
        put("studio_subtitle", "ស្ទូឌីយោកាត់តភាពយន្ត", "CINEMA STUDIO");
        put("splash_loading", "កំពុងរៀបចំប្រព័ន្ធកាត់តវីដេអូ...", "Initializing Media Engine...");

        // Home Page
        put("home_badge", "PRO STUDIO • MP4 60FPS", "PRO STUDIO • MP4 60FPS");
        put("home_hero_title", "បង្កើតវីដេអូកម្រិតភាពយន្ត", "Create Cinema Magic");
        put("home_hero_subtitle", "នាំចូលវីដេអូដើម្បីកាត់ប្រវែង បញ្ចូលគ្នា លាយសំឡេង បន្ថែមអក្សរ និងរក្សាទុកកម្រិត 1080p 60fps។", "Import videos to trim, merge, mix audio, add neon text & export in 1080p 60fps.");
        put("btn_import_video", "នាំចូលវីដេអូ", "Import Video");
        put("btn_merge_videos", "បញ្ចូលវីដេអូ", "Merge Clips");
        put("btn_create_intro", "បង្កើតផ្ទាំងចំណងជើង", "New Title Clip");
        put("section_quick_tools", "ឧបករណ៍កាត់ត", "Studio Tools");
        put("section_recent_projects", "គម្រោងថ្មីៗ", "Recent Projects");
        put("empty_projects_title", "មិនទាន់មានគម្រោងនៅឡើយទេ", "No Projects Yet");
        put("empty_projects_desc", "នាំចូលវីដេអូពីវិចិត្រសាល ឬបង្កើតផ្ទាំងចំណងជើងថ្មីដើម្បីចាប់ផ្តើមកាត់ត។", "Import a video from your Gallery or create a blank title canvas to start editing.");

        put("tool_trim", "កាត់ប្រវែង", "Trim & Cut");
        put("tool_trim_sub", "កាត់ និងបំបែក", "Cut & Split");
        put("tool_audio", "សំឡេង", "Audio Studio");
        put("tool_audio_sub", "ភ្លេង និងសំឡេង", "Music & Voice");
        put("tool_effects", "បែបផែន", "Text & FX");
        put("tool_effects_sub", "អក្សរ និងតម្រង", "Fonts & Filters");
        put("tool_speed", "ល្បឿន និងទំហំ", "Speed & Crop");
        put("tool_speed_sub", "0.25x - 3.0x", "0.25x - 3.0x");

        // Dialogs on Home
        put("dlg_delete_title", "លុបគម្រោង", "Delete Project");
        put("dlg_delete_msg", "តើអ្នកចង់លុបគម្រោង \"%s\" ចេញពីបញ្ជីថ្មីៗមែនទេ?", "Remove \"%s\" from recent projects?");
        put("btn_delete", "លុប", "Delete");
        put("btn_cancel", "បោះបង់", "Cancel");
        put("dlg_title_clip_title", "បង្កើតផ្ទាំងចំណងជើងវីដេអូ", "Create Title Intro Clip");
        put("dlg_title_clip_msg", "បង្កើតផ្ទាំងចំណងជើងកម្រិត HD រយៈពេល ៤ វិនាទី ដែលអាចកាត់ត បន្ថែមភ្លេង និងរក្សាទុកជា MP4។", "Generates a 4-second HD Angkor title card clip you can edit, trim, add music to, and export as MP4.");
        put("dlg_title_clip_hint", "បញ្ចូលអក្សរចំណងជើង (ឧ. ANGKOR VLOG)", "Enter title card text (e.g. ANGKOR VLOG)");
        put("btn_create_edit", "បង្កើត និងកាត់ត", "Create & Edit");
        put("err_title_clip", "មិនអាចបង្កើតផ្ទាំងចំណងជើងបានទេ", "Could not create title clip");
        put("clips_unit", "ឈុត", "clips");

        // Video Editor Page
        put("editor_title_prefix", "កាត់តវីដេអូ", "Angkor Cut");
        put("editor_export", "រក្សាទុកវីដេអូ", "Export");
        put("editor_audio", "សំឡេង", "Audio");
        put("editor_effects", "បែបផែន", "Effects");
        put("editor_add_clip", "បន្ថែមឈុត", "Add Clip");
        put("editor_trim", "កាត់ប្រវែង", "Trim");
        put("editor_split", "បំបែកវីដេអូ", "Split");
        put("editor_merge", "បញ្ចូលវីដេអូ", "Merge");
        put("editor_crop", "ទំហំ/បង្វិល", "Crop/Rot");
        put("editor_speed", "ល្បឿន", "Speed");
        put("editor_volume", "សំឡេង", "Volume");
        put("editor_clip_badge", "ឈុត %d/%d • %dp", "Clip %d/%d • %dp");

        put("trim_header", "កាត់ប្រវែងឈុតសកម្ម", "Trim Active Clip");
        put("trim_start", "ចំណុចចាប់ផ្តើម", "Start Point");
        put("trim_end", "ចំណុចបញ្ចប់", "End Point");
        put("crop_header", "កាត់ទំហំ និងបង្វិល", "Crop Aspect & Rotate");
        put("rotate_btn", "បង្វិល %d°", "Rotate %d°");
        put("speed_header", "ល្បឿនចាក់វីដេអូ", "Playback Speed");
        put("volume_header", "កម្រិតសំឡេង និងបិទសំឡេង", "Clip Volume & Mute");
        put("clips_header", "លំដាប់ឈុត (បញ្ចូលវីដេអូ)", "Sequence Clips (Merge Order)");
        put("btn_earlier", "ទៅមុន", "Earlier");
        put("btn_later", "ទៅក្រោយ", "Later");
        put("msg_added_clips", "បានបន្ថែមឈុតចំនួន %d ទៅក្នុងបញ្ជីបញ្ចូលគ្នា", "Added %d clip(s) to merge timeline");
        put("msg_clip_too_short", "ឈុតវីដេអូខ្លីពេក មិនអាចបំបែកបានទេ", "Clip too short to split");
        put("msg_split_done", "បានបំបែកវីដេអូជា ២ ផ្នែករួចរាល់", "Split clip into 2 segments");
        put("msg_keep_one_clip", "គម្រោងត្រូវតែមានឈុតវីដេអូយ៉ាងតិច ១", "Project must keep at least 1 clip");
        put("timeline_add_audio", "+ បន្ថែមបទភ្លេង ឬសំឡេង", "+ Audio Track");
        put("timeline_overlays_count", "បែបផែនអក្សរ និងស្ទីកឃ័រ (%d)", "%d Text/FX Overlays");

        // Audio Studio Page
        put("audio_title", "សំឡេង", "Audio Studio");
        put("btn_apply", "អនុវត្ត", "Apply");
        put("audio_bg_music", "តន្ត្រីផ្ទៃខាងក្រោយ", "Background Music");
        put("audio_no_track", "មិនទាន់បានជ្រើសរើសបទភ្លេង", "No track selected");
        put("audio_custom_track", "បទភ្លេងផ្ទាល់ខ្លួន", "Custom Music Track");
        put("audio_extracted_track", "សំឡេងដែលបានទាញយក", "Extracted Audio Track");
        put("audio_pick_music", "ជ្រើសរើសបទភ្លេង", "Choose Music File");
        put("btn_clear", "សម្អាត", "Clear");
        put("audio_loop_music", "ចាក់តន្ត្រីឡើងវិញជាប់", "Loop Background Music");
        put("audio_music_volume", "កម្រិតសំឡេងតន្ត្រី", "Music Track Volume");
        put("audio_video_section", "សំឡេងវីដេអូ និងការទាញយក", "Video Audio & Extraction");
        put("audio_extract_hint", "ទាញយកសំឡេង M4A ច្បាស់ចេញពីវីដេអូ", "Extract clean M4A audio track from video");
        put("audio_extract_btn", "ទាញយកសំឡេងពីវីដេអូ", "Extract Audio from Video");
        put("audio_original_volume", "សំឡេងវីដេអូដើម", "Original Video Audio");
        put("audio_voiceover", "ថតសំឡេងបញ្ចូល", "Voice Recording");
        put("audio_no_voice", "មិនទាន់មានសំឡេងថតទេ", "No voiceover recorded");
        put("audio_voice_ready", "សំឡេងថតរួចរាល់ (%s)", "Voiceover ready (%s)");
        put("audio_record_start", "ថតសំឡេង", "Record Voice");
        put("audio_record_stop", "ឈប់ថត", "Stop Recording");
        put("audio_play", "ចាក់ស្តាប់", "Play");
        put("audio_voice_volume", "កម្រិតសំឡេងនិយាយ", "Voiceover Volume");
        put("msg_mic_required", "ត្រូវការសិទ្ធិប្រើមីក្រូហ្វូនដើម្បីថតសំឡេង", "Microphone permission is required for voice recording");
        put("msg_no_video_audio", "រកមិនឃើញឈុតវីដេអូដែលមានសំឡេងទេ", "No video clip with audio track found");
        put("msg_extracting_audio", "កំពុងទាញយកសំឡេងពីវីដេអូ...", "Extracting audio track...");
        put("msg_extract_done", "បានទាញយកសំឡេង និងរក្សាទុកក្នុង Music/Angkor Editor", "Audio extracted & saved to Music/Angkor Editor");
        put("msg_extract_ok_toast", "ទាញយកសំឡេងបានជោគជ័យ!", "Audio extracted successfully!");
        put("msg_extract_err", "ឈុតនេះគ្មានសំឡេង ឬមិនគាំទ្រទម្រង់នេះទេ", "Clip has no audio stream or unsupported codec");
        put("msg_recording_live", "កំពុងថតសំឡេងពីមីក្រូហ្វូន...", "Recording live microphone...");
        put("msg_mic_unavail", "មិនអាចបើកមីក្រូហ្វូនបានទេ៖ ", "Microphone unavailable: ");
        put("msg_record_first", "សូមថតសំឡេងជាមុនសិន", "Record a voiceover first");
        put("msg_voice_play_err", "មិនអាចចាក់សំឡេងថតបានទេ", "Unable to play voiceover");

        // Effects Page
        put("effects_title", "បែបផែន", "Text & Effects");
        put("btn_done", "រួចរាល់", "Done");
        put("fx_drag_hint", "អូសអក្សរ ឬស្ទីកឃ័រដើម្បីផ្លាស់ប្តូរទីតាំង", "Drag text or stickers to position");
        put("tab_text", "អក្សរ", "Text");
        put("tab_stickers", "ស្ទីកឃ័រ", "Stickers");
        put("tab_filters", "តម្រង", "Filters");
        put("tab_adjust", "កែពណ៌", "Adjust");
        put("fx_text_hint", "បញ្ចូលអក្សរលើវីដេអូ...", "Enter caption text...");
        put("fx_add", "បន្ថែម", "Add");
        put("fx_font_family", "ប្រភេទអក្សរ (Font)", "Font Family");
        put("fx_text_color", "ពណ៌អក្សរ", "Text Color");
        put("fx_text_pill", "ផ្ទៃខាងក្រោយកញ្ចក់", "Glass Backdrop Pill");
        put("fx_text_size", "ទំហំអក្សរ", "Text Size");
        put("fx_remove_text", "លុបអក្សរដែលបានជ្រើស", "Remove Selected Text");
        put("fx_stickers_header", "ស្ទីកឃ័រពិសេស", "Studio Sticker Pack");
        put("fx_sticker_scale", "ទំហំស្ទីកឃ័រ", "Selected Sticker Scale");
        put("fx_remove_sticker", "លុបស្ទីកឃ័រដែលបានជ្រើស", "Remove Selected Sticker");
        put("fx_filters_header", "តម្រងពណ៌ភាពយន្ត", "Cinema Color Filters");
        put("fx_transitions_header", "បែបផែនផ្លាស់ប្តូរឈុត", "Clip Transition Effect");
        put("fx_grading_header", "កែសម្រួលពណ៌វីដេអូ", "Color Grading");
        put("btn_reset", "កំណត់ឡើងវិញ", "Reset");
        put("adj_brightness", "ពន្លឺ (Brightness)", "Brightness");
        put("adj_contrast", "កម្រិតពណ៌ (Contrast)", "Contrast");
        put("adj_saturation", "ភាពឆ្អែតពណ៌ (Saturation)", "Saturation");
        put("adj_warmth", "ភាពកក់ក្តៅ (Warmth)", "Warmth / Temperature");
        put("msg_transition_cleared", "បានដកបែបផែនផ្លាស់ប្តូរចេញ", "Transition cleared");

        // Advanced Text Editor System
        put("fx_drag_pinch_hint", "អូសដើម្បីប្តូរទីតាំង • ខ្ទាស់ម្រាមដៃ ២ ដើម្បីពង្រីកបង្រួម", "Drag to move • Pinch 2 fingers to resize");
        put("txt_replay_anim", "ចាក់ឡើងវិញ", "Replay");
        put("txt_new_layer", "+ បន្ថែមស្រទាប់", "+ New Layer");
        put("txt_layers_label", "ស្រទាប់អក្សរ", "Text Layers");
        put("txt_tool_text", "អក្សរ", "Text");
        put("txt_tool_fonts", "ពុម្ពអក្សរ", "Fonts");
        put("txt_tool_style", "រចនាប័ទ្ម", "Style");
        put("txt_tool_anim", "ចលនា", "Animate");
        put("txt_tool_timeline", "ខ្សែពេលវេលា", "Timeline");
        put("txt_timeline_empty", "មិនទាន់មានស្រទាប់អក្សរទេ • ចុច + បន្ថែមស្រទាប់", "No text layers yet • Tap + New Layer");
        put("txt_timeline_hint", "អូសស្រទាប់ដើម្បីផ្លាស់ទី • អូសគែមដើម្បីកំណត់រយៈពេល", "Drag layer to move • Drag edges to trim duration");
        put("txt_start_time", "ចាប់ផ្តើម", "Start");
        put("txt_end_time", "បញ្ចប់", "End");
        put("txt_duration_fmt", "រយៈពេល៖ %s", "Duration: %s");

        // Font Styles & Custom Font Import
        put("txt_font_style_header", "រចនាប័ទ្មពុម្ពអក្សរ", "Font Style");
        put("fstyle_REGULAR", "ធម្មតា", "Regular");
        put("fstyle_THIN", "ស្តើង", "Thin");
        put("fstyle_LIGHT", "ស្រាល", "Light");
        put("fstyle_MEDIUM", "មធ្យម", "Medium");
        put("fstyle_SEMI_BOLD", "ដិតមធ្យម", "Semi Bold");
        put("fstyle_BOLD", "ដិត", "Bold");
        put("fstyle_EXTRA_BOLD", "ដិតខ្លាំង", "Extra Bold");
        put("fstyle_ITALIC", "ទ្រេត", "Italic");
        put("fstyle_BOLD_ITALIC", "ដិតទ្រេត", "Bold Italic");
        put("txt_import_font_btn", "នាំចូលពុម្ពអក្សរ (.TTF / .OTF)", "Import Font (.TTF / .OTF)");
        put("txt_my_fonts_header", "ពុម្ពអក្សររបស់ខ្ញុំ (My Fonts)", "My Fonts");
        put("txt_my_fonts_empty", "មិនទាន់មានពុម្ពអក្សរដែលបាននាំចូលទេ", "No imported custom fonts yet");
        put("txt_builtin_fonts_header", "ពុម្ពអក្សរក្នុងកម្មវិធី (ខ្មែរ & អង់គ្លេស)", "Studio Fonts (Khmer & English)");
        put("dlg_font_preview_title", "មើលពុម្ពអក្សរជាមុន", "Font Preview");
        put("dlg_font_preview_sample", "សួស្តីកម្ពុជា • អង្គរវត្ត\nANGKOR STUDIO 123", "ANGKOR STUDIO 123\nសួស្តីកម្ពុជា • អង្គរវត្ត");
        put("dlg_font_add_apply", "បញ្ចូលទៅ My Fonts និងប្រើ", "Add to My Fonts & Apply");
        put("msg_font_imported", "បានបញ្ចូលពុម្ពអក្សរ \"%s\" ទៅ My Fonts", "Added \"%s\" to My Fonts");
        put("msg_font_invalid", "ឯកសារមិនមែនជាពុម្ពអក្សរ .TTF ឬ .OTF ត្រឹមត្រូវទេ", "Invalid .TTF or .OTF font file");
        put("msg_font_deleted", "បានលុបពុម្ពអក្សរចេញពី My Fonts", "Removed font from My Fonts");

        // Text Size & Customization
        put("txt_font_size", "ទំហំអក្សរ", "Font Size");
        put("txt_custom_color", "ជ្រើសពណ៌ផ្ទាល់", "Custom Color");
        put("dlg_color_picker_title", "ជ្រើសរើសពណ៌", "Color Picker");
        put("txt_gradient", "អក្សរពណ៌ជម្រាល (Gradient)", "Gradient Text");
        put("txt_background", "ផ្ទៃខាងក្រោយអក្សរ", "Text Background");
        put("txt_stroke", "គែមអក្សរ (Stroke / Outline)", "Text Stroke / Outline");
        put("txt_shadow", "ស្រមោលអក្សរ (Shadow)", "Text Shadow");
        put("txt_letter_spacing", "គម្លាតតួអក្សរ", "Letter Spacing");
        put("txt_line_spacing", "គម្លាតបន្ទាត់", "Line Spacing");
        put("txt_alignment", "តម្រឹមអក្សរ", "Text Alignment");
        put("align_left", "ឆ្វេង", "Left");
        put("align_center", "កណ្តាល", "Center");
        put("align_right", "ស្តាំ", "Right");
        put("txt_opacity", "ភាពថ្លា (Opacity)", "Text Opacity");
        put("txt_rotation", "បង្វិលអក្សរ (Rotation)", "Text Rotation");

        // Text Animations
        put("anim_preview_btn", "មើលចលនាអក្សរសាកល្បង", "Preview Text Animation");
        put("anim_entrance_header", "ចលនាចូល (Entrance)", "Entrance Animation");
        put("anim_exit_header", "ចលនាចេញ (Exit)", "Exit Animation");
        put("anim_loop_header", "ចលនាបន្តជាប់ (Loop)", "Loop Animation");
        put("anim_duration", "រយៈពេលចលនា", "Animation Duration");
        put("anim_speed", "ល្បឿនចលនា", "Animation Speed");
        put("anim_delay", "ពន្យារពេលចាប់ផ្តើម", "Animation Delay");
        put("anim_NONE", "គ្មាន", "None");
        put("anim_FADE_IN", "លេចឡើង", "Fade In");
        put("anim_SLIDE_UP", "រអិលឡើង", "Slide Up");
        put("anim_SLIDE_DOWN", "រអិលចុះ", "Slide Down");
        put("anim_SLIDE_LEFT", "រអិលឆ្វេង", "Slide Left");
        put("anim_SLIDE_RIGHT", "រអិលស្តាំ", "Slide Right");
        put("anim_ZOOM_IN", "ពង្រីកចូល", "Zoom In");
        put("anim_BOUNCE_IN", "លោតចូល", "Bounce In");
        put("anim_TYPEWRITER", "វាយអក្សរ", "Typewriter");
        put("anim_FADE_OUT", "រលាយបាត់", "Fade Out");
        put("anim_SLIDE_OUT", "រអិលចេញ", "Slide Out");
        put("anim_ZOOM_OUT", "បង្រួមចេញ", "Zoom Out");
        put("anim_BOUNCE_OUT", "លោតចេញ", "Bounce Out");
        put("anim_PULSE", "លោតញ័រ", "Pulse");
        put("anim_FLOATING", "អណ្តែត", "Floating");
        put("anim_SHAKE", "ញ័រ", "Shake");
        put("anim_SWING", "យោល", "Swing");
        put("anim_BLINK", "ភ្លឹបភ្លែត", "Blink");

        // Export Page
        put("export_title", "រក្សាទុកវីដេអូ", "Export Video");
        put("export_resolution", "គុណភាពបង្ហាញ (Resolution)", "Resolution");
        put("export_fps", "អត្រាស៊ុម (Frame Rate)", "Frame Rate");
        put("export_save_gallery", "រក្សាទុកទៅកាន់វិចិត្រសាល (Gallery)", "Save to Gallery");
        put("export_hw_accel", "ការបំប្លែងលឿន (Hardware Encoding)", "Hardware Encoding");
        put("export_rendering", "កំពុងបំប្លែងវីដេអូ...", "Rendering Video...");
        put("export_encoding", "កំពុងបំប្លែង %dp @ %dfps...", "Encoding %dp @ %dfps...");
        put("export_cancel", "បោះបង់ការរក្សាទុក", "Cancel Export");
        put("export_done_title", "រក្សាទុកវីដេអូបានជោគជ័យ!", "Export Complete");
        put("export_saved_gallery", "បានរក្សាទុកទៅ Gallery • Movies/Angkor Editor", "Saved to Gallery • Movies/Angkor Editor");
        put("export_saved_ready", "វីដេអូ MP4 រួចរាល់សម្រាប់ចាក់ និងចែករំលែក", "Exported MP4 ready to play & share");
        put("export_play_result", "ចាក់វីដេអូ", "Play Video");
        put("export_share_result", "ចែករំលែក", "Share");
        put("export_start", "រក្សាទុកជា MP4", "Export MP4");
        put("export_summary_fmt", "%d ឈុត • %s • តម្រង៖ %s", "%d clip(s) • %s • %s");
        put("export_overlays_suffix", " • %d អក្សរ/ស្ទីកឃ័រ", " • %d overlays");
        put("msg_no_clips_export", "មិនមានឈុតវីដេអូសម្រាប់រក្សាទុកទេ", "No clips in project to export");
        put("msg_export_done_toast", "ការរក្សាទុកជា MP4 បានជោគជ័យ!", "MP4 Export Complete!");
        put("msg_export_fail", "ការរក្សាទុកបរាជ័យ៖ ", "Export failed: ");
        put("msg_export_cancel", "បានបោះបង់ការរក្សាទុក", "Export cancelled");

        // Settings Page
        put("settings_title", "ការកំណត់", "Studio Settings");
        put("settings_language_title", "ភាសា / Language", "Language / ភាសា");
        put("settings_language_sub", "ផ្លាស់ប្តូរភាសាកម្មវិធីភ្លាមៗដោយមិនចាំបាច់បើកឡើងវិញ", "Switch app language instantly without restarting");
        put("lang_khmer_btn", "🇰🇭 ភាសាខ្មែរ", "🇰🇭 ភាសាខ្មែរ");
        put("lang_english_btn", "🇬🇧 English", "🇬🇧 English");
        put("settings_default_preset", "ការកំណត់រក្សាទុកលំនាំដើម", "Default Export Preset");
        put("settings_autosave", "រក្សាទុកគម្រោងស្វ័យប្រវត្តិ", "Auto-Save Projects");
        put("settings_hw_accel", "បង្កើនល្បឿន Hardware", "Hardware Acceleration");
        put("settings_thumbnails", "រូបភាពតូចលើ Timeline", "Timeline Thumbnails");
        put("settings_haptics", "រំញ័រពេលប៉ះប៊ូតុង", "Haptic Feedback");
        put("settings_clear_cache", "សម្អាតឃ្លាំងផ្ទុកបណ្តោះអាសន្ន", "Clear Render Cache");
        put("settings_cache_fmt", "%.2f MB ត្រូវបានប្រើ", "%.2f MB cached");
        put("msg_cache_cleared", "បានសម្អាតឃ្លាំងផ្ទុកបណ្តោះអាសន្នរួចរាល់", "Render cache cleared");
        put("settings_about_title", "Angkor Editor • កំណែ 1.0", "Angkor Editor • v1.0");
        put("settings_about_sub", "កម្មវិធីកាត់តវីដេអូទំនើប • Media3 Engine", "iOS Glassmorphism Studio • Media3 Engine");
    }

    private static void put(String key, String kmText, String enText) {
        KM.put(key, kmText);
        EN.put(key, enText);
    }

    public static String getLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, LANG_KHMER);
    }

    public static void setLanguage(Context context, String langCode) {
        String safe = LANG_ENGLISH.equals(langCode) ? LANG_ENGLISH : LANG_KHMER;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANGUAGE, safe).apply();
    }

    public static boolean isKhmer(Context context) {
        return LANG_KHMER.equals(getLanguage(context));
    }

    public static String get(Context context, String key) {
        boolean khmer = isKhmer(context);
        Map<String, String> dict = khmer ? KM : EN;
        String val = dict.get(key);
        if (val != null) {
            return val;
        }
        String fallback = EN.get(key);
        return fallback != null ? fallback : key;
    }

    public static String format(Context context, String key, Object... args) {
        String pattern = get(context, key);
        try {
            return String.format(java.util.Locale.US, pattern, args);
        } catch (Exception e) {
            return pattern;
        }
    }

    public static Typeface getUiTypeface(Context context) {
        int resId = isKhmer(context) ? R.font.kantumruy_pro : R.font.plus_jakarta_sans;
        Typeface tf = ResourcesCompat.getFont(context, resId);
        return tf != null ? tf : Typeface.DEFAULT;
    }

    public static void applyAdaptiveFonts(Context context, View root) {
        if (root == null) {
            return;
        }
        Typeface uiFont = getUiTypeface(context);
        applyFontRecursive(root, uiFont, isKhmer(context));
    }

    private static void applyFontRecursive(View view, Typeface uiFont, boolean khmer) {
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            Object tag = tv.getTag();
            if (!"keep_mono".equals(tag) && !"keep_custom_font".equals(tag)) {
                int style = tv.getTypeface() != null ? tv.getTypeface().getStyle() : Typeface.NORMAL;
                tv.setTypeface(uiFont, style);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                applyFontRecursive(vg.getChildAt(i), uiFont, khmer);
            }
        }
    }
}
