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
    private static final String KEY_HW_ACCEL = "hw_accel";

    private ViewFlipper viewFlipper;
    private BottomNavigationView bottomNav;
    private TranslationManager tm;
    private ProjectRepository repo;
    private GoogleAuthManager authManager;
    private AiGeminiService aiService;

    private Button btnTopAccount;
    private Button btnHomeNewProject;
    private Button btnHomeVideoEditor;
    private Button btnHomePhotoImport;
    private Button btnHomeAudioEditor;
    private Button btnHomeTextEditor;
    private Button btnHomeAiEditor;
    private Button btnHomeExport;
    private TextView tvRecentHeader;
    private LinearLayout homeRecentContainer;

    private TextView tvAiDashboardTitle;
    private Button btnAiAutoGen;
    private Button btnAiBgRemover;
    private Button btnAiStt;
    private Button btnAiTts;
    private Button btnAiSmartEnhance;
    private TextView tvAiQuickOutput;

    private Button btnProjectsCreate;
    private LinearLayout projectsListContainer;

    private TextView tvStickerTitle;
    private LinearLayout stickerCategoriesRow;
    private LinearLayout stickerGridContainer;
    private Button btnImportCustomSticker;
    private String selectedStickerCategory = "Emoji";

    private TextView tvSettingsLangTitle;
    private RadioGroup rgLanguage;
    private RadioButton rbLangKm;
    private RadioButton rbLangEn;
    private SwitchCompat swAutoSave;
    private SwitchCompat swHwExport;
    private Button btnSettingsFonts;
    private Button btnSettingsGoogle;
    private Button btnSettingsClearCache;
    private Button btnSettingsAbout;

    private final ActivityResultLauncher<PickVisualMediaRequest> customStickerPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri != null) {
                        repo.pushUndoSnapshot();
                        ImageLayerItem layer = new ImageLayerItem(uri.toString(), "", false, "CUSTOM");
                        repo.getActiveProject().imageLayers.add(layer);
                        repo.autoSaveActive();
                        Toast.makeText(MainActivity.this, tm.get("save"), Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(MainActivity.this, ImageEditorActivity.class));
                    }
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
        buildStickerCategories();
        renderStickersForCategory(selectedStickerCategory);
        applyTranslations();
        refreshAllLists();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAllLists();
        updateAccountBadge();
    }

    private void bindViews() {
        viewFlipper = findViewById(R.id.main_view_flipper);
        bottomNav = findViewById(R.id.bottom_navigation);

        btnTopAccount = findViewById(R.id.btn_top_account);
        btnHomeNewProject = findViewById(R.id.btn_home_new_project);
        btnHomeVideoEditor = findViewById(R.id.btn_home_video_editor);
        btnHomePhotoImport = findViewById(R.id.btn_home_photo_import);
        btnHomeAudioEditor = findViewById(R.id.btn_home_audio_editor);
        btnHomeTextEditor = findViewById(R.id.btn_home_text_editor);
        btnHomeAiEditor = findViewById(R.id.btn_home_ai_editor);
        btnHomeExport = findViewById(R.id.btn_home_export_history);
        tvRecentHeader = findViewById(R.id.tv_recent_header);
        homeRecentContainer = findViewById(R.id.home_recent_container);

        tvAiDashboardTitle = findViewById(R.id.tv_ai_dashboard_title);
        btnAiAutoGen = findViewById(R.id.btn_ai_auto_gen);
        btnAiBgRemover = findViewById(R.id.btn_ai_bg_remover);
        btnAiStt = findViewById(R.id.btn_ai_stt);
        btnAiTts = findViewById(R.id.btn_ai_tts);
        btnAiSmartEnhance = findViewById(R.id.btn_ai_smart_enhance);
        tvAiQuickOutput = findViewById(R.id.tv_ai_quick_output);

        btnProjectsCreate = findViewById(R.id.btn_projects_create);
        projectsListContainer = findViewById(R.id.projects_list_container);

        tvStickerTitle = findViewById(R.id.tv_sticker_title);
        stickerCategoriesRow = findViewById(R.id.sticker_categories_row);
        stickerGridContainer = findViewById(R.id.sticker_grid_container);
        btnImportCustomSticker = findViewById(R.id.btn_import_custom_sticker);

        tvSettingsLangTitle = findViewById(R.id.tv_settings_lang_title);
        rgLanguage = findViewById(R.id.rg_language);
        rbLangKm = findViewById(R.id.rb_lang_km);
        rbLangEn = findViewById(R.id.rb_lang_en);
        swAutoSave = findViewById(R.id.sw_auto_save);
        swHwExport = findViewById(R.id.sw_hw_export);
        btnSettingsFonts = findViewById(R.id.btn_settings_fonts);
        btnSettingsGoogle = findViewById(R.id.btn_settings_google);
        btnSettingsClearCache = findViewById(R.id.btn_settings_clear_cache);
        btnSettingsAbout = findViewById(R.id.btn_settings_about);

        SharedPreferences sp = getSharedPreferences(PREF_SETTINGS, MODE_PRIVATE);
        swAutoSave.setChecked(sp.getBoolean(KEY_AUTO_SAVE, true));
        swHwExport.setChecked(sp.getBoolean(KEY_HW_ACCEL, true));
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
                } else if (id == R.id.nav_ai) {
                    viewFlipper.setDisplayedChild(1);
                } else if (id == R.id.nav_projects) {
                    viewFlipper.setDisplayedChild(2);
                } else if (id == R.id.nav_stickers) {
                    viewFlipper.setDisplayedChild(3);
                } else if (id == R.id.nav_settings) {
                    viewFlipper.setDisplayedChild(4);
                }
                return true;
            }
        });

        btnTopAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, GoogleAccountActivity.class));
            }
        });

        View.OnClickListener newProjClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCreateProjectDialog();
            }
        };
        btnHomeNewProject.setOnClickListener(newProjClick);
        btnProjectsCreate.setOnClickListener(newProjClick);

        btnHomeVideoEditor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, VideoEditorActivity.class));
            }
        });
        btnHomePhotoImport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ImageEditorActivity.class));
            }
        });
        btnHomeAudioEditor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AudioEditorActivity.class));
            }
        });
        btnHomeTextEditor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TextEditorActivity.class));
            }
        });
        btnHomeAiEditor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bottomNav.setSelectedItemId(R.id.nav_ai);
            }
        });
        btnHomeExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ExportActivity.class));
            }
        });

        btnAiAutoGen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AiAutoGenActivity.class));
            }
        });
        btnAiBgRemover.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, BackgroundRemoverActivity.class));
            }
        });
        btnAiStt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SpeechToTextActivity.class));
            }
        });
        btnAiTts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TextToSpeechActivity.class));
            }
        });
        btnAiSmartEnhance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                tvAiQuickOutput.setText("Analyzing project...");
                String ctx = "Title=" + p.title + ", Clips=" + p.clips.size() + ", Filter=" + p.filterPreset
                        + ", Brightness=" + p.brightness + ", Contrast=" + p.contrast;
                aiService.runSmartTool("AI Scene Detection & Auto Color Correction", ctx, new AiGeminiService.AiCallback() {
                    @Override
                    public void onResult(String responseText) {
                        tvAiQuickOutput.setText(responseText);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        tvAiQuickOutput.setText(errorMessage);
                    }
                });
            }
        });

        btnImportCustomSticker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                customStickerPicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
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
            }
        });

        SharedPreferences sp = getSharedPreferences(PREF_SETTINGS, MODE_PRIVATE);
        swAutoSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sp.edit().putBoolean(KEY_AUTO_SAVE, swAutoSave.isChecked()).apply();
            }
        });
        swHwExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sp.edit().putBoolean(KEY_HW_ACCEL, swHwExport.isChecked()).apply();
            }
        });

        btnSettingsFonts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, FontLibraryActivity.class));
            }
        });
        btnSettingsGoogle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, GoogleAccountActivity.class));
            }
        });
        btnSettingsClearCache.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deleteDirChildren(getCacheDir());
                Toast.makeText(MainActivity.this, tm.get("cache_cleared"), Toast.LENGTH_SHORT).show();
            }
        });
        btnSettingsAbout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AboutMeActivity.class));
            }
        });
    }

    private void applyTranslations() {
        btnHomeNewProject.setText(tm.get("new_project"));
        btnHomeVideoEditor.setText(tm.get("video_editor"));
        btnHomePhotoImport.setText(tm.get("photo_import"));
        btnHomeAudioEditor.setText(tm.get("audio_editor"));
        btnHomeTextEditor.setText(tm.get("text_editor"));
        btnHomeAiEditor.setText(tm.get("ai_editor"));
        btnHomeExport.setText(tm.get("export_video"));
        tvRecentHeader.setText(tm.get("recent_projects"));

        tvAiDashboardTitle.setText(tm.get("ai_editor"));
        btnAiAutoGen.setText(tm.get("ai_auto_gen"));
        btnAiBgRemover.setText(tm.get("bg_remover"));
        btnAiStt.setText(tm.get("speech_to_text"));
        btnAiTts.setText(tm.get("text_to_speech"));

        btnProjectsCreate.setText(tm.get("new_project"));
        tvStickerTitle.setText(tm.get("sticker_studio"));

        tvSettingsLangTitle.setText(tm.get("language_label"));
        rbLangKm.setText(tm.get("khmer_option"));
        rbLangEn.setText(tm.get("english_option"));
        btnSettingsFonts.setText(tm.get("font_library"));
        btnSettingsGoogle.setText(tm.get("google_account"));
        btnSettingsClearCache.setText(tm.get("clear_cache"));
        btnSettingsAbout.setText(tm.get("about_me") + " (PHEAP CG)");

        bottomNav.getMenu().findItem(R.id.nav_home).setTitle(tm.get("nav_home"));
        bottomNav.getMenu().findItem(R.id.nav_ai).setTitle(tm.get("nav_ai"));
        bottomNav.getMenu().findItem(R.id.nav_projects).setTitle(tm.get("nav_projects"));
        bottomNav.getMenu().findItem(R.id.nav_stickers).setTitle(tm.get("nav_stickers"));
        bottomNav.getMenu().findItem(R.id.nav_settings).setTitle(tm.get("nav_settings"));
    }

    private void updateAccountBadge() {
        if (authManager.isSignedIn() && !authManager.getDisplayName().isEmpty()) {
            btnTopAccount.setText(authManager.getDisplayName());
        } else {
            btnTopAccount.setText("Google");
        }
    }

    private void showCreateProjectDialog() {
        final EditText input = new EditText(this);
        input.setHint("Angkor Project");
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFF9299A8);
        new AlertDialog.Builder(this)
                .setTitle(tm.get("new_project"))
                .setView(input)
                .setPositiveButton(tm.get("ok"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String title = input.getText().toString().trim();
                        if (title.isEmpty()) title = "Angkor Project";
                        repo.createNewProject(title);
                        startActivity(new Intent(MainActivity.this, VideoEditorActivity.class));
                    }
                })
                .setNegativeButton(tm.get("cancel"), null)
                .show();
    }

    private void refreshAllLists() {
        List<EditorProject> list = repo.loadAllProjects();
        homeRecentContainer.removeAllViews();
        projectsListContainer.removeAllViews();

        if (list.isEmpty()) {
            EditorProject active = repo.getActiveProject();
            list.add(active);
        }

        for (int i = 0; i < list.size(); i++) {
            final EditorProject item = list.get(i);
            if (i < 3) {
                homeRecentContainer.addView(buildProjectCard(item, false));
            }
            projectsListContainer.addView(buildProjectCard(item, true));
        }
    }

    private View buildProjectCard(final EditorProject project, boolean withActions) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_card);
        card.setPadding(28, 24, 28, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = 18;
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText(project.title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(16f);
        card.addView(title);

        TextView meta = new TextView(this);
        String summary = project.clips.size() + " clips • "
                + MediaInfoHelper.formatTime(project.getTotalDurationMs())
                + " • " + project.targetResolution;
        meta.setText(summary);
        meta.setTextColor(0xFF9299A8);
        meta.setTextSize(13f);
        card.addView(meta);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                repo.setActiveProject(project);
                startActivity(new Intent(MainActivity.this, VideoEditorActivity.class));
            }
        });

        if (withActions) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 0);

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

    private void buildStickerCategories() {
        String[] cats = new String[]{"Emoji", "Gaming", "Love", "Funny", "Social", "Neon", "Khmer", "Custom"};
        stickerCategoriesRow.removeAllViews();
        for (int i = 0; i < cats.length; i++) {
            final String cat = cats[i];
            Button b = new Button(this);
            b.setText(cat);
            b.setTextColor(0xFFFFFFFF);
            b.setBackgroundColor(cat.equals(selectedStickerCategory) ? 0xFF287BFF : 0xFF191D28);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, 144);
            lp.rightMargin = 12;
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedStickerCategory = cat;
                    buildStickerCategories();
                    renderStickersForCategory(cat);
                }
            });
            stickerCategoriesRow.addView(b);
        }
    }

    private void renderStickersForCategory(final String cat) {
        stickerGridContainer.removeAllViews();
        String[] items;
        if ("Gaming".equals(cat)) {
            items = new String[]{"🎮", "🏆", "⚔️", "🔥", "💎", "👾", "🕹️", "🚀"};
        } else if ("Love".equals(cat)) {
            items = new String[]{"❤️", "💖", "💘", "🌹", "😍", "🫶", "✨", "💍"};
        } else if ("Funny".equals(cat)) {
            items = new String[]{"😂", "🤣", "😎", "😜", "🤯", "🥳", "👻", "🤡"};
        } else if ("Social".equals(cat)) {
            items = new String[]{"👍", "🔔", "📢", "📸", "🎬", "💬", "⭐", "✅"};
        } else if ("Neon".equals(cat)) {
            items = new String[]{"⚡", "🌈", "💥", "💫", "🔮", "🎆", "🟣", "🔵"};
        } else if ("Khmer".equals(cat)) {
            items = new String[]{"🇰🇭", "🙏", "🏛️", "🪷", "សួស្តី", "អង្គរ", "ស្នេហា", "ជយោ!"};
        } else if ("Custom".equals(cat)) {
            items = new String[]{"✨", "🎨", "🖼️", "➕"};
        } else {
            items = new String[]{"😀", "🔥", "💯", "🎉", "🌟", "👑", "🎶", "⚡"};
        }

        LinearLayout row = null;
        for (int i = 0; i < items.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                stickerGridContainer.addView(row);
            }
            final String token = items[i];
            Button tile = new Button(this);
            tile.setText(token);
            tile.setTextSize(18f);
            tile.setTextColor(0xFFFFFFFF);
            tile.setBackgroundColor(0xFF10131B);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 144, 1f);
            lp.setMargins(6, 6, 6, 6);
            tile.setLayoutParams(lp);
            tile.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if ("Custom".equals(cat) && "➕".equals(token)) {
                        customStickerPicker.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                        return;
                    }
                    repo.pushUndoSnapshot();
                    ImageLayerItem sticker = new ImageLayerItem("", token, true, cat.toUpperCase());
                    repo.getActiveProject().imageLayers.add(sticker);
                    repo.autoSaveActive();
                    Toast.makeText(MainActivity.this, "+ " + token, Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(MainActivity.this, VideoEditorActivity.class));
                }
            });
            if (row != null) row.addView(tile);
        }
    }

    private void deleteDirChildren(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (int i = 0; i < files.length; i++) {
            File f = files[i];
            if (f.isDirectory()) {
                deleteDirChildren(f);
            }
            f.delete();
        }
    }
}
