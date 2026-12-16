package com.angkor.editor.ui;

import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.ColorFilterHelper;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;
import com.angkor.editor.util.WindowInsetsHelper;
import com.angkor.editor.view.IosSwitchView;
import com.angkor.editor.view.OverlayPreviewLayout;
import com.angkor.editor.view.TimelineView;
import com.example.R;

import java.util.List;

public class EditorActivity extends AppCompatActivity {

    private View rootView;
    private EditorProject project;
    private int selectedClipIndex = 0;
    private String activeTool = "";

    private ExoPlayer exoPlayer;
    private MediaPlayer musicPlayer;
    private MediaPlayer voicePlayer;

    private TextureView texturePreview;
    private ImageView ivImageClipPreview;
    private View fallbackTintView;
    private FrameLayout aspectContainer;
    private OverlayPreviewLayout overlayStage;
    private TimelineView timelineView;

    private ImageButton btnPlayPause;
    private TextView tvTitle;
    private TextView tvClipBadge;
    private TextView tvTimecode;
    private TextView tvFilterTag;

    private View inspectorPanel;
    private View subTrim;
    private View subCrop;
    private View subSpeed;
    private View subVolume;
    private View subClips;

    private SeekBar seekTrimStart;
    private SeekBar seekTrimEnd;
    private TextView tvTrimRange;
    private SeekBar seekSpeed;
    private TextView tvSpeedValue;
    private SeekBar seekVolume;
    private TextView tvVolumeValue;
    private IosSwitchView switchClipAudio;
    private TextView tvRotateLabel;
    private LinearLayout aspectChipsContainer;

    private boolean isPlaying = false;
    private long timelinePosMs = 0L;
    private long lastTickMs = 0L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<PickVisualMediaRequest> addClipLauncher;

    private final Runnable playbackTicker = new Runnable() {
        @Override
        public void run() {
            if (!isPlaying || project == null || project.clips.isEmpty()) {
                return;
            }
            long now = System.currentTimeMillis();
            long delta = Math.max(16L, now - lastTickMs);
            lastTickMs = now;

            VideoClipItem clip = getActiveClip();
            if (clip != null && !clip.isImageClip && exoPlayer != null) {
                long clipStartGlobal = getClipStartGlobalMs(selectedClipIndex);
                long posInTrimmed = Math.max(0L, exoPlayer.getCurrentPosition() - clip.trimStartMs);
                long scaledPos = (long) (posInTrimmed / Math.max(0.25f, clip.speed));
                timelinePosMs = clipStartGlobal + scaledPos;

                if (exoPlayer.getCurrentPosition() >= clip.trimEndMs - 30L) {
                    advanceOrLoop();
                }
            } else {
                timelinePosMs += delta;
                long clipEndGlobal = getClipStartGlobalMs(selectedClipIndex) + (clip != null ? clip.getEffectiveDurationMs() : 0L);
                if (timelinePosMs >= clipEndGlobal) {
                    advanceOrLoop();
                }
            }

            timelineView.setCurrentPositionMs(timelinePosMs);
            overlayStage.setCurrentTimeMs(timelinePosMs);
            updateTimecodeDisplay();
            handler.postDelayed(this, 45L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);
        rootView = findViewById(R.id.editor_root);
        WindowInsetsHelper.enableDarkEdgeToEdge(this, rootView);

        project = ProjectRepository.getInstance().getActiveProject();
        initAddClipPicker();
        initViews();
        initExoPlayer();
        bindProjectUI();
        applyLanguage();
        loadClipAt(0, 0L);
    }

    private void initAddClipPicker() {
        addClipLauncher = registerForActivityResult(
                new ActivityResultContracts.PickMultipleVisualMedia(6),
                new ActivityResultCallback<List<Uri>>() {
                    @Override
                    public void onActivityResult(List<Uri> uris) {
                        if (uris != null && !uris.isEmpty()) {
                            for (int i = 0; i < uris.size(); i++) {
                                Uri u = uris.get(i);
                                try {
                                    getContentResolver().takePersistableUriPermission(
                                            u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                } catch (Exception ignored) {
                                }
                                long dur = VideoUtils.queryMediaDurationMs(EditorActivity.this, u);
                                String name = VideoUtils.queryDisplayName(EditorActivity.this, u);
                                project.clips.add(new VideoClipItem(u.toString(), name, dur, false));
                            }
                            autoSaveIfNeeded();
                            bindProjectUI();
                            Toast.makeText(EditorActivity.this,
                                    TranslationManager.format(EditorActivity.this, "msg_added_clips", uris.size()),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    private void initViews() {
        texturePreview = findViewById(R.id.texture_video_preview);
        ivImageClipPreview = findViewById(R.id.iv_image_clip_preview);
        fallbackTintView = findViewById(R.id.view_filter_fallback_tint);
        aspectContainer = findViewById(R.id.preview_aspect_container);
        overlayStage = findViewById(R.id.editor_overlay_stage);
        overlayStage.setInteractive(false);
        timelineView = findViewById(R.id.timeline_view);

        btnPlayPause = findViewById(R.id.btn_play_pause);
        tvTitle = findViewById(R.id.tv_editor_title);
        tvClipBadge = findViewById(R.id.tv_editor_clip_badge);
        tvTimecode = findViewById(R.id.tv_timecode);
        tvFilterTag = findViewById(R.id.tv_preview_filter_tag);

        inspectorPanel = findViewById(R.id.panel_tool_inspector);
        subTrim = findViewById(R.id.subpanel_trim);
        subCrop = findViewById(R.id.subpanel_crop);
        subSpeed = findViewById(R.id.subpanel_speed);
        subVolume = findViewById(R.id.subpanel_volume);
        subClips = findViewById(R.id.subpanel_clips);

        seekTrimStart = findViewById(R.id.seek_trim_start);
        seekTrimEnd = findViewById(R.id.seek_trim_end);
        tvTrimRange = findViewById(R.id.tv_trim_range);
        seekSpeed = findViewById(R.id.seek_speed);
        tvSpeedValue = findViewById(R.id.tv_speed_value);
        seekVolume = findViewById(R.id.seek_clip_volume);
        tvVolumeValue = findViewById(R.id.tv_volume_value);
        switchClipAudio = findViewById(R.id.switch_clip_audio);
        tvRotateLabel = findViewById(R.id.tv_rotate_label);
        aspectChipsContainer = findViewById(R.id.container_aspect_chips);

        findViewById(R.id.btn_editor_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_editor_export).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EditorActivity.this);
                pausePlayback();
                autoSaveIfNeeded();
                startActivity(new Intent(EditorActivity.this, ExportActivity.class));
            }
        });

        btnPlayPause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EditorActivity.this);
                if (isPlaying) {
                    pausePlayback();
                } else {
                    startPlayback();
                }
            }
        });

        findViewById(R.id.btn_open_audio_page).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EditorActivity.this);
                pausePlayback();
                startActivity(new Intent(EditorActivity.this, AudioActivity.class));
            }
        });

        findViewById(R.id.btn_open_effects_page).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EditorActivity.this);
                pausePlayback();
                startActivity(new Intent(EditorActivity.this, EffectsActivity.class));
            }
        });

        timelineView.setOnTimelineInteractionListener(new TimelineView.OnTimelineInteractionListener() {
            @Override
            public void onSeekRequested(long timelinePositionMs) {
                seekGlobal(timelinePositionMs);
            }

            @Override
            public void onClipSelected(int clipIndex) {
                selectedClipIndex = clipIndex;
                timelineView.setSelectedClipIndex(clipIndex);
                updateInspectorValues();
                updateClipBadge();
            }
        });

        setupDockListeners();
        setupToolControls();
    }

    private void applyLanguage() {
        ((TextView) findViewById(R.id.tv_btn_editor_export)).setText(TranslationManager.get(this, "editor_export"));
        ((TextView) findViewById(R.id.tv_btn_open_audio)).setText(TranslationManager.get(this, "editor_audio"));
        ((TextView) findViewById(R.id.tv_btn_open_effects)).setText(TranslationManager.get(this, "editor_effects"));

        ((TextView) findViewById(R.id.tv_trim_header)).setText(TranslationManager.get(this, "trim_header"));
        ((TextView) findViewById(R.id.tv_trim_start_label)).setText(TranslationManager.get(this, "trim_start"));
        ((TextView) findViewById(R.id.tv_trim_end_label)).setText(TranslationManager.get(this, "trim_end"));
        ((TextView) findViewById(R.id.tv_crop_header)).setText(TranslationManager.get(this, "crop_header"));
        ((TextView) findViewById(R.id.tv_speed_header)).setText(TranslationManager.get(this, "speed_header"));
        ((TextView) findViewById(R.id.tv_volume_header)).setText(TranslationManager.get(this, "volume_header"));
        ((TextView) findViewById(R.id.tv_clips_header)).setText(TranslationManager.get(this, "clips_header"));

        ((TextView) findViewById(R.id.btn_move_clip_up)).setText(TranslationManager.get(this, "btn_earlier"));
        ((TextView) findViewById(R.id.btn_move_clip_down)).setText(TranslationManager.get(this, "btn_later"));
        ((TextView) findViewById(R.id.btn_remove_clip)).setText(TranslationManager.get(this, "btn_delete"));

        ((TextView) findViewById(R.id.tv_dock_add_clip)).setText(TranslationManager.get(this, "editor_add_clip"));
        ((TextView) findViewById(R.id.tv_dock_trim)).setText(TranslationManager.get(this, "editor_trim"));
        ((TextView) findViewById(R.id.tv_dock_split)).setText(TranslationManager.get(this, "editor_split"));
        ((TextView) findViewById(R.id.tv_dock_merge)).setText(TranslationManager.get(this, "editor_merge"));
        ((TextView) findViewById(R.id.tv_dock_crop)).setText(TranslationManager.get(this, "editor_crop"));
        ((TextView) findViewById(R.id.tv_dock_speed)).setText(TranslationManager.get(this, "editor_speed"));
        ((TextView) findViewById(R.id.tv_dock_volume)).setText(TranslationManager.get(this, "editor_volume"));

        updateClipBadge();
        updateInspectorValues();
        timelineView.invalidate();
        TranslationManager.applyAdaptiveFonts(this, rootView);
    }

    private void setupDockListeners() {
        findViewById(R.id.dock_add_clip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EditorActivity.this);
                addClipLauncher.launch(
                        new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                                .build()
                );
            }
        });

        findViewById(R.id.dock_trim).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleToolPanel("trim");
            }
        });

        findViewById(R.id.dock_split).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EditorActivity.this);
                splitActiveClipAtPlayhead();
            }
        });

        findViewById(R.id.dock_merge).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleToolPanel("clips");
            }
        });

        findViewById(R.id.dock_crop).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleToolPanel("crop");
            }
        });

        findViewById(R.id.dock_speed).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleToolPanel("speed");
            }
        });

        findViewById(R.id.dock_volume).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleToolPanel("volume");
            }
        });
    }

    private void setupToolControls() {
        seekTrimStart.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                VideoClipItem clip = getActiveClip();
                if (clip == null) return;
                long candidate = (long) ((progress / 1000f) * clip.originalDurationMs);
                clip.trimStartMs = Math.min(candidate, clip.trimEndMs - 400L);
                updateTrimDisplay();
                timelineView.invalidate();
                updateTimecodeDisplay();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                pausePlayback();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                VideoClipItem clip = getActiveClip();
                if (clip != null && exoPlayer != null && !clip.isImageClip) {
                    exoPlayer.seekTo(clip.trimStartMs);
                }
                autoSaveIfNeeded();
            }
        });

        seekTrimEnd.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                VideoClipItem clip = getActiveClip();
                if (clip == null) return;
                long candidate = (long) ((progress / 1000f) * clip.originalDurationMs);
                clip.trimEndMs = Math.max(candidate, clip.trimStartMs + 400L);
                updateTrimDisplay();
                timelineView.invalidate();
                updateTimecodeDisplay();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                pausePlayback();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSaveIfNeeded();
            }
        });

        findViewById(R.id.btn_rotate_90).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EditorActivity.this);
                VideoClipItem clip = getActiveClip();
                if (clip != null) {
                    clip.rotationDegrees = (clip.rotationDegrees + 90) % 360;
                    applyPreviewTransform();
                    updateInspectorValues();
                    autoSaveIfNeeded();
                }
            }
        });

        String[] ratios = new String[]{"Original", "16:9", "9:16", "1:1", "4:5"};
        for (int i = 0; i < ratios.length; i++) {
            final String ratio = ratios[i];
            TextView chip = new TextView(this);
            chip.setText(ratio);
            chip.setTextSize(12.5f);
            chip.setTextColor(0xFFFFFFFF);
            chip.setGravity(Gravity.CENTER);
            int padH = (int) (14 * getResources().getDisplayMetrics().density);
            int padV = (int) (8 * getResources().getDisplayMetrics().density);
            chip.setPadding(padH, padV, padH, padV);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) (8 * getResources().getDisplayMetrics().density));
            chip.setLayoutParams(lp);
            chip.setTag(ratio);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    VideoUtils.performHaptic(EditorActivity.this);
                    project.aspectRatio = ratio;
                    refreshAspectChips();
                    applyAspectContainerSize();
                    autoSaveIfNeeded();
                }
            });
            aspectChipsContainer.addView(chip);
        }

        seekSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float speed = 0.25f + (progress * 0.25f);
                VideoClipItem clip = getActiveClip();
                if (clip != null && fromUser) {
                    clip.speed = speed;
                    if (exoPlayer != null) {
                        exoPlayer.setPlaybackParameters(new PlaybackParameters(speed));
                    }
                    timelineView.invalidate();
                    updateTimecodeDisplay();
                }
                tvSpeedValue.setText(String.format(java.util.Locale.US, "%.2fx", speed));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSaveIfNeeded();
            }
        });

        seekVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                VideoClipItem clip = getActiveClip();
                if (clip != null && fromUser) {
                    clip.volume = progress / 100f;
                    clip.muted = (progress == 0);
                    switchClipAudio.setChecked(!clip.muted, false);
                    applyClipVolume();
                }
                tvVolumeValue.setText(progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSaveIfNeeded();
            }
        });

        switchClipAudio.setActiveColor(0xFF287BFF);
        switchClipAudio.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                VideoClipItem clip = getActiveClip();
                if (clip != null) {
                    clip.muted = !isChecked;
                    applyClipVolume();
                    autoSaveIfNeeded();
                }
            }
        });

        findViewById(R.id.btn_move_clip_up).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedClipIndex > 0) {
                    VideoClipItem moved = project.clips.remove(selectedClipIndex);
                    selectedClipIndex--;
                    project.clips.add(selectedClipIndex, moved);
                    bindProjectUI();
                    loadClipAt(selectedClipIndex, 0L);
                    autoSaveIfNeeded();
                }
            }
        });

        findViewById(R.id.btn_move_clip_down).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedClipIndex < project.clips.size() - 1) {
                    VideoClipItem moved = project.clips.remove(selectedClipIndex);
                    selectedClipIndex++;
                    project.clips.add(selectedClipIndex, moved);
                    bindProjectUI();
                    loadClipAt(selectedClipIndex, 0L);
                    autoSaveIfNeeded();
                }
            }
        });

        findViewById(R.id.btn_remove_clip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (project.clips.size() <= 1) {
                    Toast.makeText(EditorActivity.this,
                            TranslationManager.get(EditorActivity.this, "msg_keep_one_clip"),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                project.clips.remove(selectedClipIndex);
                selectedClipIndex = Math.max(0, Math.min(selectedClipIndex, project.clips.size() - 1));
                bindProjectUI();
                loadClipAt(selectedClipIndex, 0L);
                autoSaveIfNeeded();
            }
        });
    }

    private void toggleToolPanel(String toolName) {
        VideoUtils.performHaptic(this);
        if (toolName.equals(activeTool)) {
            activeTool = "";
            inspectorPanel.setVisibility(View.GONE);
            return;
        }
        activeTool = toolName;
        inspectorPanel.setVisibility(View.VISIBLE);
        subTrim.setVisibility("trim".equals(toolName) ? View.VISIBLE : View.GONE);
        subCrop.setVisibility("crop".equals(toolName) ? View.VISIBLE : View.GONE);
        subSpeed.setVisibility("speed".equals(toolName) ? View.VISIBLE : View.GONE);
        subVolume.setVisibility("volume".equals(toolName) ? View.VISIBLE : View.GONE);
        subClips.setVisibility("clips".equals(toolName) ? View.VISIBLE : View.GONE);
        updateInspectorValues();
    }

    private void splitActiveClipAtPlayhead() {
        VideoClipItem clip = getActiveClip();
        if (clip == null) {
            return;
        }
        long clipGlobalStart = getClipStartGlobalMs(selectedClipIndex);
        long offsetEffective = timelinePosMs - clipGlobalStart;
        long splitSourcePos = clip.trimStartMs + (long) (offsetEffective * clip.speed);

        if (splitSourcePos <= clip.trimStartMs + 350L || splitSourcePos >= clip.trimEndMs - 350L) {
            splitSourcePos = (clip.trimStartMs + clip.trimEndMs) / 2L;
        }
        if (clip.getTrimmedDurationMs() < 800L) {
            Toast.makeText(this,
                    TranslationManager.get(this, "msg_clip_too_short"),
                    Toast.LENGTH_SHORT).show();
            return;
        }

        VideoClipItem secondPart = clip.copy();
        secondPart.displayName = clip.displayName + " (2)";
        secondPart.trimStartMs = splitSourcePos;
        clip.trimEndMs = splitSourcePos;

        project.clips.add(selectedClipIndex + 1, secondPart);
        bindProjectUI();
        autoSaveIfNeeded();
        Toast.makeText(this,
                TranslationManager.get(this, "msg_split_done"),
                Toast.LENGTH_SHORT).show();
    }

    private void initExoPlayer() {
        exoPlayer = new ExoPlayer.Builder(this).build();
        exoPlayer.setVideoTextureView(texturePreview);
        exoPlayer.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_ENDED && isPlaying) {
                    advanceOrLoop();
                }
            }
        });
    }

    private void bindProjectUI() {
        tvTitle.setText(project.title);
        tvFilterTag.setText(project.filterPreset);
        timelineView.setProject(project);
        timelineView.setSelectedClipIndex(selectedClipIndex);
        overlayStage.setCurrentTimeMs(timelinePosMs);
        overlayStage.bindProject(project);
        refreshAspectChips();
        applyAspectContainerSize();
        updateClipBadge();
        updateInspectorValues();
        updateTimecodeDisplay();
        ColorFilterHelper.applyToPreviewView(texturePreview, fallbackTintView, project);
    }

    private void loadClipAt(int index, long localOffsetMs) {
        if (project.clips.isEmpty()) {
            return;
        }
        selectedClipIndex = Math.max(0, Math.min(index, project.clips.size() - 1));
        timelineView.setSelectedClipIndex(selectedClipIndex);
        VideoClipItem clip = project.clips.get(selectedClipIndex);
        updateClipBadge();
        updateInspectorValues();
        applyPreviewTransform();

        if (clip.isImageClip) {
            if (exoPlayer != null) {
                exoPlayer.pause();
            }
            texturePreview.setVisibility(View.GONE);
            ivImageClipPreview.setVisibility(View.VISIBLE);
            ivImageClipPreview.setImageURI(Uri.parse(clip.uriString));
        } else {
            ivImageClipPreview.setVisibility(View.GONE);
            texturePreview.setVisibility(View.VISIBLE);
            if (exoPlayer != null) {
                MediaItem item = MediaItem.fromUri(Uri.parse(clip.uriString));
                exoPlayer.setMediaItem(item);
                exoPlayer.prepare();
                long targetSourceMs = clip.trimStartMs + (long) (localOffsetMs * clip.speed);
                exoPlayer.seekTo(Math.max(clip.trimStartMs, Math.min(clip.trimEndMs, targetSourceMs)));
                exoPlayer.setPlaybackParameters(new PlaybackParameters(clip.speed));
                applyClipVolume();
                if (isPlaying) {
                    exoPlayer.play();
                }
            }
        }
    }

    private void seekGlobal(long globalMs) {
        timelinePosMs = Math.max(0L, Math.min(project.getTotalDurationMs(), globalMs));
        long acc = 0L;
        for (int i = 0; i < project.clips.size(); i++) {
            long dur = project.clips.get(i).getEffectiveDurationMs();
            if (timelinePosMs <= acc + dur || i == project.clips.size() - 1) {
                long localEffective = Math.max(0L, timelinePosMs - acc);
                if (i != selectedClipIndex) {
                    loadClipAt(i, localEffective);
                } else {
                    VideoClipItem clip = project.clips.get(i);
                    if (!clip.isImageClip && exoPlayer != null) {
                        exoPlayer.seekTo(clip.trimStartMs + (long) (localEffective * clip.speed));
                    }
                }
                break;
            }
            acc += dur;
        }
        seekSecondaryAudio(timelinePosMs);
        overlayStage.setCurrentTimeMs(timelinePosMs);
        updateTimecodeDisplay();
    }

    private void advanceOrLoop() {
        if (selectedClipIndex + 1 < project.clips.size()) {
            selectedClipIndex++;
            timelinePosMs = getClipStartGlobalMs(selectedClipIndex);
            loadClipAt(selectedClipIndex, 0L);
        } else {
            selectedClipIndex = 0;
            timelinePosMs = 0L;
            pausePlayback();
            loadClipAt(0, 0L);
            timelineView.setCurrentPositionMs(0L);
            overlayStage.setCurrentTimeMs(0L);
            updateTimecodeDisplay();
        }
    }

    private void startPlayback() {
        if (project.clips.isEmpty()) {
            return;
        }
        isPlaying = true;
        btnPlayPause.setImageResource(R.drawable.ic_pause);
        VideoClipItem clip = getActiveClip();
        if (clip != null && !clip.isImageClip && exoPlayer != null) {
            exoPlayer.setPlaybackParameters(new PlaybackParameters(clip.speed));
            applyClipVolume();
            exoPlayer.play();
        }
        startSecondaryAudio();
        lastTickMs = System.currentTimeMillis();
        handler.removeCallbacks(playbackTicker);
        handler.post(playbackTicker);
    }

    private void pausePlayback() {
        isPlaying = false;
        btnPlayPause.setImageResource(R.drawable.ic_play);
        handler.removeCallbacks(playbackTicker);
        if (exoPlayer != null) {
            exoPlayer.pause();
        }
        pauseSecondaryAudio();
    }

    private void startSecondaryAudio() {
        try {
            if (project.musicUriString != null && !project.musicUriString.isEmpty()) {
                if (musicPlayer == null) {
                    musicPlayer = new MediaPlayer();
                    musicPlayer.setDataSource(this, Uri.parse(project.musicUriString));
                    musicPlayer.setLooping(project.musicLoop);
                    musicPlayer.prepare();
                }
                musicPlayer.setVolume(project.musicVolume, project.musicVolume);
                if (musicPlayer.getDuration() > 0) {
                    musicPlayer.seekTo((int) (timelinePosMs % musicPlayer.getDuration()));
                }
                musicPlayer.start();
            }
        } catch (Exception ignored) {
        }
        try {
            if (project.voiceUriString != null && !project.voiceUriString.isEmpty()) {
                if (voicePlayer == null) {
                    voicePlayer = new MediaPlayer();
                    voicePlayer.setDataSource(this, Uri.parse(project.voiceUriString));
                    voicePlayer.prepare();
                }
                voicePlayer.setVolume(project.voiceVolume, project.voiceVolume);
                if (timelinePosMs < voicePlayer.getDuration()) {
                    voicePlayer.seekTo((int) timelinePosMs);
                    voicePlayer.start();
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void pauseSecondaryAudio() {
        if (musicPlayer != null && musicPlayer.isPlaying()) {
            musicPlayer.pause();
        }
        if (voicePlayer != null && voicePlayer.isPlaying()) {
            voicePlayer.pause();
        }
    }

    private void seekSecondaryAudio(long globalMs) {
        try {
            if (musicPlayer != null && musicPlayer.getDuration() > 0) {
                musicPlayer.seekTo((int) (globalMs % musicPlayer.getDuration()));
            }
            if (voicePlayer != null && globalMs < voicePlayer.getDuration()) {
                voicePlayer.seekTo((int) globalMs);
            }
        } catch (Exception ignored) {
        }
    }

    private void releaseSecondaryAudio() {
        if (musicPlayer != null) {
            try {
                musicPlayer.release();
            } catch (Exception ignored) {
            }
            musicPlayer = null;
        }
        if (voicePlayer != null) {
            try {
                voicePlayer.release();
            } catch (Exception ignored) {
            }
            voicePlayer = null;
        }
    }

    private void applyClipVolume() {
        VideoClipItem clip = getActiveClip();
        if (clip != null && exoPlayer != null) {
            float v = clip.muted ? 0f : Math.min(1f, clip.volume);
            exoPlayer.setVolume(v);
        }
    }

    private void applyPreviewTransform() {
        VideoClipItem clip = getActiveClip();
        float deg = clip != null ? clip.rotationDegrees : 0f;
        texturePreview.setRotation(deg);
        ivImageClipPreview.setRotation(deg);
    }

    private void applyAspectContainerSize() {
        aspectContainer.post(new Runnable() {
            @Override
            public void run() {
                View parent = (View) aspectContainer.getParent();
                int availW = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
                int availH = parent.getHeight() - parent.getPaddingTop() - parent.getPaddingBottom();
                if (availW <= 0 || availH <= 0) {
                    return;
                }
                float targetRatio = -1f;
                if ("16:9".equals(project.aspectRatio)) targetRatio = 16f / 9f;
                else if ("9:16".equals(project.aspectRatio)) targetRatio = 9f / 16f;
                else if ("1:1".equals(project.aspectRatio)) targetRatio = 1f;
                else if ("4:5".equals(project.aspectRatio)) targetRatio = 4f / 5f;

                int outW = availW;
                int outH = availH;
                if (targetRatio > 0f) {
                    if ((float) availW / availH > targetRatio) {
                        outH = availH;
                        outW = (int) (availH * targetRatio);
                    } else {
                        outW = availW;
                        outH = (int) (availW / targetRatio);
                    }
                }
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(outW, outH, Gravity.CENTER);
                aspectContainer.setLayoutParams(lp);
                overlayStage.bindProject(project);
            }
        });
    }

    private void refreshAspectChips() {
        for (int i = 0; i < aspectChipsContainer.getChildCount(); i++) {
            View child = aspectChipsContainer.getChildAt(i);
            String tag = String.valueOf(child.getTag());
            child.setBackgroundResource(tag.equals(project.aspectRatio)
                    ? R.drawable.bg_neon_blue_button
                    : R.drawable.bg_glass_pill);
        }
    }

    private void updateInspectorValues() {
        VideoClipItem clip = getActiveClip();
        if (clip == null) {
            return;
        }
        int startProg = (int) ((clip.trimStartMs * 1000f) / Math.max(1L, clip.originalDurationMs));
        int endProg = (int) ((clip.trimEndMs * 1000f) / Math.max(1L, clip.originalDurationMs));
        seekTrimStart.setProgress(Math.max(0, Math.min(1000, startProg)));
        seekTrimEnd.setProgress(Math.max(0, Math.min(1000, endProg)));
        updateTrimDisplay();

        tvRotateLabel.setText(TranslationManager.format(this, "rotate_btn", clip.rotationDegrees));
        int speedProg = Math.max(0, Math.min(11, Math.round((clip.speed - 0.25f) / 0.25f)));
        seekSpeed.setProgress(speedProg);
        tvSpeedValue.setText(String.format(java.util.Locale.US, "%.2fx", clip.speed));

        int volProg = Math.max(0, Math.min(200, Math.round(clip.volume * 100f)));
        seekVolume.setProgress(volProg);
        tvVolumeValue.setText(volProg + "%");
        switchClipAudio.setChecked(!clip.muted, false);
    }

    private void updateTrimDisplay() {
        VideoClipItem clip = getActiveClip();
        if (clip != null) {
            tvTrimRange.setText(VideoUtils.formatDurationPrecise(clip.trimStartMs)
                    + " - " + VideoUtils.formatDurationPrecise(clip.trimEndMs));
        }
    }

    private void updateClipBadge() {
        tvClipBadge.setText(TranslationManager.format(
                this,
                "editor_clip_badge",
                selectedClipIndex + 1,
                Math.max(1, project.clips.size()),
                project.exportResolution
        ));
    }

    private void updateTimecodeDisplay() {
        tvTimecode.setText(VideoUtils.formatDuration(timelinePosMs)
                + " / " + VideoUtils.formatDuration(project.getTotalDurationMs()));
    }

    private VideoClipItem getActiveClip() {
        if (project == null || project.clips.isEmpty()) {
            return null;
        }
        if (selectedClipIndex < 0 || selectedClipIndex >= project.clips.size()) {
            selectedClipIndex = 0;
        }
        return project.clips.get(selectedClipIndex);
    }

    private long getClipStartGlobalMs(int idx) {
        long sum = 0L;
        for (int i = 0; i < idx && i < project.clips.size(); i++) {
            sum += project.clips.get(i).getEffectiveDurationMs();
        }
        return sum;
    }

    private void autoSaveIfNeeded() {
        if (ProjectRepository.getInstance().isAutoSaveEnabled(this)) {
            ProjectRepository.getInstance().saveActiveProject(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        project = ProjectRepository.getInstance().getActiveProject();
        releaseSecondaryAudio();
        bindProjectUI();
        applyLanguage();
    }

    @Override
    protected void onPause() {
        super.onPause();
        pausePlayback();
        autoSaveIfNeeded();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(playbackTicker);
        releaseSecondaryAudio();
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
        }
    }
}
