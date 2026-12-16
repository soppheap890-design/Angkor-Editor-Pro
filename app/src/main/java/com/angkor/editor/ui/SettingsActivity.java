package com.angkor.editor.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;
import com.angkor.editor.util.WindowInsetsHelper;
import com.angkor.editor.view.IosSwitchView;
import com.example.R;

public class SettingsActivity extends AppCompatActivity {

    private View rootView;
    private TextView btnLangKhmer;
    private TextView btnLangEnglish;

    private TextView btnRes720;
    private TextView btnRes1080;
    private TextView btnFps30;
    private TextView btnFps60;
    private TextView tvCacheSize;

    private IosSwitchView switchAutoSave;
    private IosSwitchView switchHwAccel;
    private IosSwitchView switchThumbs;
    private IosSwitchView switchHaptics;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        rootView = findViewById(R.id.settings_root);
        WindowInsetsHelper.enableDarkEdgeToEdge(this, rootView);

        initViews();
        bindState();
        applyLanguage();
    }

    private void initViews() {
        btnLangKhmer = findViewById(R.id.btn_lang_khmer);
        btnLangEnglish = findViewById(R.id.btn_lang_english);

        btnRes720 = findViewById(R.id.btn_set_res_720);
        btnRes1080 = findViewById(R.id.btn_set_res_1080);
        btnFps30 = findViewById(R.id.btn_set_fps_30);
        btnFps60 = findViewById(R.id.btn_set_fps_60);
        tvCacheSize = findViewById(R.id.tv_cache_size);

        switchAutoSave = findViewById(R.id.switch_set_autosave);
        switchHwAccel = findViewById(R.id.switch_set_hw);
        switchThumbs = findViewById(R.id.switch_set_thumbs);
        switchHaptics = findViewById(R.id.switch_set_haptics);

        switchAutoSave.setActiveColor(0xFF287BFF);
        switchHwAccel.setActiveColor(0xFFFF304F);
        switchThumbs.setActiveColor(0xFF287BFF);
        switchHaptics.setActiveColor(0xFFFF304F);

        findViewById(R.id.btn_settings_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnLangKhmer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(SettingsActivity.this);
                TranslationManager.setLanguage(SettingsActivity.this, TranslationManager.LANG_KHMER);
                applyLanguage();
            }
        });

        btnLangEnglish.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(SettingsActivity.this);
                TranslationManager.setLanguage(SettingsActivity.this, TranslationManager.LANG_ENGLISH);
                applyLanguage();
            }
        });

        btnRes720.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(SettingsActivity.this);
                ProjectRepository.getInstance().setDefaultResolution(SettingsActivity.this, 720);
                refreshPresets();
            }
        });

        btnRes1080.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(SettingsActivity.this);
                ProjectRepository.getInstance().setDefaultResolution(SettingsActivity.this, 1080);
                refreshPresets();
            }
        });

        btnFps30.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(SettingsActivity.this);
                ProjectRepository.getInstance().setDefaultFps(SettingsActivity.this, 30);
                refreshPresets();
            }
        });

        btnFps60.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(SettingsActivity.this);
                ProjectRepository.getInstance().setDefaultFps(SettingsActivity.this, 60);
                refreshPresets();
            }
        });

        switchAutoSave.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                ProjectRepository.getInstance().setAutoSaveEnabled(SettingsActivity.this, isChecked);
            }
        });

        switchHwAccel.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                ProjectRepository.getInstance().setHardwareAccelEnabled(SettingsActivity.this, isChecked);
            }
        });

        switchThumbs.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                ProjectRepository.getInstance().setTimelineThumbnailsEnabled(SettingsActivity.this, isChecked);
            }
        });

        switchHaptics.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                ProjectRepository.getInstance().setHapticsEnabled(SettingsActivity.this, isChecked);
            }
        });

        findViewById(R.id.btn_clear_cache).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(SettingsActivity.this);
                VideoUtils.clearFolder(getCacheDir());
                refreshCacheSize();
                Toast.makeText(SettingsActivity.this,
                        TranslationManager.get(SettingsActivity.this, "msg_cache_cleared"),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindState() {
        ProjectRepository repo = ProjectRepository.getInstance();
        switchAutoSave.setChecked(repo.isAutoSaveEnabled(this), false);
        switchHwAccel.setChecked(repo.isHardwareAccelEnabled(this), false);
        switchThumbs.setChecked(repo.isTimelineThumbnailsEnabled(this), false);
        switchHaptics.setChecked(repo.isHapticsEnabled(this), false);
        refreshPresets();
        refreshCacheSize();
    }

    private void applyLanguage() {
        boolean khmer = TranslationManager.isKhmer(this);
        btnLangKhmer.setBackgroundResource(khmer ? R.drawable.bg_neon_red_button : R.drawable.bg_glass_pill);
        btnLangEnglish.setBackgroundResource(!khmer ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);

        ((TextView) findViewById(R.id.tv_settings_title)).setText(TranslationManager.get(this, "settings_title"));
        ((TextView) findViewById(R.id.tv_settings_lang_title)).setText(TranslationManager.get(this, "settings_language_title"));
        ((TextView) findViewById(R.id.tv_settings_lang_sub)).setText(TranslationManager.get(this, "settings_language_sub"));
        btnLangKhmer.setText(TranslationManager.get(this, "lang_khmer_btn"));
        btnLangEnglish.setText(TranslationManager.get(this, "lang_english_btn"));

        ((TextView) findViewById(R.id.tv_settings_default_preset)).setText(TranslationManager.get(this, "settings_default_preset"));
        ((TextView) findViewById(R.id.tv_set_autosave)).setText(TranslationManager.get(this, "settings_autosave"));
        ((TextView) findViewById(R.id.tv_set_hw)).setText(TranslationManager.get(this, "settings_hw_accel"));
        ((TextView) findViewById(R.id.tv_set_thumbs)).setText(TranslationManager.get(this, "settings_thumbnails"));
        ((TextView) findViewById(R.id.tv_set_haptics)).setText(TranslationManager.get(this, "settings_haptics"));
        ((TextView) findViewById(R.id.tv_set_clear_cache_title)).setText(TranslationManager.get(this, "settings_clear_cache"));
        ((TextView) findViewById(R.id.btn_clear_cache)).setText(TranslationManager.get(this, "btn_clear"));
        ((TextView) findViewById(R.id.tv_about_title)).setText(TranslationManager.get(this, "settings_about_title"));
        ((TextView) findViewById(R.id.tv_about_sub)).setText(TranslationManager.get(this, "settings_about_sub"));

        refreshCacheSize();
        TranslationManager.applyAdaptiveFonts(this, rootView);
    }

    private void refreshPresets() {
        int res = ProjectRepository.getInstance().getDefaultResolution(this);
        int fps = ProjectRepository.getInstance().getDefaultFps(this);
        btnRes720.setBackgroundResource(res == 720 ? R.drawable.bg_neon_red_button : R.drawable.bg_glass_pill);
        btnRes1080.setBackgroundResource(res == 1080 ? R.drawable.bg_neon_red_button : R.drawable.bg_glass_pill);
        btnFps30.setBackgroundResource(fps == 30 ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
        btnFps60.setBackgroundResource(fps == 60 ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
    }

    private void refreshCacheSize() {
        long bytes = VideoUtils.getFolderSizeBytes(getCacheDir());
        double mb = bytes / (1024.0 * 1024.0);
        tvCacheSize.setText(TranslationManager.format(this, "settings_cache_fmt", mb));
    }
}
