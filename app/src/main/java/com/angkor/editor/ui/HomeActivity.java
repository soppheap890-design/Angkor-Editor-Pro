package com.angkor.editor.ui;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;
import com.angkor.editor.util.WindowInsetsHelper;
import com.example.R;

import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private View rootView;
    private RecyclerView rvRecent;
    private View emptyCard;
    private TextView btnLangToggle;
    private RecentProjectsAdapter adapter;
    private String pendingLaunchTarget = "editor";

    private ActivityResultLauncher<PickVisualMediaRequest> singleVideoPicker;
    private ActivityResultLauncher<PickVisualMediaRequest> multiVideoPicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        rootView = findViewById(R.id.home_root);
        WindowInsetsHelper.enableDarkEdgeToEdge(this, rootView);

        initPickers();
        initViews();
        applyLanguage();
    }

    private void initPickers() {
        singleVideoPicker = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                new ActivityResultCallback<Uri>() {
                    @Override
                    public void onActivityResult(Uri uri) {
                        if (uri != null) {
                            tryTakePersistablePermission(uri);
                            EditorProject project = ProjectRepository.getInstance()
                                    .createNewProject(HomeActivity.this,
                                            TranslationManager.get(HomeActivity.this, "editor_title_prefix") + " " + (System.currentTimeMillis() % 1000));
                            long dur = VideoUtils.queryMediaDurationMs(HomeActivity.this, uri);
                            String name = VideoUtils.queryDisplayName(HomeActivity.this, uri);
                            project.clips.add(new VideoClipItem(uri.toString(), name, dur, false));
                            if (ProjectRepository.getInstance().isAutoSaveEnabled(HomeActivity.this)) {
                                ProjectRepository.getInstance().saveActiveProject(HomeActivity.this);
                            }
                            openPendingDestination();
                        }
                    }
                }
        );

        multiVideoPicker = registerForActivityResult(
                new ActivityResultContracts.PickMultipleVisualMedia(10),
                new ActivityResultCallback<List<Uri>>() {
                    @Override
                    public void onActivityResult(List<Uri> uris) {
                        if (uris != null && !uris.isEmpty()) {
                            EditorProject project = ProjectRepository.getInstance()
                                    .createNewProject(HomeActivity.this,
                                            TranslationManager.get(HomeActivity.this, "btn_merge_videos") + " " + (System.currentTimeMillis() % 1000));
                            for (int i = 0; i < uris.size(); i++) {
                                Uri u = uris.get(i);
                                tryTakePersistablePermission(u);
                                long dur = VideoUtils.queryMediaDurationMs(HomeActivity.this, u);
                                String name = VideoUtils.queryDisplayName(HomeActivity.this, u);
                                project.clips.add(new VideoClipItem(u.toString(), name, dur, false));
                            }
                            if (ProjectRepository.getInstance().isAutoSaveEnabled(HomeActivity.this)) {
                                ProjectRepository.getInstance().saveActiveProject(HomeActivity.this);
                            }
                            openPendingDestination();
                        }
                    }
                }
        );
    }

    private void initViews() {
        emptyCard = findViewById(R.id.empty_projects_card);
        btnLangToggle = findViewById(R.id.btn_home_lang_toggle);
        rvRecent = findViewById(R.id.rv_recent_projects);
        rvRecent.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecentProjectsAdapter(new RecentProjectsAdapter.OnProjectActionListener() {
            @Override
            public void onProjectClicked(EditorProject project) {
                VideoUtils.performHaptic(HomeActivity.this);
                ProjectRepository.getInstance().setActiveProject(project);
                startActivity(new Intent(HomeActivity.this, EditorActivity.class));
            }

            @Override
            public void onProjectDeleteClicked(final EditorProject project) {
                VideoUtils.performHaptic(HomeActivity.this);
                new AlertDialog.Builder(HomeActivity.this)
                        .setTitle(TranslationManager.get(HomeActivity.this, "dlg_delete_title"))
                        .setMessage(TranslationManager.format(HomeActivity.this, "dlg_delete_msg", project.title))
                        .setPositiveButton(TranslationManager.get(HomeActivity.this, "btn_delete"), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                ProjectRepository.getInstance().deleteProject(HomeActivity.this, project.id);
                                refreshRecentProjects();
                            }
                        })
                        .setNegativeButton(TranslationManager.get(HomeActivity.this, "btn_cancel"), null)
                        .show();
            }
        });
        rvRecent.setAdapter(adapter);

        btnLangToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                String next = TranslationManager.isKhmer(HomeActivity.this)
                        ? TranslationManager.LANG_ENGLISH
                        : TranslationManager.LANG_KHMER;
                TranslationManager.setLanguage(HomeActivity.this, next);
                applyLanguage();
                refreshRecentProjects();
            }
        });

        findViewById(R.id.btn_home_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
            }
        });

        findViewById(R.id.btn_import_video).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                pendingLaunchTarget = "editor";
                launchSingleVideoPicker();
            }
        });

        findViewById(R.id.btn_merge_videos).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                pendingLaunchTarget = "editor";
                launchMultiVideoPicker();
            }
        });

        findViewById(R.id.btn_create_intro).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                showNewTitleClipDialog();
            }
        });

        findViewById(R.id.tool_card_trim).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                pendingLaunchTarget = "editor";
                launchSingleVideoPicker();
            }
        });

        findViewById(R.id.tool_card_audio).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                if (!ProjectRepository.getInstance().getActiveProject().clips.isEmpty()) {
                    startActivity(new Intent(HomeActivity.this, AudioActivity.class));
                } else {
                    pendingLaunchTarget = "audio";
                    launchSingleVideoPicker();
                }
            }
        });

        findViewById(R.id.tool_card_effects).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                if (!ProjectRepository.getInstance().getActiveProject().clips.isEmpty()) {
                    startActivity(new Intent(HomeActivity.this, EffectsActivity.class));
                } else {
                    pendingLaunchTarget = "effects";
                    launchSingleVideoPicker();
                }
            }
        });

        findViewById(R.id.tool_card_speed).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(HomeActivity.this);
                pendingLaunchTarget = "editor";
                launchSingleVideoPicker();
            }
        });

        View heroCard = findViewById(R.id.card_home_hero);
        heroCard.setAlpha(0f);
        heroCard.setTranslationY(24f);
        heroCard.animate().alpha(1f).translationY(0f).setDuration(420L).start();
    }

    private void applyLanguage() {
        btnLangToggle.setText(TranslationManager.isKhmer(this) ? "🇰🇭 ខ្មែរ" : "🇬🇧 EN");
        ((TextView) findViewById(R.id.tv_home_subtitle)).setText(TranslationManager.get(this, "studio_subtitle"));
        ((TextView) findViewById(R.id.tv_home_badge)).setText(TranslationManager.get(this, "home_badge"));
        ((TextView) findViewById(R.id.tv_home_hero_title)).setText(TranslationManager.get(this, "home_hero_title"));
        ((TextView) findViewById(R.id.tv_home_hero_subtitle)).setText(TranslationManager.get(this, "home_hero_subtitle"));
        ((TextView) findViewById(R.id.tv_btn_import_video)).setText(TranslationManager.get(this, "btn_import_video"));
        ((TextView) findViewById(R.id.tv_btn_merge_videos)).setText(TranslationManager.get(this, "btn_merge_videos"));
        ((TextView) findViewById(R.id.tv_btn_create_intro)).setText(TranslationManager.get(this, "btn_create_intro"));
        ((TextView) findViewById(R.id.tv_section_quick_tools)).setText(TranslationManager.get(this, "section_quick_tools"));

        ((TextView) findViewById(R.id.tv_tool_trim)).setText(TranslationManager.get(this, "tool_trim"));
        ((TextView) findViewById(R.id.tv_tool_trim_sub)).setText(TranslationManager.get(this, "tool_trim_sub"));
        ((TextView) findViewById(R.id.tv_tool_audio)).setText(TranslationManager.get(this, "tool_audio"));
        ((TextView) findViewById(R.id.tv_tool_audio_sub)).setText(TranslationManager.get(this, "tool_audio_sub"));
        ((TextView) findViewById(R.id.tv_tool_effects)).setText(TranslationManager.get(this, "tool_effects"));
        ((TextView) findViewById(R.id.tv_tool_effects_sub)).setText(TranslationManager.get(this, "tool_effects_sub"));
        ((TextView) findViewById(R.id.tv_tool_speed)).setText(TranslationManager.get(this, "tool_speed"));
        ((TextView) findViewById(R.id.tv_tool_speed_sub)).setText(TranslationManager.get(this, "tool_speed_sub"));

        ((TextView) findViewById(R.id.tv_section_recent_projects)).setText(TranslationManager.get(this, "section_recent_projects"));
        ((TextView) findViewById(R.id.tv_empty_title)).setText(TranslationManager.get(this, "empty_projects_title"));
        ((TextView) findViewById(R.id.tv_empty_desc)).setText(TranslationManager.get(this, "empty_projects_desc"));

        TranslationManager.applyAdaptiveFonts(this, rootView);
    }

    private void showNewTitleClipDialog() {
        final EditText input = new EditText(this);
        input.setHint(TranslationManager.get(this, "dlg_title_clip_hint"));
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0x88FFFFFF);
        input.setTypeface(TranslationManager.getUiTypeface(this));
        input.setPadding(42, 28, 42, 28);

        new AlertDialog.Builder(this)
                .setTitle(TranslationManager.get(this, "dlg_title_clip_title"))
                .setMessage(TranslationManager.get(this, "dlg_title_clip_msg"))
                .setView(input)
                .setPositiveButton(TranslationManager.get(this, "btn_create_edit"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String titleText = input.getText().toString().trim();
                        if (titleText.isEmpty()) {
                            titleText = "ANGKOR STUDIO";
                        }
                        Uri clipUri = VideoUtils.createTitleIntroClip(HomeActivity.this, titleText);
                        if (clipUri != null) {
                            EditorProject project = ProjectRepository.getInstance()
                                    .createNewProject(HomeActivity.this, titleText);
                            project.clips.add(new VideoClipItem(clipUri.toString(), titleText, 4000L, true));
                            if (ProjectRepository.getInstance().isAutoSaveEnabled(HomeActivity.this)) {
                                ProjectRepository.getInstance().saveActiveProject(HomeActivity.this);
                            }
                            startActivity(new Intent(HomeActivity.this, EditorActivity.class));
                        } else {
                            Toast.makeText(HomeActivity.this,
                                    TranslationManager.get(HomeActivity.this, "err_title_clip"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(TranslationManager.get(this, "btn_cancel"), null)
                .show();
    }

    private void launchSingleVideoPicker() {
        singleVideoPicker.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                        .build()
        );
    }

    private void launchMultiVideoPicker() {
        multiVideoPicker.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                        .build()
        );
    }

    private void openPendingDestination() {
        if ("audio".equals(pendingLaunchTarget)) {
            startActivity(new Intent(this, AudioActivity.class));
        } else if ("effects".equals(pendingLaunchTarget)) {
            startActivity(new Intent(this, EffectsActivity.class));
        } else {
            startActivity(new Intent(this, EditorActivity.class));
        }
    }

    private void tryTakePersistablePermission(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyLanguage();
        refreshRecentProjects();
    }

    private void refreshRecentProjects() {
        List<EditorProject> list = ProjectRepository.getInstance().getRecentProjects(this);
        if (list.isEmpty()) {
            emptyCard.setVisibility(View.VISIBLE);
            rvRecent.setVisibility(View.GONE);
        } else {
            emptyCard.setVisibility(View.GONE);
            rvRecent.setVisibility(View.VISIBLE);
            adapter.submitList(list);
        }
    }
}
