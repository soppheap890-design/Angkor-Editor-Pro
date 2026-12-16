package com.angkor.editor.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.StickerOverlayItem;
import com.angkor.editor.model.TextOverlayItem;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.ColorFilterHelper;
import com.angkor.editor.util.FontManager;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;
import com.angkor.editor.util.WindowInsetsHelper;
import com.angkor.editor.view.OverlayPreviewLayout;
import com.example.R;

public class EffectsActivity extends AppCompatActivity {

    private EditorProject project;
    private ExoPlayer exoPlayer;

    private TextureView texturePreview;
    private ImageView ivPreview;
    private View fallbackTint;
    private OverlayPreviewLayout overlayStage;

    private ImageButton btnPlayPause;
    private TextView tvTimecode;
    private View bottomTextToolbar;

    private TextView tabText;
    private TextView tabStickers;
    private TextView tabFilters;
    private TextView tabAdjust;

    private View panelText;
    private View panelStickers;
    private View panelFilters;
    private View panelAdjust;

    private SeekBar seekStickerScale;
    private SeekBar seekBrightness;
    private SeekBar seekContrast;
    private SeekBar seekSaturation;
    private SeekBar seekWarmth;

    private LinearLayout filterChipsContainer;
    private LinearLayout transitionChipsContainer;

    private TextEditorController textController;
    private StickerOverlayItem selectedSticker;
    private ActivityResultLauncher<String[]> fontPickerLauncher;

    private boolean isPlaying = false;
    private long currentTimeMs = 0L;
    private long lastTickMs = 0L;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable playbackTicker = new Runnable() {
        @Override
        public void run() {
            if (!isPlaying) return;
            long now = System.currentTimeMillis();
            long delta = Math.max(16L, now - lastTickMs);
            lastTickMs = now;

            long total = getPreviewDurationMs();
            currentTimeMs += delta;
            if (currentTimeMs > total) {
                currentTimeMs = 0L;
                if (exoPlayer != null) {
                    exoPlayer.seekTo(0L);
                }
            }
            overlayStage.setCurrentTimeMs(currentTimeMs);
            if (textController != null) {
                textController.onTimeUpdated(currentTimeMs);
            }
            updateTimecodeDisplay();
            handler.postDelayed(this, 33L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_effects);
        WindowInsetsHelper.enableDarkEdgeToEdge(this, findViewById(R.id.effects_root));

        project = ProjectRepository.getInstance().getActiveProject();
        if (!project.stickerOverlays.isEmpty()) {
            selectedSticker = project.stickerOverlays.get(project.stickerOverlays.size() - 1);
        }

        initFontPickerLauncher();
        initViews();
        initPreviewPlayer();
        buildNonTextControls();
        initTextController();
        refreshPreviewVisuals();
        selectTab(0);
        applyLanguage();
        updateTimecodeDisplay();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyLanguage();
    }

    private void initFontPickerLauncher() {
        fontPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                new ActivityResultCallback<Uri>() {
                    @Override
                    public void onActivityResult(Uri uri) {
                        if (uri == null) return;
                        try {
                            getContentResolver().takePersistableUriPermission(
                                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {
                        }
                        FontManager.StagedFont staged = FontManager.stageFontFromUri(EffectsActivity.this, uri);
                        if (staged == null) {
                            Toast.makeText(EffectsActivity.this,
                                    TranslationManager.get(EffectsActivity.this, "msg_font_invalid"),
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        TextStudioDialogs.showFontPreviewDialog(
                                EffectsActivity.this,
                                staged,
                                new TextStudioDialogs.OnFontConfirmedListener() {
                                    @Override
                                    public void onFontConfirmed(FontManager.StagedFont confirmed) {
                                        FontManager.FontItem saved = FontManager.commitStagedFont(EffectsActivity.this, confirmed);
                                        if (saved != null) {
                                            textController.applyImportedFont(saved);
                                            Toast.makeText(EffectsActivity.this,
                                                    TranslationManager.format(EffectsActivity.this, "msg_font_imported", saved.displayName),
                                                    Toast.LENGTH_SHORT).show();
                                        }
                                    }
                                }
                        );
                    }
                }
        );
    }

    private void initViews() {
        texturePreview = findViewById(R.id.fx_texture_preview);
        ivPreview = findViewById(R.id.fx_image_preview);
        fallbackTint = findViewById(R.id.fx_fallback_tint);
        overlayStage = findViewById(R.id.fx_overlay_stage);
        overlayStage.setInteractive(true);

        btnPlayPause = findViewById(R.id.btn_fx_play_pause);
        tvTimecode = findViewById(R.id.tv_fx_timecode);
        bottomTextToolbar = findViewById(R.id.bottom_text_toolbar);

        tabText = findViewById(R.id.tab_fx_text);
        tabStickers = findViewById(R.id.tab_fx_stickers);
        tabFilters = findViewById(R.id.tab_fx_filters);
        tabAdjust = findViewById(R.id.tab_fx_adjust);

        panelText = findViewById(R.id.panel_fx_text);
        panelStickers = findViewById(R.id.panel_fx_stickers);
        panelFilters = findViewById(R.id.panel_fx_filters);
        panelAdjust = findViewById(R.id.panel_fx_adjust);

        seekStickerScale = findViewById(R.id.seek_sticker_scale);
        seekBrightness = findViewById(R.id.seek_brightness);
        seekContrast = findViewById(R.id.seek_contrast);
        seekSaturation = findViewById(R.id.seek_saturation);
        seekWarmth = findViewById(R.id.seek_warmth);

        filterChipsContainer = findViewById(R.id.container_filter_chips);
        transitionChipsContainer = findViewById(R.id.container_transition_chips);

        overlayStage.setOnOverlaySelectedListener(new OverlayPreviewLayout.OnOverlaySelectedListener() {
            @Override
            public void onTextOverlaySelected(TextOverlayItem item) {
                if (textController != null) {
                    textController.selectTextLayer(item, false);
                }
            }

            @Override
            public void onStickerOverlaySelected(StickerOverlayItem item) {
                selectedSticker = item;
                seekStickerScale.setProgress(Math.max(0, Math.min(150, Math.round((item.scale - 0.5f) * 100f))));
            }

            @Override
            public void onTextSizePinched(TextOverlayItem item, float newSizePx) {
                if (textController != null) {
                    textController.onPinchSizeUpdated(item, newSizePx);
                }
            }
        });

        findViewById(R.id.btn_effects_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                autoSave();
                finish();
            }
        });

        findViewById(R.id.btn_effects_apply).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(EffectsActivity.this);
                autoSave();
                finish();
            }
        });

        btnPlayPause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isPlaying) pausePreview();
                else startPreview();
            }
        });

        findViewById(R.id.btn_fx_replay_anim).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                seekPreviewTo(0L);
                startPreview();
            }
        });

        tabText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(0);
            }
        });
        tabStickers.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(1);
            }
        });
        tabFilters.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(2);
            }
        });
        tabAdjust.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(3);
            }
        });

        seekStickerScale.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && selectedSticker != null) {
                    selectedSticker.scale = 0.5f + (progress / 100f);
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSave();
            }
        });

        findViewById(R.id.btn_delete_selected_sticker).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedSticker != null) {
                    project.stickerOverlays.remove(selectedSticker);
                    selectedSticker = project.stickerOverlays.isEmpty()
                            ? null
                            : project.stickerOverlays.get(project.stickerOverlays.size() - 1);
                    overlayStage.invalidate();
                    autoSave();
                }
            }
        });

        setupAdjustSeekBars();
    }

    private void initTextController() {
        textController = new TextEditorController(this, project, overlayStage, new TextEditorController.HostCallbacks() {
            @Override
            public void onTimeJumpRequested(long timeMs) {
                seekPreviewTo(timeMs);
            }

            @Override
            public void onReplayAnimationRequested(long startMs) {
                seekPreviewTo(startMs);
                startPreview();
            }

            @Override
            public void onImportFontRequested() {
                fontPickerLauncher.launch(new String[]{
                        "font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "*/*"
                });
            }

            @Override
            public void onProjectChanged(boolean save) {
                if (save) {
                    autoSave();
                }
            }
        });
    }

    private void applyLanguage() {
        ((TextView) findViewById(R.id.tv_effects_title)).setText(TranslationManager.get(this, "effects_title"));
        ((TextView) findViewById(R.id.btn_effects_apply)).setText(TranslationManager.get(this, "btn_done"));
        ((TextView) findViewById(R.id.tv_fx_drag_hint)).setText(TranslationManager.get(this, "fx_drag_pinch_hint"));

        tabText.setText(TranslationManager.get(this, "tab_text"));
        tabStickers.setText(TranslationManager.get(this, "tab_stickers"));
        tabFilters.setText(TranslationManager.get(this, "tab_filters"));
        tabAdjust.setText(TranslationManager.get(this, "tab_adjust"));

        ((TextView) findViewById(R.id.tv_fx_stickers_header)).setText(TranslationManager.get(this, "fx_stickers_header"));
        ((TextView) findViewById(R.id.tv_fx_sticker_scale_label)).setText(TranslationManager.get(this, "fx_sticker_scale"));
        ((TextView) findViewById(R.id.btn_delete_selected_sticker)).setText(TranslationManager.get(this, "fx_remove_sticker"));

        ((TextView) findViewById(R.id.tv_fx_filters_header)).setText(TranslationManager.get(this, "fx_filters_header"));
        ((TextView) findViewById(R.id.tv_fx_transitions_header)).setText(TranslationManager.get(this, "fx_transitions_header"));

        ((TextView) findViewById(R.id.tv_fx_grading_header)).setText(TranslationManager.get(this, "fx_grading_header"));
        ((TextView) findViewById(R.id.btn_reset_adjust)).setText(TranslationManager.get(this, "btn_reset"));
        ((TextView) findViewById(R.id.tv_adj_brightness)).setText(TranslationManager.get(this, "adj_brightness"));
        ((TextView) findViewById(R.id.tv_adj_contrast)).setText(TranslationManager.get(this, "adj_contrast"));
        ((TextView) findViewById(R.id.tv_adj_saturation)).setText(TranslationManager.get(this, "adj_saturation"));
        ((TextView) findViewById(R.id.tv_adj_warmth)).setText(TranslationManager.get(this, "adj_warmth"));

        if (textController != null) {
            textController.applyLanguage();
        }
        TranslationManager.applyAdaptiveFonts(this, findViewById(R.id.effects_root));
    }

    private void buildNonTextControls() {
        float density = getResources().getDisplayMetrics().density;

        LinearLayout row1 = findViewById(R.id.container_stickers_row1);
        LinearLayout row2 = findViewById(R.id.container_stickers_row2);
        String[] stickerKeys = new String[]{"crown", "star", "rec", "fire", "heart", "frame"};
        int[] stickerRes = new int[]{
                R.drawable.ic_sticker_angkor_crown,
                R.drawable.ic_sticker_neon_star,
                R.drawable.ic_sticker_rec_live,
                R.drawable.ic_sticker_fire,
                R.drawable.ic_sticker_heart,
                R.drawable.ic_sticker_cinema_frame
        };
        for (int i = 0; i < stickerKeys.length; i++) {
            final String key = stickerKeys[i];
            final int resId = stickerRes[i];
            ImageView btn = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (72 * density), 1f);
            lp.setMargins((int) (4 * density), 0, (int) (4 * density), 0);
            btn.setLayoutParams(lp);
            btn.setBackgroundResource(R.drawable.bg_glass_input);
            int pad = (int) (12 * density);
            btn.setPadding(pad, pad, pad, pad);
            btn.setImageResource(resId);
            btn.setContentDescription(key);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    VideoUtils.performHaptic(EffectsActivity.this);
                    StickerOverlayItem item = new StickerOverlayItem(key, resId);
                    project.stickerOverlays.add(item);
                    selectedSticker = item;
                    overlayStage.setSelectedOverlayId(item.id);
                    overlayStage.invalidate();
                    autoSave();
                }
            });
            if (i < 3) row1.addView(btn);
            else row2.addView(btn);
        }

        String[] filters = new String[]{
                "Original", "Angkor Gold", "Neon Cyber", "Cinema Noir",
                "Teal Orange", "Sunset", "Arctic", "Vintage"
        };
        for (int i = 0; i < filters.length; i++) {
            final String filter = filters[i];
            TextView chip = createChip(filter, density);
            chip.setTag(filter);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    VideoUtils.performHaptic(EffectsActivity.this);
                    project.filterPreset = filter;
                    refreshFilterChips();
                    refreshPreviewVisuals();
                    autoSave();
                }
            });
            filterChipsContainer.addView(chip);
        }
        refreshFilterChips();

        String[] transitions = new String[]{"None", "Fade", "Zoom", "Slide"};
        for (int i = 0; i < transitions.length; i++) {
            final String tr = transitions[i];
            TextView chip = createChip(tr, density);
            chip.setTag(tr);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    VideoUtils.performHaptic(EffectsActivity.this);
                    if (!project.clips.isEmpty()) {
                        project.clips.get(0).transitionType = tr;
                    }
                    refreshTransitionChips();
                    previewTransitionAnimation(tr);
                    autoSave();
                }
            });
            transitionChipsContainer.addView(chip);
        }
        refreshTransitionChips();
    }

    private void setupAdjustSeekBars() {
        seekBrightness.setProgress(Math.round((project.brightness + 0.5f) * 100f));
        seekContrast.setProgress(Math.round((project.contrast - 0.5f) * 100f));
        seekSaturation.setProgress(Math.round(project.saturation * 100f));
        seekWarmth.setProgress(Math.round((project.warmth + 0.5f) * 100f));

        SeekBar.OnSeekBarChangeListener adjustListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                project.brightness = (seekBrightness.getProgress() / 100f) - 0.5f;
                project.contrast = 0.5f + (seekContrast.getProgress() / 100f);
                project.saturation = seekSaturation.getProgress() / 100f;
                project.warmth = (seekWarmth.getProgress() / 100f) - 0.5f;
                refreshPreviewVisuals();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSave();
            }
        };

        seekBrightness.setOnSeekBarChangeListener(adjustListener);
        seekContrast.setOnSeekBarChangeListener(adjustListener);
        seekSaturation.setOnSeekBarChangeListener(adjustListener);
        seekWarmth.setOnSeekBarChangeListener(adjustListener);

        findViewById(R.id.btn_reset_adjust).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                project.brightness = 0f;
                project.contrast = 1.0f;
                project.saturation = 1.0f;
                project.warmth = 0f;
                seekBrightness.setProgress(50);
                seekContrast.setProgress(50);
                seekSaturation.setProgress(100);
                seekWarmth.setProgress(50);
                refreshPreviewVisuals();
                autoSave();
            }
        });
    }

    private TextView createChip(String label, float density) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextColor(android.graphics.Color.WHITE);
        chip.setTextSize(12.5f);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding((int) (14 * density), (int) (9 * density), (int) (14 * density), (int) (9 * density));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd((int) (8 * density));
        chip.setLayoutParams(lp);
        return chip;
    }

    private void refreshFilterChips() {
        for (int i = 0; i < filterChipsContainer.getChildCount(); i++) {
            View v = filterChipsContainer.getChildAt(i);
            v.setBackgroundResource(project.filterPreset.equals(String.valueOf(v.getTag()))
                    ? R.drawable.bg_neon_red_button
                    : R.drawable.bg_glass_pill);
        }
    }

    private void refreshTransitionChips() {
        String active = project.clips.isEmpty() ? "None" : project.clips.get(0).transitionType;
        for (int i = 0; i < transitionChipsContainer.getChildCount(); i++) {
            View v = transitionChipsContainer.getChildAt(i);
            v.setBackgroundResource(active.equals(String.valueOf(v.getTag()))
                    ? R.drawable.bg_neon_blue_button
                    : R.drawable.bg_glass_pill);
        }
    }

    private void previewTransitionAnimation(String tr) {
        View target = ivPreview.getVisibility() == View.VISIBLE ? ivPreview : texturePreview;
        if ("Fade".equals(tr)) {
            target.setAlpha(0.15f);
            target.animate().alpha(1f).setDuration(420L).start();
        } else if ("Zoom".equals(tr)) {
            target.setScaleX(1.25f);
            target.setScaleY(1.25f);
            target.animate().scaleX(1f).scaleY(1f).setDuration(420L).start();
        } else if ("Slide".equals(tr)) {
            target.setTranslationX(160f);
            target.animate().translationX(0f).setDuration(380L).start();
        } else {
            Toast.makeText(this, TranslationManager.get(this, "msg_transition_cleared"), Toast.LENGTH_SHORT).show();
        }
    }

    private void selectTab(int index) {
        tabText.setBackgroundResource(index == 0 ? R.drawable.bg_neon_red_button : 0);
        tabStickers.setBackgroundResource(index == 1 ? R.drawable.bg_neon_red_button : 0);
        tabFilters.setBackgroundResource(index == 2 ? R.drawable.bg_neon_red_button : 0);
        tabAdjust.setBackgroundResource(index == 3 ? R.drawable.bg_neon_red_button : 0);

        panelText.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        bottomTextToolbar.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        panelStickers.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        panelFilters.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        panelAdjust.setVisibility(index == 3 ? View.VISIBLE : View.GONE);
    }

    private void initPreviewPlayer() {
        if (project.clips.isEmpty()) return;
        VideoClipItem first = project.clips.get(0);
        if (first.isImageClip) {
            texturePreview.setVisibility(View.GONE);
            ivPreview.setVisibility(View.VISIBLE);
            ivPreview.setImageURI(Uri.parse(first.uriString));
            ivPreview.setRotation(first.rotationDegrees);
        } else {
            ivPreview.setVisibility(View.GONE);
            texturePreview.setVisibility(View.VISIBLE);
            texturePreview.setRotation(first.rotationDegrees);
            exoPlayer = new ExoPlayer.Builder(this).build();
            exoPlayer.setVideoTextureView(texturePreview);
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(first.uriString)));
            exoPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
            exoPlayer.setVolume(0f);
            exoPlayer.prepare();
            exoPlayer.pause();
        }
    }

    private void startPreview() {
        isPlaying = true;
        btnPlayPause.setImageResource(R.drawable.ic_pause);
        if (exoPlayer != null) {
            exoPlayer.play();
        }
        lastTickMs = System.currentTimeMillis();
        handler.removeCallbacks(playbackTicker);
        handler.post(playbackTicker);
    }

    private void pausePreview() {
        isPlaying = false;
        btnPlayPause.setImageResource(R.drawable.ic_play);
        handler.removeCallbacks(playbackTicker);
        if (exoPlayer != null) {
            exoPlayer.pause();
        }
    }

    private void seekPreviewTo(long timeMs) {
        currentTimeMs = Math.max(0L, Math.min(getPreviewDurationMs(), timeMs));
        if (exoPlayer != null) {
            exoPlayer.seekTo(currentTimeMs);
        }
        overlayStage.setCurrentTimeMs(currentTimeMs);
        if (textController != null) {
            textController.onTimeUpdated(currentTimeMs);
        }
        updateTimecodeDisplay();
    }

    private long getPreviewDurationMs() {
        long proj = project.getTotalDurationMs();
        return Math.max(5000L, proj);
    }

    private void updateTimecodeDisplay() {
        tvTimecode.setText(VideoUtils.formatDurationPrecise(currentTimeMs)
                + " / " + VideoUtils.formatDurationPrecise(getPreviewDurationMs()));
    }

    private void refreshPreviewVisuals() {
        overlayStage.setCurrentTimeMs(currentTimeMs);
        overlayStage.bindProject(project);
        ColorFilterHelper.applyToPreviewView(texturePreview, fallbackTint, project);
    }

    private void autoSave() {
        if (ProjectRepository.getInstance().isAutoSaveEnabled(this)) {
            ProjectRepository.getInstance().saveActiveProject(this);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        pausePreview();
        autoSave();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(playbackTicker);
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
        }
    }
}
