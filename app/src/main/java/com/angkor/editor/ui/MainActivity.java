package com.angkor.editor.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ViewFlipper;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import com.angkor.editor.ai.AiGeminiService;
import com.angkor.editor.auth.GoogleAuthManager;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.util.MediaInfoHelper;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import java.io.File;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String PREF_SETTINGS = "angkor_settings_prefs";
    private static final String KEY_AUTO_SAVE = "auto_save";

    private ViewFlipper viewFlipper;
    private BottomNavigationView bottomNav;
    private TranslationManager tm;
    private ProjectRepository repo;
    private GoogleAuthManager authManager;
    private AiGeminiService aiService;

    private ImageButton btnTopSettings;
    private Button btnHomeNewProject;
    private Button btnHomeAiAutoEdit;
    private LinearLayout cardImportVideo;
    private LinearLayout cardImportImage;
    private TextView tvHomeImportVideo;
    private TextView tvHomeImportImage;
    private TextView tvRecentHeader;
    private LinearLayout homeRecentContainer;

    private Button btnProjectsCreate;
    private LinearLayout projectsListContainer;

    private TextView tvAiTitle;
    private TextView tvAiCardAutogen;
    private TextView tvAiCardCaptions;
    private TextView tvAiCardBgRemover;
    private TextView tvAiCardEnhance;
    private TextView tvAiEnhanceStatus;
    private TextView tvAiCardStt;
    private TextView tvAiCardTts;

    private TextView tvSettingsLangTitle;
    private RadioGroup rgLanguage;
    private RadioButton rbLangKm;
    private RadioButton rbLangEn;
    private SwitchCompat swAutoSave;
    private Button btnSettingsFonts;
    private Button btnSettingsGoogle;
    private Button btnSettingsAbout;
    private Button btnSettingsClearCache;

    private final ActivityResultLauncher<PickVisualMediaRequest> oneClickVideoPicker =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(10), new ActivityResultCallback<List<Uri>>() {
                @Override
                public void onActivityResult(List<Uri> uris) {
                    if (uris == null || uris.isEmpty()) return;
                    EditorProject p = repo.createNewProject("Angkor Clip " + (repo.loadAllProjects().size() + 1));
                    for (int i = 0; i < uris.size(); i++) {
                        Uri u = uris.get(i);
                        try {
                            getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {
                        }
                        p.clips.add(MediaInfoHelper.inspectVideo(MainActivity.this, u));
                    }
                    repo.autoSaveActive();
                    openActivity(VideoEditorActivity.class);
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> oneClickImagePicker =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(10), new ActivityResultCallback<List<Uri>>() {
                @Override
                public void onActivityResult(List<Uri> uris) {
                    if (uris == null || uris.isEmpty()) return;
                    repo.pushUndoSnapshot();
                    EditorProject p = repo.getActiveProject();
                    for (int i = 0; i < uris.size(); i++) {
                        Uri u = uris.get(i);
                        try {
                            getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {
                        }
                        p.imageLayers.add(new ImageLayerItem(u.toString(), "", false, "IMAGE"));
                    }
                    repo.autoSaveActive();
                    openActivity(VideoEditorActivity.class);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.main_root));

        tm = TranslationManager.getInstance(this);
        repo = ProjectRepository.getInstance(this);
        authManager = new GoogleAuthManager(this);
        aiService = new AiGeminiService();

        bindViews();
        wireListeners();
        applyTranslations();
        refreshAllLists();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAllLists();
        updateGoogleButtonLabel();
    }

    private void bindViews() {
        viewFlipper = findViewById(R.id.main_view_flipper);
        bottomNav = findViewById(R.id.bottom_navigation);

        btnTopSettings = findViewById(R.id.btn_top_settings);
        btnHomeNewProject = findViewById(R.id.btn_home_new_project);
        btnHomeAiAutoEdit = findViewById(R.id.btn_home_ai_auto_edit);
        cardImportVideo = findViewById(R.id.card_home_import_video);
        cardImportImage = findViewById(R.id.card_home_import_image);
        tvHomeImportVideo = findViewById(R.id.tv_home_import_video);
        tvHomeImportImage = findViewById(R.id.tv_home_import_image);
        tvRecentHeader = findViewById(R.id.tv_recent_header);
        homeRecentContainer = findViewById(R.id.home_recent_container);

        btnProjectsCreate = findViewById(R.id.btn_projects_create);
        projectsListContainer = findViewById(R.id.projects_list_container);

        tvAiTitle = findViewById(R.id.tv_ai_dashboard_title);
        tvAiCardAutogen = findViewById(R.id.tv_ai_card_autogen);
        tvAiCardCaptions = findViewById(R.id.tv_ai_card_captions);
        tvAiCardBgRemover = findViewById(R.id.tv_ai_card_bg_remover);
        tvAiCardEnhance = findViewById(R.id.tv_ai_card_enhance);
        tvAiEnhanceStatus = findViewById(R.id.tv_ai_enhance_status);
        tvAiCardStt = findViewById(R.id.tv_ai_card_stt);
        tvAiCardTts = findViewById(R.id.tv_ai_card_tts);

        tvSettingsLangTitle = findViewById(R.id.tv_settings_lang_title);
        rgLanguage = findViewById(R.id.rg_language);
        rbLangKm = findViewById(R.id.rb_lang_km);
        rbLangEn = findViewById(R.id.rb_lang_en);
        swAutoSave = findViewById(R.id.sw_auto_save);
        btnSettingsFonts = findViewById(R.id.btn_settings_fonts);
        btnSettingsGoogle = findViewById(R.id.btn_settings_google);
        btnSettingsAbout = findViewById(R.id.btn_settings_about);
        btnSettingsClearCache = findViewById(R.id.btn_settings_clear_cache);

        SharedPreferences sp = getSharedPreferences(PREF_SETTINGS, MODE_PRIVATE);
        swAutoSave.setChecked(sp.getBoolean(KEY_AUTO_SAVE, true));
        if (tm.isKhmer()) {
            rbLangKm.setChecked(true);
        } else {
            rbLangEn.setChecked(true);
        }
    }

    private void wireListeners() {
        bottomNav.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.nav_home) {
                    viewFlipper.setDisplayedChild(0);
                } else if (id == R.id.nav_projects) {
                    viewFlipper.setDisplayedChild(1);
                } else if (id == R.id.nav_ai) {
                    viewFlipper.setDisplayedChild(2);
                } else if (id == R.id.nav_settings) {
                    viewFlipper.setDisplayedChild(3);
                }
                return true;
            }
        });

        btnTopSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bottomNav.setSelectedItemId(R.id.nav_settings);
            }
        });

        View.OnClickListener instantNewProject = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int count = repo.loadAllProjects().size() + 1;
                repo.createNewProject("Angkor Project " + count);
                openActivity(VideoEditorActivity.class);
            }
        };
        btnHomeNewProject.setOnClickListener(instantNewProject);
        btnProjectsCreate.setOnClickListener(instantNewProject);

        btnHomeAiAutoEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(AiAutoGenActivity.class);
            }
        });

        cardImportVideo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                oneClickVideoPicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                        .build());
            }
        });

        cardImportImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                oneClickImagePicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            }
        });

        findViewById(R.id.card_ai_auto_gen).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(AiAutoGenActivity.class);
            }
        });
        findViewById(R.id.card_ai_auto_captions).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(SpeechToTextActivity.class);
            }
        });
        findViewById(R.id.card_ai_bg_remover).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(BackgroundRemoverActivity.class);
            }
        });
        findViewById(R.id.card_ai_video_enhance).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enhanceActiveProject();
            }
        });
        findViewById(R.id.card_ai_stt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(SpeechToTextActivity.class);
            }
        });
        findViewById(R.id.card_ai_tts).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(TextToSpeechActivity.class);
            }
        });

        rgLanguage.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.rb_lang_km) {
                    tm.setLanguage(TranslationManager.LANG_KHMER);
                } else {
                    tm.setLanguage(TranslationManager.LANG_ENGLISH);
                }
                applyTranslations();
                refreshAllLists();
            }
        });

        final SharedPreferences sp = getSharedPreferences(PREF_SETTINGS, MODE_PRIVATE);
        swAutoSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sp.edit().putBoolean(KEY_AUTO_SAVE, swAutoSave.isChecked()).apply();
            }
        });

        btnSettingsFonts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(FontLibraryActivity.class);
            }
        });
        btnSettingsGoogle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(GoogleAccountActivity.class);
            }
        });
        btnSettingsAbout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openActivity(AboutMeActivity.class);
            }
        });
        btnSettingsClearCache.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deleteDirChildren(getCacheDir());
                Toast.makeText(MainActivity.this, tm.get("cache_cleared"), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void enhanceActiveProject() {
        repo.pushUndoSnapshot();
        EditorProject p = repo.getActiveProject();
        p.filterPreset = "VIVID";
        p.brightness = 0.08f;
        p.contrast = 1.15f;
        p.saturation = 1.22f;
        repo.autoSaveActive();
        tvAiEnhanceStatus.setText("Applied Vivid Clarity Enhancement! Asking Gemini for extra tips...");

        String ctx = "Clips=" + p.clips.size() + ", Filter=" + p.filterPreset;
        aiService.runSmartTool("AI Video Enhancement", ctx, new AiGeminiService.AiCallback() {
            @Override
            public void onResult(String responseText) {
                tvAiEnhanceStatus.setText(responseText);
            }

            @Override
            public void onError(String errorMessage) {
                tvAiEnhanceStatus.setText("Applied local color & clarity enhancement (" + errorMessage + ")");
            }
        });
    }

    private void applyTranslations() {
        btnHomeNewProject.setText(tm.get("new_project"));
        btnHomeAiAutoEdit.setText(tm.get("ai_auto_edit"));
        tvHomeImportVideo.setText(tm.get("import_video"));
        tvHomeImportImage.setText(tm.get("import_image"));
        tvRecentHeader.setText(tm.get("recent_projects"));
        btnProjectsCreate.setText(tm.get("new_project"));

        tvAiTitle.setText(tm.get("nav_ai"));
        tvAiCardAutogen.setText(tm.get("ai_auto_gen"));
        tvAiCardCaptions.setText(tm.get("ai_auto_captions"));
        tvAiCardBgRemover.setText(tm.get("bg_remover"));
        tvAiCardEnhance.setText(tm.get("ai_video_enhance"));
        tvAiCardStt.setText(tm.get("speech_to_text"));
        tvAiCardTts.setText(tm.get("text_to_speech"));

        tvSettingsLangTitle.setText(tm.get("language_label"));
        rbLangKm.setText(tm.get("khmer_option"));
        rbLangEn.setText(tm.get("english_option"));
        swAutoSave.setText(tm.get("auto_save_label"));
        btnSettingsFonts.setText(tm.get("font_library"));
        updateGoogleButtonLabel();
        btnSettingsAbout.setText(tm.get("about_me"));
        btnSettingsClearCache.setText(tm.get("clear_cache"));

        bottomNav.getMenu().findItem(R.id.nav_home).setTitle(tm.get("nav_home"));
        bottomNav.getMenu().findItem(R.id.nav_projects).setTitle(tm.get("nav_projects"));
        bottomNav.getMenu().findItem(R.id.nav_ai).setTitle(tm.get("nav_ai"));
        bottomNav.getMenu().findItem(R.id.nav_settings).setTitle(tm.get("nav_settings"));
    }

    private void updateGoogleButtonLabel() {
        if (authManager.isSignedIn() && !authManager.getDisplayName().isEmpty()) {
            btnSettingsGoogle.setText(tm.get("google_account") + ": " + authManager.getDisplayName());
        } else {
            btnSettingsGoogle.setText(tm.get("google_account"));
        }
    }

    private void refreshAllLists() {
        List<EditorProject> list = repo.loadAllProjects();
        homeRecentContainer.removeAllViews();
        projectsListContainer.removeAllViews();

        if (list.isEmpty()) {
            list.add(repo.getActiveProject());
        }

        for (int i = 0; i < list.size(); i++) {
            final EditorProject item = list.get(i);
            if (i < 4) {
                homeRecentContainer.addView(buildProjectCard(item, false));
            }
            projectsListContainer.addView(buildProjectCard(item, true));
        }
    }

    private View buildProjectCard(final EditorProject project, boolean withActions) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_card);
        card.setPadding(28, 22, 28, 22);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = 16;
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText(project.title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(16f);
        card.addView(title);

        TextView meta = new TextView(this);
        meta.setText(project.clips.size() + " clips • "
                + MediaInfoHelper.formatTime(project.getTotalDurationMs())
                + " • " + project.targetResolution);
        meta.setTextColor(0xFF9299A8);
        meta.setTextSize(13f);
        card.addView(meta);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                repo.setActiveProject(project);
                openActivity(VideoEditorActivity.class);
            }
        });

        if (withActions) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 10, 0, 0);

            Button btnRename = new Button(this);
            btnRename.setText(tm.get("rename"));
            btnRename.setMinHeight(144);
            btnRename.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showRenameDialog(project);
                }
            });

            Button btnDelete = new Button(this);
            btnDelete.setText(tm.get("delete"));
            btnDelete.setTextColor(0xFFFF304F);
            btnDelete.setMinHeight(144);
            btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    repo.deleteProject(project.id);
                    refreshAllLists();
                }
            });

            row.addView(btnRename);
            row.addView(btnDelete);
            card.addView(row);
        }
        return card;
    }

    private void showRenameDialog(final EditorProject project) {
        final EditText et = new EditText(this);
        et.setText(project.title);
        new AlertDialog.Builder(this)
                .setTitle(tm.get("rename"))
                .setView(et)
                .setPositiveButton(tm.get("save"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String val = et.getText().toString().trim();
                        if (!val.isEmpty()) {
                            repo.renameProject(project.id, val);
                            refreshAllLists();
                        }
                    }
                })
                .setNegativeButton(tm.get("cancel"), null)
                .show();
    }

    private void openActivity(Class<?> cls) {
        startActivity(new Intent(this, cls));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void deleteDirChildren(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (int i = 0; i < files.length; i++) {
            File f = files[i];
            if (f.isDirectory()) deleteDirChildren(f);
            f.delete();
        }
    }
}
