package com.angkor.editor.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.ColorMatrix;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.audio.ChannelMixingAudioProcessor;
import androidx.media3.common.audio.ChannelMixingMatrix;
import androidx.media3.common.audio.SpeedProvider;
import androidx.media3.effect.BitmapOverlay;
import androidx.media3.effect.OverlayEffect;
import androidx.media3.effect.Presentation;
import androidx.media3.effect.RgbMatrix;
import androidx.media3.effect.ScaleAndRotateTransformation;
import androidx.media3.effect.TextureOverlay;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.EditedMediaItemSequence;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;

import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.ColorFilterHelper;
import com.angkor.editor.util.ExportAnimatedOverlay;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;
import com.angkor.editor.util.WindowInsetsHelper;
import com.angkor.editor.view.IosSwitchView;
import com.example.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ExportActivity extends AppCompatActivity {

    private EditorProject project;

    private View cardRes720;
    private View cardRes1080;
    private TextView btnFps30;
    private TextView btnFps60;
    private IosSwitchView switchSaveGallery;
    private IosSwitchView switchHwAccel;

    private View cardProgress;
    private View cardComplete;
    private View btnStartExport;
    private ProgressBar progressBar;
    private TextView tvPercent;
    private TextView tvStatusLabel;
    private TextView tvSavedPath;

    private Transformer transformer;
    private File outputTempFile;
    private Uri exportedShareUri;
    private boolean isExporting = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ProgressHolder progressHolder = new ProgressHolder();
    private final Runnable progressPoller = new Runnable() {
        @Override
        public void run() {
            if (!isExporting || transformer == null) {
                return;
            }
            int state = transformer.getProgress(progressHolder);
            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                int pct = Math.max(0, Math.min(99, progressHolder.progress));
                progressBar.setProgress(pct);
                tvPercent.setText(pct + "%");
            }
            if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                handler.postDelayed(this, 250L);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_export);
        WindowInsetsHelper.enableDarkEdgeToEdge(this, findViewById(R.id.export_root));

        project = ProjectRepository.getInstance().getActiveProject();
        initViews();
        bindSummary();
        refreshOptionsUI();
        applyLanguage();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyLanguage();
        bindSummary();
    }

    private void applyLanguage() {
        ((TextView) findViewById(R.id.tv_export_title)).setText(TranslationManager.get(this, "export_title"));
        ((TextView) findViewById(R.id.tv_export_res_header)).setText(TranslationManager.get(this, "export_resolution"));
        ((TextView) findViewById(R.id.tv_export_fps_header)).setText(TranslationManager.get(this, "export_fps"));
        ((TextView) findViewById(R.id.tv_save_gallery_label)).setText(TranslationManager.get(this, "export_save_gallery"));
        ((TextView) findViewById(R.id.tv_hw_accel_label)).setText(TranslationManager.get(this, "export_hw_accel"));
        if (isExporting) {
            tvStatusLabel.setText(TranslationManager.format(
                    this, "export_encoding", project.exportResolution, project.exportFps));
        } else {
            tvStatusLabel.setText(TranslationManager.get(this, "export_rendering"));
        }
        ((TextView) findViewById(R.id.btn_cancel_export)).setText(TranslationManager.get(this, "export_cancel"));
        ((TextView) findViewById(R.id.tv_export_done_title)).setText(TranslationManager.get(this, "export_done_title"));
        ((TextView) findViewById(R.id.tv_btn_play_exported)).setText(TranslationManager.get(this, "export_play_result"));
        ((TextView) findViewById(R.id.tv_btn_share_exported)).setText(TranslationManager.get(this, "export_share_result"));
        ((TextView) findViewById(R.id.tv_btn_start_export)).setText(TranslationManager.get(this, "export_start"));
        TranslationManager.applyAdaptiveFonts(this, findViewById(R.id.export_root));
    }

    private void initViews() {
        cardRes720 = findViewById(R.id.card_res_720);
        cardRes1080 = findViewById(R.id.card_res_1080);
        btnFps30 = findViewById(R.id.btn_fps_30);
        btnFps60 = findViewById(R.id.btn_fps_60);
        switchSaveGallery = findViewById(R.id.switch_save_gallery);
        switchHwAccel = findViewById(R.id.switch_export_hw);

        cardProgress = findViewById(R.id.card_export_progress);
        cardComplete = findViewById(R.id.card_export_complete);
        btnStartExport = findViewById(R.id.btn_start_export);
        progressBar = findViewById(R.id.progress_export_bar);
        tvPercent = findViewById(R.id.tv_export_percent);
        tvStatusLabel = findViewById(R.id.tv_export_status_label);
        tvSavedPath = findViewById(R.id.tv_export_saved_path);

        switchSaveGallery.setActiveColor(0xFF287BFF);
        switchSaveGallery.setChecked(true, false);

        switchHwAccel.setActiveColor(0xFFFF304F);
        switchHwAccel.setChecked(ProjectRepository.getInstance().isHardwareAccelEnabled(this), false);

        findViewById(R.id.btn_export_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        cardRes720.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(ExportActivity.this);
                project.exportResolution = 720;
                refreshOptionsUI();
            }
        });

        cardRes1080.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(ExportActivity.this);
                project.exportResolution = 1080;
                refreshOptionsUI();
            }
        });

        btnFps30.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(ExportActivity.this);
                project.exportFps = 30;
                refreshOptionsUI();
            }
        });

        btnFps60.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(ExportActivity.this);
                project.exportFps = 60;
                refreshOptionsUI();
            }
        });

        btnStartExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(ExportActivity.this);
                startExportPipeline();
            }
        });

        findViewById(R.id.btn_cancel_export).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelExport();
            }
        });

        findViewById(R.id.btn_play_exported).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (exportedShareUri != null) {
                    Intent viewIntent = new Intent(Intent.ACTION_VIEW);
                    viewIntent.setDataAndType(exportedShareUri, "video/mp4");
                    viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(
                            viewIntent, TranslationManager.get(ExportActivity.this, "export_play_result")));
                }
            }
        });

        findViewById(R.id.btn_share_exported).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (exportedShareUri != null) {
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("video/mp4");
                    shareIntent.putExtra(Intent.EXTRA_STREAM, exportedShareUri);
                    shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(
                            shareIntent, TranslationManager.get(ExportActivity.this, "export_share_result")));
                }
            }
        });
    }

    private void bindSummary() {
        ((TextView) findViewById(R.id.tv_export_project_title)).setText(project.title);
        int fxCount = project.textOverlays.size() + project.stickerOverlays.size();
        String summary = TranslationManager.format(
                this,
                "export_summary_fmt",
                project.clips.size(),
                VideoUtils.formatDuration(project.getTotalDurationMs()),
                project.filterPreset
        );
        if (fxCount > 0) {
            summary = summary + TranslationManager.format(this, "export_overlays_suffix", fxCount);
        }
        ((TextView) findViewById(R.id.tv_export_summary)).setText(summary);
    }

    private void refreshOptionsUI() {
        cardRes720.setBackgroundResource(project.exportResolution == 720
                ? R.drawable.bg_glass_card_active : R.drawable.bg_glass_card);
        cardRes1080.setBackgroundResource(project.exportResolution == 1080
                ? R.drawable.bg_glass_card_active : R.drawable.bg_glass_card);

        btnFps30.setBackgroundResource(project.exportFps == 30
                ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
        btnFps60.setBackgroundResource(project.exportFps == 60
                ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
    }

    private void startExportPipeline() {
        if (project.clips.isEmpty()) {
            Toast.makeText(this, TranslationManager.get(this, "msg_no_clips_export"), Toast.LENGTH_SHORT).show();
            return;
        }
        isExporting = true;
        btnStartExport.setVisibility(View.GONE);
        cardComplete.setVisibility(View.GONE);
        cardProgress.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        tvPercent.setText("0%");
        tvStatusLabel.setText(TranslationManager.format(
                this, "export_encoding", project.exportResolution, project.exportFps));

        File exportDir = new File(getCacheDir(), "exports");
        if (!exportDir.exists()) {
            exportDir.mkdirs();
        }
        outputTempFile = new File(exportDir, "angkor_" + System.currentTimeMillis() + ".mp4");

        int[] dims = resolveOutputDimensions();
        int outW = dims[0];
        int outH = dims[1];

        List<EditedMediaItem> videoItems = new ArrayList<EditedMediaItem>();
        for (int i = 0; i < project.clips.size(); i++) {
            VideoClipItem clip = project.clips.get(i);
            MediaItem.Builder mb = new MediaItem.Builder().setUri(Uri.parse(clip.uriString));
            if (clip.isImageClip) {
                mb.setImageDurationMs(clip.getTrimmedDurationMs());
            } else {
                mb.setClippingConfiguration(
                        new MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(clip.trimStartMs)
                                .setEndPositionMs(clip.trimEndMs)
                                .build()
                );
            }

            List<Effect> clipVideoEffects = new ArrayList<Effect>();
            if (clip.rotationDegrees != 0) {
                clipVideoEffects.add(
                        new ScaleAndRotateTransformation.Builder()
                                .setRotationDegrees((float) -clip.rotationDegrees)
                                .build()
                );
            }

            if (Math.abs(clip.speed - 1.0f) > 0.05f && !clip.isImageClip) {
                final float clipSpeed = clip.speed;
                clipVideoEffects.add(
                        Effects.createExperimentalSpeedChangingEffect(new SpeedProvider() {
                            @Override
                            public float getSpeed(long timeUs) {
                                return clipSpeed;
                            }

                            @Override
                            public long getNextSpeedChangeTimeUs(long timeUs) {
                                return androidx.media3.common.C.TIME_UNSET;
                            }
                        }).second
                );
            }

            List<AudioProcessor> clipAudioProcessors = new ArrayList<AudioProcessor>();
            if (!clip.muted && Math.abs(clip.volume - 1.0f) > 0.05f && !clip.isImageClip) {
                clipAudioProcessors.add(buildGainProcessor(clip.volume));
            }

            EditedMediaItem.Builder eb = new EditedMediaItem.Builder(mb.build())
                    .setRemoveAudio(clip.muted || clip.isImageClip)
                    .setFrameRate(project.exportFps)
                    .setEffects(new Effects(clipAudioProcessors, clipVideoEffects));
            videoItems.add(eb.build());
        }

        // Global Composition Effects (Resolution + Color Grading + Overlays)
        List<Effect> globalVideoEffects = new ArrayList<Effect>();
        globalVideoEffects.add(Presentation.createForWidthAndHeight(
                outW, outH, Presentation.LAYOUT_SCALE_TO_FIT));

        RgbMatrix colorMatrixEffect = buildColorRgbMatrix();
        if (colorMatrixEffect != null) {
            globalVideoEffects.add(colorMatrixEffect);
        }

        if (!project.textOverlays.isEmpty() || !project.stickerOverlays.isEmpty()) {
            TextureOverlay animOverlay = new ExportAnimatedOverlay(this, project, outW, outH);
            List<TextureOverlay> overlays = new ArrayList<TextureOverlay>();
            overlays.add(animOverlay);
            globalVideoEffects.add(new OverlayEffect(overlays));
        }

        EditedMediaItemSequence videoSequence = EditedMediaItemSequence.withAudioAndVideoFrom(videoItems);
        List<EditedMediaItemSequence> sequences = new ArrayList<EditedMediaItemSequence>();
        sequences.add(videoSequence);

        if (project.musicUriString != null && !project.musicUriString.isEmpty()) {
            List<AudioProcessor> musicProcs = new ArrayList<AudioProcessor>();
            musicProcs.add(buildGainProcessor(project.musicVolume));
            EditedMediaItem musicItem = new EditedMediaItem.Builder(
                    MediaItem.fromUri(Uri.parse(project.musicUriString)))
                    .setEffects(new Effects(musicProcs, new ArrayList<Effect>()))
                    .build();
            List<EditedMediaItem> musicList = new ArrayList<EditedMediaItem>();
            musicList.add(musicItem);
            EditedMediaItemSequence musicSeq = EditedMediaItemSequence.withAudioFrom(musicList)
                    .buildUpon()
                    .setIsLooping(project.musicLoop)
                    .build();
            sequences.add(musicSeq);
        }

        if (project.voiceUriString != null && !project.voiceUriString.isEmpty()) {
            List<AudioProcessor> voiceProcs = new ArrayList<AudioProcessor>();
            voiceProcs.add(buildGainProcessor(project.voiceVolume));
            EditedMediaItem voiceItem = new EditedMediaItem.Builder(
                    MediaItem.fromUri(Uri.parse(project.voiceUriString)))
                    .setEffects(new Effects(voiceProcs, new ArrayList<Effect>()))
                    .build();
            List<EditedMediaItem> voiceList = new ArrayList<EditedMediaItem>();
            voiceList.add(voiceItem);
            sequences.add(EditedMediaItemSequence.withAudioFrom(voiceList));
        }

        Composition composition = new Composition.Builder(sequences)
                .setEffects(new Effects(new ArrayList<AudioProcessor>(), globalVideoEffects))
                .build();

        transformer = new Transformer.Builder(this)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(new Transformer.Listener() {
                    @Override
                    public void onCompleted(Composition comp, ExportResult result) {
                        onExportSuccess();
                    }

                    @Override
                    public void onError(Composition comp, ExportResult result, ExportException exception) {
                        onExportFailure(exception);
                    }
                })
                .build();

        transformer.start(composition, outputTempFile.getAbsolutePath());
        handler.postDelayed(progressPoller, 250L);
    }

    private AudioProcessor buildGainProcessor(float gain) {
        ChannelMixingAudioProcessor proc = new ChannelMixingAudioProcessor();
        ChannelMixingMatrix stereo = ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(gain);
        ChannelMixingMatrix mono = ChannelMixingMatrix.createForConstantGain(1, 2).scaleBy(gain);
        proc.putChannelMixingMatrix(stereo);
        proc.putChannelMixingMatrix(mono);
        return proc;
    }

    private RgbMatrix buildColorRgbMatrix() {
        boolean isDefault = "Original".equals(project.filterPreset)
                && Math.abs(project.brightness) < 0.02f
                && Math.abs(project.contrast - 1.0f) < 0.02f
                && Math.abs(project.saturation - 1.0f) < 0.02f
                && Math.abs(project.warmth) < 0.02f;
        if (isDefault) {
            return null;
        }
        ColorMatrix cm = ColorFilterHelper.buildColorMatrix(project);
        float[] a = cm.getArray();
        // Convert 4x5 Android ColorMatrix row-major to 4x4 OpenGL column-major matrix
        final float[] glMatrix = new float[]{
                a[0], a[5], a[10], 0f,
                a[1], a[6], a[11], 0f,
                a[2], a[7], a[12], 0f,
                a[4] / 255f, a[9] / 255f, a[14] / 255f, 1f
        };
        return new RgbMatrix() {
            @Override
            public float[] getMatrix(long presentationTimeUs, boolean useHdr) {
                return glMatrix;
            }
        };
    }

    private int[] resolveOutputDimensions() {
        int shortSide = project.exportResolution;
        if ("9:16".equals(project.aspectRatio)) {
            return new int[]{shortSide, (shortSide * 16) / 9};
        } else if ("1:1".equals(project.aspectRatio)) {
            return new int[]{shortSide, shortSide};
        } else if ("4:5".equals(project.aspectRatio)) {
            return new int[]{shortSide, (shortSide * 5) / 4};
        }
        return new int[]{(shortSide * 16) / 9, shortSide};
    }

    private void onExportSuccess() {
        isExporting = false;
        handler.removeCallbacks(progressPoller);
        progressBar.setProgress(100);
        tvPercent.setText("100%");

        Uri galleryUri = null;
        if (switchSaveGallery.isChecked()) {
            galleryUri = VideoUtils.saveVideoToGallery(this, outputTempFile, project.title.replace(" ", "_"));
        }
        if (galleryUri != null) {
            exportedShareUri = galleryUri;
            tvSavedPath.setText(TranslationManager.get(this, "export_saved_gallery"));
        } else {
            exportedShareUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", outputTempFile);
            tvSavedPath.setText(TranslationManager.get(this, "export_saved_ready"));
        }

        cardProgress.setVisibility(View.GONE);
        cardComplete.setVisibility(View.VISIBLE);
        btnStartExport.setVisibility(View.VISIBLE);
        Toast.makeText(this, TranslationManager.get(this, "msg_export_done_toast"), Toast.LENGTH_SHORT).show();
    }

    private void onExportFailure(ExportException exception) {
        isExporting = false;
        handler.removeCallbacks(progressPoller);
        cardProgress.setVisibility(View.GONE);
        btnStartExport.setVisibility(View.VISIBLE);
        String msg = exception != null ? exception.getMessage() : "Encoding error";
        Toast.makeText(this,
                TranslationManager.get(this, "msg_export_fail") + msg,
                Toast.LENGTH_LONG).show();
    }

    private void cancelExport() {
        isExporting = false;
        handler.removeCallbacks(progressPoller);
        if (transformer != null) {
            transformer.cancel();
        }
        cardProgress.setVisibility(View.GONE);
        btnStartExport.setVisibility(View.VISIBLE);
        Toast.makeText(this, TranslationManager.get(this, "msg_export_cancel"), Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressPoller);
        if (isExporting && transformer != null) {
            transformer.cancel();
        }
    }
}
