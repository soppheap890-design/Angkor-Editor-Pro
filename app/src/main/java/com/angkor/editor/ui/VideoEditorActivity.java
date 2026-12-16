package com.angkor.editor.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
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

    private TranslationManager tm;
    private ProjectRepository repo;
    private ExoPlayer player;
    private PlayerView playerView;
    private OverlayPreviewLayout overlayLayout;
    private TimelineView timelineView;

    private TextView tvTitle;
    private TextView tvTimecode;
    private TextView tvTrimInfo;
    private TextView tvSpeedInfo;
    private TextView tvBrightnessInfo;
    private Button btnPlayPause;
    private Button btnCycleFilter;
    private Button btnCycleTransition;
    private Button btnCycleCrop;
    private SeekBar sbTrimEnd;
    private SeekBar sbSpeed;
    private SeekBar sbBrightness;
    private SeekBar sbContrast;
    private SeekBar sbSaturation;

    private int selectedClipIndex = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean updatingUi = false;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (player != null) {
                long pos = Math.max(0L, player.getCurrentPosition());
                long dur = Math.max(1L, repo.getActiveProject().getTotalDurationMs());
                tvTimecode.setText(MediaInfoHelper.formatTime(pos) + " / " + MediaInfoHelper.formatTime(dur));
                timelineView.setPlayheadMs(pos);
                overlayLayout.renderProject(repo.getActiveProject(), pos, player.isPlaying());
            }
            handler.postDelayed(this, 200L);
        }
    };

    private final ActivityResultLauncher<PickVisualMediaRequest> multiVideoPicker =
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
        wireListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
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
        playerView = findViewById(R.id.editor_player_view);
        overlayLayout = findViewById(R.id.editor_overlay_layout);
        timelineView = findViewById(R.id.editor_timeline_view);
        tvTitle = findViewById(R.id.tv_editor_title);
        tvTimecode = findViewById(R.id.tv_editor_timecode);
        tvTrimInfo = findViewById(R.id.tv_trim_info);
        tvSpeedInfo = findViewById(R.id.tv_speed_info);
        tvBrightnessInfo = findViewById(R.id.tv_brightness_info);
        btnPlayPause = findViewById(R.id.btn_editor_play_pause);
        btnCycleFilter = findViewById(R.id.btn_cycle_filter);
        btnCycleTransition = findViewById(R.id.btn_cycle_transition);
        btnCycleCrop = findViewById(R.id.btn_cycle_crop);
        sbTrimEnd = findViewById(R.id.sb_trim_end);
        sbSpeed = findViewById(R.id.sb_clip_speed);
        sbBrightness = findViewById(R.id.sb_brightness);
        sbContrast = findViewById(R.id.sb_contrast);
        sbSaturation = findViewById(R.id.sb_saturation);
    }

    @OptIn(markerClass = UnstableApi.class)
    private void initPlayer() {
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        playerView.setUseController(false);
    }

    private void wireListeners() {
        findViewById(R.id.btn_editor_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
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
                startActivity(new Intent(VideoEditorActivity.this, ExportActivity.class));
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

        findViewById(R.id.btn_import_clip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                multiVideoPicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                        .build());
            }
        });

        findViewById(R.id.btn_split_clip).setOnClickListener(new View.OnClickListener() {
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

        findViewById(R.id.btn_rotate_clip).setOnClickListener(new View.OnClickListener() {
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

        findViewById(R.id.btn_flip_clip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                repo.pushUndoSnapshot();
                clip.flipHorizontal = !clip.flipHorizontal;
                playerView.setScaleX(clip.flipHorizontal ? -1f : 1f);
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        findViewById(R.id.btn_mute_clip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                repo.pushUndoSnapshot();
                clip.muted = !clip.muted;
                player.setVolume(clip.muted ? 0f : repo.getActiveProject().videoVolume);
                repo.autoSaveActive();
                Toast.makeText(VideoEditorActivity.this, clip.muted ? tm.get("mute") : tm.get("volume"), Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_reverse_clip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                repo.pushUndoSnapshot();
                clip.reverseFlag = !clip.reverseFlag;
                repo.autoSaveActive();
                Toast.makeText(VideoEditorActivity.this, tm.get("reverse") + ": " + clip.reverseFlag, Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_delete_clip).setOnClickListener(new View.OnClickListener() {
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

        findViewById(R.id.btn_open_text_editor).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(VideoEditorActivity.this, TextEditorActivity.class));
            }
        });
        findViewById(R.id.btn_open_audio_editor).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(VideoEditorActivity.this, AudioEditorActivity.class));
            }
        });
        findViewById(R.id.btn_open_image_editor).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(VideoEditorActivity.this, ImageEditorActivity.class));
            }
        });

        btnCycleFilter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                repo.pushUndoSnapshot();
                p.filterPreset = nextOption(FILTERS, p.filterPreset);
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        btnCycleTransition.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                repo.pushUndoSnapshot();
                p.transitionPreset = nextOption(TRANSITIONS, p.transitionPreset);
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        btnCycleCrop.setOnClickListener(new View.OnClickListener() {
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

        sbTrimEnd.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                clip.trimEndMs = Math.max(clip.trimStartMs + 500L, progress);
                tvTrimInfo.setText(tm.get("trim") + ": " + MediaInfoHelper.formatTime(clip.trimEndMs));
                timelineView.setProject(repo.getActiveProject(), selectedClipIndex, player != null ? player.getCurrentPosition() : 0L);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                repo.pushUndoSnapshot();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                repo.autoSaveActive();
                reloadPlayerPlaylist();
            }
        });

        sbSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                VideoClipItem clip = getSelectedClip();
                if (clip == null) return;
                float spd = Math.max(0.25f, (progress + 25) / 100f);
                clip.speed = spd;
                tvSpeedInfo.setText(tm.get("speed") + ": " + String.format(java.util.Locale.US, "%.2fx", spd));
                if (player != null) {
                    player.setPlaybackParameters(new PlaybackParameters(spd));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                repo.pushUndoSnapshot();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                repo.autoSaveActive();
                refreshInspector();
            }
        });

        SeekBar.OnSeekBarChangeListener colorListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                EditorProject p = repo.getActiveProject();
                p.brightness = (sbBrightness.getProgress() - 50) / 100f;
                p.contrast = 0.5f + (sbContrast.getProgress() / 100f);
                p.saturation = sbSaturation.getProgress() / 100f;
                tvBrightnessInfo.setText(tm.get("brightness") + " " + String.format(java.util.Locale.US, "%.2f", p.brightness)
                        + " | " + tm.get("contrast") + " " + String.format(java.util.Locale.US, "%.2f", p.contrast)
                        + " | " + tm.get("saturation") + " " + String.format(java.util.Locale.US, "%.2f", p.saturation));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                repo.pushUndoSnapshot();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                repo.autoSaveActive();
            }
        };
        sbBrightness.setOnSeekBarChangeListener(colorListener);
        sbContrast.setOnSeekBarChangeListener(colorListener);
        sbSaturation.setOnSeekBarChangeListener(colorListener);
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
        updatingUi = true;
        EditorProject p = repo.getActiveProject();
        tvTitle.setText(p.title);
        btnCycleFilter.setText("Filter: " + p.filterPreset);
        btnCycleTransition.setText(tm.get("transitions") + ": " + p.transitionPreset);

        VideoClipItem clip = getSelectedClip();
        if (clip != null) {
            sbTrimEnd.setMax((int) Math.max(1000L, clip.durationMs));
            sbTrimEnd.setProgress((int) Math.min(clip.durationMs, clip.trimEndMs));
            tvTrimInfo.setText(tm.get("trim") + ": " + MediaInfoHelper.formatTime(clip.trimEndMs));
            sbSpeed.setProgress(Math.max(0, Math.min(300, (int) (clip.speed * 100f) - 25)));
            tvSpeedInfo.setText(tm.get("speed") + ": " + String.format(java.util.Locale.US, "%.2fx", clip.speed));
            btnCycleCrop.setText(tm.get("crop") + ": " + clip.cropRatio);
            playerView.setRotation((float) clip.rotationDegrees);
            playerView.setScaleX(clip.flipHorizontal ? -1f : 1f);
        } else {
            btnCycleCrop.setText(tm.get("crop") + ": ORIGINAL");
        }

        sbBrightness.setProgress(Math.max(0, Math.min(100, (int) ((p.brightness + 0.5f) * 100f))));
        sbContrast.setProgress(Math.max(0, Math.min(130, (int) ((p.contrast - 0.5f) * 100f))));
        sbSaturation.setProgress(Math.max(0, Math.min(200, (int) (p.saturation * 100f))));
        timelineView.setProject(p, selectedClipIndex, player != null ? player.getCurrentPosition() : 0L);
        overlayLayout.renderProject(p, 0L, false);
        updatingUi = false;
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
}
