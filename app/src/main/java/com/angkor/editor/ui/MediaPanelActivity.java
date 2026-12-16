package com.angkor.editor.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.MediaInfoHelper;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.util.List;

public class MediaPanelActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_TAB = "initial_tab";
    private int currentTab = 0; // 0 = Videos, 1 = Photos, 2 = Audio

    private TranslationManager tm;
    private ProjectRepository repo;

    private Button btnTabVideos;
    private Button btnTabPhotos;
    private Button btnTabAudio;
    private Button btnImport;
    private LinearLayout listContainer;

    private final ActivityResultLauncher<PickVisualMediaRequest> videoPicker =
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
                        p.clips.add(MediaInfoHelper.inspectVideo(MediaPanelActivity.this, u));
                    }
                    repo.autoSaveActive();
                    renderList();
                    Toast.makeText(MediaPanelActivity.this, tm.get("save"), Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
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
                    renderList();
                    Toast.makeText(MediaPanelActivity.this, tm.get("save"), Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String> audioPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri == null) return;
                    repo.pushUndoSnapshot();
                    EditorProject p = repo.getActiveProject();
                    p.bgmUriString = uri.toString();
                    p.bgmName = MediaInfoHelper.resolveName(MediaPanelActivity.this, uri);
                    repo.autoSaveActive();
                    renderList();
                    Toast.makeText(MediaPanelActivity.this, p.bgmName, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_media_panel);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.media_panel_root));

        tm = TranslationManager.getInstance(this);
        repo = ProjectRepository.getInstance(this);
        currentTab = getIntent().getIntExtra(EXTRA_INITIAL_TAB, 0);

        ((TextView) findViewById(R.id.tv_media_panel_title)).setText(tm.get("media_panel"));
        btnTabVideos = findViewById(R.id.btn_tab_videos);
        btnTabPhotos = findViewById(R.id.btn_tab_photos);
        btnTabAudio = findViewById(R.id.btn_tab_audio);
        btnImport = findViewById(R.id.btn_media_import_action);
        listContainer = findViewById(R.id.ll_media_list_container);

        btnTabVideos.setText(tm.get("videos_tab"));
        btnTabPhotos.setText(tm.get("photos_tab"));
        btnTabAudio.setText(tm.get("audio_tab"));

        findViewById(R.id.btn_media_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnTabVideos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(0);
            }
        });
        btnTabPhotos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(1);
            }
        });
        btnTabAudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(2);
            }
        });

        btnImport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentTab == 0) {
                    videoPicker.launch(new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                            .build());
                } else if (currentTab == 1) {
                    photoPicker.launch(new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build());
                } else {
                    audioPicker.launch("audio/*");
                }
            }
        });

        switchTab(currentTab);
    }

    private void switchTab(int tab) {
        currentTab = tab;
        btnTabVideos.setBackgroundColor(tab == 0 ? 0xFF287BFF : 0xFF10131B);
        btnTabPhotos.setBackgroundColor(tab == 1 ? 0xFF287BFF : 0xFF10131B);
        btnTabAudio.setBackgroundColor(tab == 2 ? 0xFF287BFF : 0xFF10131B);

        if (tab == 0) {
            btnImport.setText(tm.get("import_video"));
        } else if (tab == 1) {
            btnImport.setText(tm.get("import_image"));
        } else {
            btnImport.setText(tm.get("add_audio"));
        }
        renderList();
    }

    private void renderList() {
        listContainer.removeAllViews();
        final EditorProject p = repo.getActiveProject();
        if (currentTab == 0) {
            if (p.clips.isEmpty()) {
                addEmptyHint(tm.get("no_clips"));
                return;
            }
            for (int i = 0; i < p.clips.size(); i++) {
                final int idx = i;
                VideoClipItem c = p.clips.get(i);
                addMediaRow(c.displayName, MediaInfoHelper.formatTime(c.getEffectiveDurationMs()), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        repo.pushUndoSnapshot();
                        p.clips.remove(idx);
                        repo.autoSaveActive();
                        renderList();
                    }
                });
            }
        } else if (currentTab == 1) {
            int count = 0;
            for (int i = 0; i < p.imageLayers.size(); i++) {
                final int idx = i;
                ImageLayerItem m = p.imageLayers.get(i);
                if (m.isSticker) continue;
                count++;
                addMediaRow("Photo #" + count, m.startMs + "ms - " + m.endMs + "ms", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        repo.pushUndoSnapshot();
                        p.imageLayers.remove(idx);
                        repo.autoSaveActive();
                        renderList();
                    }
                });
            }
            if (count == 0) addEmptyHint(tm.get("import_image"));
        } else {
            boolean hasAudio = false;
            if (p.bgmName != null && !p.bgmName.isEmpty()) {
                hasAudio = true;
                addMediaRow("BGM: " + p.bgmName, Math.round(p.bgmVolume * 100f) + "%", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.bgmUriString = "";
                        p.bgmName = "";
                        repo.autoSaveActive();
                        renderList();
                    }
                });
            }
            if (p.voiceoverPath != null && !p.voiceoverPath.isEmpty()) {
                hasAudio = true;
                addMediaRow("Voiceover Audio", Math.round(p.voiceoverVolume * 100f) + "%", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.voiceoverPath = "";
                        repo.autoSaveActive();
                        renderList();
                    }
                });
            }
            if (!hasAudio) addEmptyHint(tm.get("add_audio"));
        }
    }

    private void addEmptyHint(String msg) {
        TextView tv = new TextView(this);
        tv.setText(msg);
        tv.setTextColor(0xFF9299A8);
        tv.setPadding(16, 24, 16, 24);
        listContainer.addView(tv);
    }

    private void addMediaRow(String title, String sub, View.OnClickListener onRemove) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackgroundResource(R.drawable.bg_glass_card);
        card.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = 14;
        card.setLayoutParams(lp);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvT = new TextView(this);
        tvT.setText(title);
        tvT.setTextColor(0xFFFFFFFF);
        tvT.setTextSize(15f);
        info.addView(tvT);

        TextView tvS = new TextView(this);
        tvS.setText(sub);
        tvS.setTextColor(0xFF9299A8);
        tvS.setTextSize(12f);
        info.addView(tvS);

        Button btnDel = new Button(this);
        btnDel.setText(tm.get("delete"));
        btnDel.setTextColor(0xFFFF304F);
        btnDel.setMinHeight(144);
        btnDel.setOnClickListener(onRemove);

        card.addView(info);
        card.addView(btnDel);
        listContainer.addView(card);
    }
}
