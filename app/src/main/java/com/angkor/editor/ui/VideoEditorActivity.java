package com.angkor.editor.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.TooltipCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.MediaInfoHelper;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.angkor.editor.view.OverlayPreviewLayout;
import com.angkor.editor.view.TimelineView;
import com.example.R;
import java.util.List;

public class VideoEditorActivity extends AppCompatActivity {

    private static final String[] FILTERS = new String[]{"NORMAL", "VIVID", "NOIR", "WARM", "NEON", "COOL"};
    private static final String[] TRANSITIONS = new String[]{"NONE", "CROSSFADE", "SLIDE", "ZOOM"};
    private static final String[] CROPS = new String[]{"ORIGINAL", "1:1", "9:16", "16:9", "4:3"};

    private static final int MODE_NONE = 0;
    private static final int MODE_TRIM = 1;
    private static final int MODE_SPEED = 2;
    private static final int MODE_VOLUME = 3;

    private TranslationManager tm;
    private ProjectRepository repo;
    private ExoPlayer player;
    private PlayerView playerView;
    private OverlayPreviewLayout overlayLayout;
    private TimelineView timelineView;

    private LinearLayout topBar;
    private LinearLayout workspaceDock;
    private LinearLayout contextBar;
    private TextView tvTitle;
    private TextView tvCurrentTime;
    private TextView tvTotalTime;
    private TextView tvContextLabel;
    private SeekBar sbContextValue;
    private Button btnPlayPause;
    private Button btnFullscreen;

    private Button btnAddVideo;
    private Button btnAddAudio;
    private Button btnAddText;
    private Button btnAddSticker;
    private Button btnOpenMedia;

    private Button btnToolTrim;
    private Button btnToolSplit;
    private Button btnToolDelete;
    private Button btnToolCrop;
    private Button btnToolRotate;
    private Button btnToolSpeed;
    private Button btnToolVolume;
    private Button btnToolFilter;
    private Button btnToolTransition;

    private int selectedClipIndex = 0;
    private int activeContextMode = MODE_NONE;
    private boolean fullscreen = false;
    private boolean updatingUi = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (player != null) {
                long pos = Math.max(0L, player.getCurrentPosition());
                long dur = Math.max(1L, repo.getActiveProject().getTotalDurationMs());
                tvCurrentTime.setText(MediaInfoHelper.formatTime(pos));
                tvTotalTime.setText("/ " + MediaInfoHelper.formatTime(dur));
                timelineView.setPlayheadMs(pos);
                overlayLayout.renderProject(repo.getActiveProject(), pos, player.isPlaying());
            }
            handler.postDelayed(this, 200L);
        }
    };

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
                        p.clips.add(MediaInfoHelper.inspectVideo(VideoEditorActivity.this, u));
                    }
                    selectedClipIndex = Math.max(0, p.clips.size() - 1);
                    repo.autoSaveActive();
                    reloadPlayerPlaylist();
                    refreshInspector();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_editor);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.editor_root));

        tm = TranslationManager.getInstance(this);
        repo = ProjectRepository.getInstance(this);

        bindViews();
        initPlayer();
        applyLabelsAndTooltips();
        wireListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyLabelsAndTooltips();
        reloadPlayerPlaylist();
        refreshInspector();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        if (player != null) {
            player.pause();
        }
        repo.autoSaveActive();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) {
            player.release();
            player = null;
        }
    }

    private void bindViews() {
        topBar = findViewById(R.id.editor_top_bar);
        workspaceDock = findViewById(R.id.editor_workspace_dock);
        contextBar = findViewById(R.id.editor_context_bar);
        playerView = findViewById(R.id.editor_player_view);
        overlayLayout = findViewById(R.id.editor_overlay_layout);
        timelineView = findViewById(R.id.editor_timeline_view);
        tvTitle = findViewById(R.id.tv_editor_title);
        tvCurrentTime = findViewById(R.id.tv_editor_current_time);
        tvTotalTime = findViewById(R.id.tv_editor_total_time);
        tvContextLabel = findViewById(R.id.tv_context_label);
        sbContextValue = findViewById(R.id.sb_context_value);
        btnPlayPause = findViewById(R.id.btn_editor_play_pause);
        btnFullscreen = findViewById(R.id.btn_editor_fullscreen);

        btnAddVideo = findViewById(R.id.btn_add_video);
        btnAddAudio = findViewById(R.id.btn_add_audio);
        btnAddText = findViewById(R.id.btn_add_text);
        btnAddSticker = findViewById(R.id.btn_add_sticker);
        btnOpenMedia = findViewById(R.id.btn_open_media_panel);

        btnToolTrim = findViewById(R.id.btn_tool_trim);
        btnToolSplit = findViewById(R.id.btn_tool_split);
        btnToolDelete = findViewById(R.id.btn_tool_delete);
        btnToolCrop = findViewById(R.id.btn_tool_crop);
        btnToolRotate = findViewById(R.id.btn_tool_rotate);
        btnToolSpeed = findViewById(R.id.btn_tool_speed);
        btnToolVolume = findViewById(R.id.btn_tool_volume);
        btnToolFilter = findViewById(R.id.btn_tool_filter);
        btnToolTransition = findViewById(R.id.btn_tool_transition);
    }

    @OptIn(markerClass = UnstableApi.class)
    private void initPlayer() {
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        playerView.setUseController(false);
    }

    private void applyLabelsAndTooltips() {
        ((Button) findViewById(R.id.btn_editor_export)).setText(tm.get("export_video"));
        btnAddVideo.setText(tm.get("add_video"));
        btnAddAudio.setText(tm.get("add_audio"));
        btnAddText.setText(tm.get("add_text"));
        btnAddSticker.setText(tm.get("add_sticker"));
        btnOpenMedia.setText(tm.get("media_panel"));

        btnToolTrim.setText(tm.get("trim"));
        btnToolSplit.setText(tm.get("split"));
        btnToolDelete.setText(tm.get("delete"));
        btnToolRotate.setText(tm.get("rotate"));
        btnToolSpeed.setText(tm.get("speed"));
        btnToolVolume.setText(tm.get("volume"));

        TooltipCompat.setTooltipText(findViewById(R.id.btn_editor_undo), tm.get("undo"));
        TooltipCompat.setTooltipText(findViewById(R.id.btn_editor_redo), tm.get("redo"));
        TooltipCompat.setTooltipText(btnFullscreen, tm.get("fullscreen"));
        TooltipCompat.setTooltipText(btnToolTrim, tm.get("trim"));
        TooltipCompat.setTooltipText(btnToolSplit, tm.get("split"));
        TooltipCompat.setTooltipText(btnToolDelete, tm.get("delete"));
        TooltipCompat.setTooltipText(btnToolCrop, tm.get("crop"));
        TooltipCompat.setTooltipText(btnToolRotate, tm.get("rotate"));
        TooltipCompat.setTooltipText(btnToolSpeed, tm.get("speed"));
        TooltipCompat.setTooltipText(btnToolVolume, tm.get("volume"));
        TooltipCompat.setTooltipText(btnToolFilter, tm.get("filter"));
        TooltipCompat.setTooltipText(btnToolTransition, tm.get("transitions"));
    }

    private void wireListeners() {
        findViewById(R.id.btn_editor_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
        });

        findViewById(R.id.btn_editor_undo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (repo.canUndo()) {
                    repo.undo();
                    reloadPlayerPlaylist();
                    refreshInspector();
                }
            }
        });

        findViewById(R.id.btn_editor_redo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (repo.canRedo()) {
                    repo.redo();
                    reloadPlayerPlaylist();
                    refreshInspector();
                }
            }
        });

        findViewById(R.id.btn_editor_export).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubScreen(ExportActivity.class);
            }
        });

        btnPlayPause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (player == null) return;
                if (player.isPlaying()) {
                    player.pause();
                    btnPlayPause.setText("▶");
                } else {
                    player.play();
                    btnPlayPause.setText("⏸");
                }
            }
        });

        btnFullscreen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fullscreen = !fullscreen;
                topBar.setVisibility(fullscreen ? View.GONE : View.VISIBLE);
                workspaceDock.setVisibility(fullscreen ? View.GONE : View.VISIBLE);
            }
        });

        btnAddVideo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                videoPicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                        .build());
            }
        });
        btnAddAudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubScreen(AudioEditorActivity.class);
            }
        });
        btnAddText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubScreen(TextEditorActivity.class);
            }
        });
        btnAddSticker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubScreen(StickerPanelActivity.class);
            }
        });
        btnOpenMedia.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubScreen(MediaPanelActivity.class);
            }
        });

        btnToolTrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleContextMode(MODE_TRIM);
            }
        });

        btnToolSplit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                long mid = (clip.trimStartMs + clip.trimEndMs) / 2L;
                if (mid - clip.trimStartMs < 400L || clip.trimEndMs - mid < 400L) return;
                repo.pushUndoSnapshot();
                VideoClipItem second = clip.copy();
                second.id = java.util.UUID.randomUUID().toString();
                second.trimStartMs = mid;
                clip.trimEndMs = mid;
                repo.getActiveProject().clips.add(selectedClipIndex + 1, second);
                repo.autoSaveActive();
                reloadPlayerPlaylist();
                refreshInspector();
                Toast.makeText(VideoEditorActivity.this, tm.get("split"), Toast.LENGTH_SHORT).show();
            }
        });

        btnToolDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                if (selectedClipIndex >= 0 && selectedClipIndex < p.clips.size()) {
                    repo.pushUndoSnapshot();
                    p.clips.remove(selectedClipIndex);
                    selectedClipIndex = Math.max(0, selectedClipIndex - 1);
                    repo.autoSaveActive();
                    reloadPlayerPlaylist();
                    refreshInspector();
                }
            }
        });

        btnToolCrop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                repo.pushUndoSnapshot();
                clip.cropRatio = nextOption(CROPS, clip.cropRatio);
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        btnToolRotate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                repo.pushUndoSnapshot();
                clip.rotationDegrees = (clip.rotationDegrees + 90) % 360;
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        btnToolSpeed.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleContextMode(MODE_SPEED);
            }
        });

        btnToolVolume.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleContextMode(MODE_VOLUME);
            }
        });

        btnToolFilter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                repo.pushUndoSnapshot();
                p.filterPreset = nextOption(FILTERS, p.filterPreset);
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        btnToolTransition.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                repo.pushUndoSnapshot();
                p.transitionPreset = nextOption(TRANSITIONS, p.transitionPreset);
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        sbContextValue.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                VideoClipItem clip = getSelectedClip();
                if (activeContextMode == MODE_TRIM && clip != null) {
                    clip.trimEndMs = Math.max(clip.trimStartMs + 500L, progress);
                    tvContextLabel.setText(tm.get("trim") + ": " + MediaInfoHelper.formatTime(clip.trimEndMs));
                    timelineView.setProject(repo.getActiveProject(), selectedClipIndex, player != null ? player.getCurrentPosition() : 0L);
                } else if (activeContextMode == MODE_SPEED && clip != null) {
                    float spd = Math.max(0.25f, (progress + 25) / 100f);
                    clip.speed = spd;
                    tvContextLabel.setText(tm.get("speed") + ": " + String.format(java.util.Locale.US, "%.2fx", spd));
                    if (player != null) {
                        player.setPlaybackParameters(new PlaybackParameters(spd));
                    }
                } else if (activeContextMode == MODE_VOLUME && clip != null) {
                    float vol = progress / 100f;
                    clip.volume = vol;
                    clip.muted = vol < 0.02f;
                    tvContextLabel.setText(tm.get("volume") + ": " + progress + "%");
                    if (player != null) {
                        player.setVolume(vol);
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                repo.pushUndoSnapshot();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                repo.autoSaveActive();
                if (activeContextMode == MODE_TRIM) reloadPlayerPlaylist();
                refreshInspector();
            }
        });

        timelineView.setListener(new TimelineView.OnTimelineInteractionListener() {
            @Override
            public void onPlayheadScrubbed(long positionMs) {
                if (player != null && !repo.getActiveProject().clips.isEmpty()) {
                    player.seekTo(positionMs);
                }
                overlayLayout.renderProject(repo.getActiveProject(), positionMs, false);
            }

            @Override
            public void onClipSelected(int clipIndex) {
                selectedClipIndex = clipIndex;
                refreshInspector();
            }

            @Override
            public void onClipTrimAdjusted(int clipIndex, long trimStartMs, long trimEndMs) {
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        overlayLayout.setOverlayListener(new OverlayPreviewLayout.OverlayListener() {
            @Override
            public void onTextLayerChanged(TextLayerItem item) {
                repo.autoSaveActive();
            }

            @Override
            public void onImageLayerChanged(ImageLayerItem item) {
                repo.autoSaveActive();
            }
        });
    }

    private void toggleContextMode(int mode) {
        if (activeContextMode == mode) {
            activeContextMode = MODE_NONE;
            contextBar.setVisibility(View.GONE);
        } else {
            activeContextMode = mode;
            contextBar.setVisibility(View.VISIBLE);
            refreshContextSlider();
        }
    }

    private void refreshContextSlider() {
        VideoClipItem clip = getSelectedClip();
        if (clip == null) {
            contextBar.setVisibility(View.GONE);
            return;
        }
        updatingUi = true;
        if (activeContextMode == MODE_TRIM) {
            sbContextValue.setMax((int) Math.max(1000L, clip.durationMs));
            sbContextValue.setProgress((int) Math.min(clip.durationMs, clip.trimEndMs));
            tvContextLabel.setText(tm.get("trim") + ": " + MediaInfoHelper.formatTime(clip.trimEndMs));
        } else if (activeContextMode == MODE_SPEED) {
            sbContextValue.setMax(275);
            sbContextValue.setProgress(Math.max(0, Math.min(275, (int) (clip.speed * 100f) - 25)));
            tvContextLabel.setText(tm.get("speed") + ": " + String.format(java.util.Locale.US, "%.2fx", clip.speed));
        } else if (activeContextMode == MODE_VOLUME) {
            sbContextValue.setMax(100);
            sbContextValue.setProgress(clip.muted ? 0 : Math.round(clip.volume * 100f));
            tvContextLabel.setText(tm.get("volume") + ": " + sbContextValue.getProgress() + "%");
        }
        updatingUi = false;
    }

    private void reloadPlayerPlaylist() {
        if (player == null) return;
        EditorProject p = repo.getActiveProject();
        player.clearMediaItems();
        for (int i = 0; i < p.clips.size(); i++) {
            VideoClipItem clip = p.clips.get(i);
            MediaItem mi = new MediaItem.Builder()
                    .setUri(Uri.parse(clip.uriString))
                    .setClippingConfiguration(new MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.trimStartMs)
                            .setEndPositionMs(Math.max(clip.trimStartMs + 300L, clip.trimEndMs))
                            .build())
                    .build();
            player.addMediaItem(mi);
        }
        if (!p.clips.isEmpty()) {
            player.prepare();
        }
    }

    private void refreshInspector() {
        EditorProject p = repo.getActiveProject();
        tvTitle.setText(p.title);
        btnToolFilter.setText(tm.get("filter") + ": " + p.filterPreset);
        btnToolTransition.setText(tm.get("transitions") + ": " + p.transitionPreset);

        VideoClipItem clip = getSelectedClip();
        if (clip != null) {
            btnToolCrop.setText(tm.get("crop") + ": " + clip.cropRatio);
            playerView.setRotation((float) clip.rotationDegrees);
            playerView.setScaleX(clip.flipHorizontal ? -1f : 1f);
        } else {
            btnToolCrop.setText(tm.get("crop"));
        }

        if (activeContextMode != MODE_NONE) {
            refreshContextSlider();
        }
        timelineView.setProject(p, selectedClipIndex, player != null ? player.getCurrentPosition() : 0L);
        overlayLayout.renderProject(p, 0L, false);
    }

    private VideoClipItem getSelectedClip() {
        EditorProject p = repo.getActiveProject();
        if (p.clips.isEmpty()) return null;
        if (selectedClipIndex < 0 || selectedClipIndex >= p.clips.size()) {
            selectedClipIndex = 0;
        }
        return p.clips.get(selectedClipIndex);
    }

    private String nextOption(String[] options, String current) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(current)) {
                return options[(i + 1) % options.length];
            }
        }
        return options[0];
    }

    private void openSubScreen(Class<?> cls) {
        startActivity(new Intent(this, cls));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
