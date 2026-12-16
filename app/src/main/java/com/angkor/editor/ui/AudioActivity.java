package com.angkor.editor.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.Transformer;

import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;
import com.angkor.editor.util.WindowInsetsHelper;
import com.angkor.editor.view.AudioWaveformView;
import com.angkor.editor.view.IosSwitchView;
import com.example.R;

import java.io.File;

public class AudioActivity extends AppCompatActivity {

    private EditorProject project;

    private TextView tvMusicName;
    private TextView tvMusicVolPct;
    private SeekBar seekMusicVol;
    private IosSwitchView switchMusicLoop;

    private TextView tvExtractStatus;
    private TextView tvOrigVolPct;
    private SeekBar seekOrigVol;
    private IosSwitchView switchOrigAudio;

    private AudioWaveformView waveformView;
    private TextView tvVoiceStatus;
    private TextView tvRecordLabel;
    private TextView tvVoiceVolPct;
    private SeekBar seekVoiceVol;

    private MediaRecorder mediaRecorder;
    private MediaPlayer previewPlayer;
    private boolean isRecording = false;
    private File currentVoiceFile;
    private Transformer extractTransformer;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable amplitudeTicker = new Runnable() {
        @Override
        public void run() {
            if (isRecording && mediaRecorder != null) {
                try {
                    int maxAmp = mediaRecorder.getMaxAmplitude();
                    float norm = Math.min(1f, maxAmp / 18000f);
                    waveformView.pushAmplitude(norm);
                } catch (Exception ignored) {
                }
                handler.postDelayed(this, 80L);
            }
        }
    };

    private ActivityResultLauncher<String[]> audioPickerLauncher;
    private ActivityResultLauncher<String> micPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio);
        WindowInsetsHelper.enableDarkEdgeToEdge(this, findViewById(R.id.audio_root));

        project = ProjectRepository.getInstance().getActiveProject();
        initLaunchers();
        initViews();
        bindState();
        applyLanguage();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyLanguage();
        bindState();
    }

    private void applyLanguage() {
        ((TextView) findViewById(R.id.tv_audio_title)).setText(TranslationManager.get(this, "audio_title"));
        ((TextView) findViewById(R.id.btn_audio_done)).setText(TranslationManager.get(this, "btn_apply"));
        ((TextView) findViewById(R.id.tv_bg_music_header)).setText(TranslationManager.get(this, "audio_bg_music"));
        ((TextView) findViewById(R.id.tv_btn_pick_music)).setText(TranslationManager.get(this, "audio_pick_music"));
        ((TextView) findViewById(R.id.btn_clear_music)).setText(TranslationManager.get(this, "btn_clear"));
        ((TextView) findViewById(R.id.tv_loop_music_label)).setText(TranslationManager.get(this, "audio_loop_music"));
        ((TextView) findViewById(R.id.tv_music_vol_label)).setText(TranslationManager.get(this, "audio_music_volume"));
        ((TextView) findViewById(R.id.tv_video_audio_header)).setText(TranslationManager.get(this, "audio_video_section"));
        tvExtractStatus.setText(TranslationManager.get(this, "audio_extract_hint"));
        ((TextView) findViewById(R.id.tv_btn_extract_audio)).setText(TranslationManager.get(this, "audio_extract_btn"));
        ((TextView) findViewById(R.id.tv_orig_vol_label)).setText(TranslationManager.get(this, "audio_original_volume"));
        ((TextView) findViewById(R.id.tv_voiceover_header)).setText(TranslationManager.get(this, "audio_voiceover"));
        tvRecordLabel.setText(TranslationManager.get(this, isRecording ? "audio_record_stop" : "audio_record_start"));
        ((TextView) findViewById(R.id.btn_play_voice)).setText(TranslationManager.get(this, "audio_play"));
        ((TextView) findViewById(R.id.tv_voice_vol_label)).setText(TranslationManager.get(this, "audio_voice_volume"));
        TranslationManager.applyAdaptiveFonts(this, findViewById(R.id.audio_root));
    }

    private void initLaunchers() {
        audioPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                new ActivityResultCallback<Uri>() {
                    @Override
                    public void onActivityResult(Uri uri) {
                        if (uri != null) {
                            try {
                                getContentResolver().takePersistableUriPermission(
                                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            } catch (Exception ignored) {
                            }
                            project.musicUriString = uri.toString();
                            project.musicName = VideoUtils.queryDisplayName(AudioActivity.this, uri);
                            bindState();
                            autoSave();
                        }
                    }
                }
        );

        micPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                new ActivityResultCallback<Boolean>() {
                    @Override
                    public void onActivityResult(Boolean granted) {
                        if (Boolean.TRUE.equals(granted)) {
                            startVoiceRecording();
                        } else {
                            Toast.makeText(AudioActivity.this,
                                    TranslationManager.get(AudioActivity.this, "msg_mic_required"),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                }
        );
    }

    private void initViews() {
        tvMusicName = findViewById(R.id.tv_music_name);
        tvMusicVolPct = findViewById(R.id.tv_music_vol_pct);
        seekMusicVol = findViewById(R.id.seek_music_volume);
        switchMusicLoop = findViewById(R.id.switch_music_loop);

        tvExtractStatus = findViewById(R.id.tv_extract_status);
        tvOrigVolPct = findViewById(R.id.tv_orig_vol_pct);
        seekOrigVol = findViewById(R.id.seek_orig_volume);
        switchOrigAudio = findViewById(R.id.switch_orig_audio);

        waveformView = findViewById(R.id.voice_waveform);
        tvVoiceStatus = findViewById(R.id.tv_voice_status);
        tvRecordLabel = findViewById(R.id.tv_record_btn_label);
        tvVoiceVolPct = findViewById(R.id.tv_voice_vol_pct);
        seekVoiceVol = findViewById(R.id.seek_voice_volume);

        findViewById(R.id.btn_audio_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_audio_done).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(AudioActivity.this);
                autoSave();
                finish();
            }
        });

        findViewById(R.id.btn_pick_music).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(AudioActivity.this);
                audioPickerLauncher.launch(new String[]{"audio/*"});
            }
        });

        findViewById(R.id.btn_clear_music).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                project.musicUriString = "";
                project.musicName = "";
                bindState();
                autoSave();
            }
        });

        switchMusicLoop.setActiveColor(0xFF287BFF);
        switchMusicLoop.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                project.musicLoop = isChecked;
                autoSave();
            }
        });

        seekMusicVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    project.musicVolume = progress / 100f;
                }
                tvMusicVolPct.setText(progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSave();
            }
        });

        findViewById(R.id.btn_extract_audio).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(AudioActivity.this);
                extractAudioFromFirstVideoClip();
            }
        });

        switchOrigAudio.setActiveColor(0xFFFF304F);
        switchOrigAudio.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                for (int i = 0; i < project.clips.size(); i++) {
                    project.clips.get(i).muted = !isChecked;
                }
                autoSave();
            }
        });

        seekOrigVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    float vol = progress / 100f;
                    for (int i = 0; i < project.clips.size(); i++) {
                        project.clips.get(i).volume = vol;
                        project.clips.get(i).muted = (progress == 0);
                    }
                    switchOrigAudio.setChecked(progress > 0, false);
                }
                tvOrigVolPct.setText(progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSave();
            }
        });

        findViewById(R.id.btn_record_voice).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(AudioActivity.this);
                if (isRecording) {
                    stopVoiceRecording();
                } else {
                    if (ContextCompat.checkSelfPermission(AudioActivity.this, Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                        startVoiceRecording();
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
                    }
                }
            }
        });

        findViewById(R.id.btn_play_voice).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playRecordedVoice();
            }
        });

        findViewById(R.id.btn_delete_voice).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                project.voiceUriString = "";
                bindState();
                autoSave();
            }
        });

        seekVoiceVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    project.voiceVolume = progress / 100f;
                }
                tvVoiceVolPct.setText(progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                autoSave();
            }
        });
    }

    private void bindState() {
        if (project.musicUriString != null && !project.musicUriString.isEmpty()) {
            tvMusicName.setText(project.musicName.isEmpty()
                    ? TranslationManager.get(this, "audio_custom_track")
                    : project.musicName);
        } else {
            tvMusicName.setText(TranslationManager.get(this, "audio_no_track"));
        }
        switchMusicLoop.setChecked(project.musicLoop, false);
        int musicPct = Math.round(project.musicVolume * 100f);
        seekMusicVol.setProgress(musicPct);
        tvMusicVolPct.setText(musicPct + "%");

        if (!project.clips.isEmpty()) {
            VideoClipItem first = project.clips.get(0);
            switchOrigAudio.setChecked(!first.muted, false);
            int origPct = Math.round(first.volume * 100f);
            seekOrigVol.setProgress(Math.max(0, Math.min(200, origPct)));
            tvOrigVolPct.setText(origPct + "%");
        }

        if (isRecording) {
            tvVoiceStatus.setText(TranslationManager.get(this, "msg_recording_live"));
        } else if (project.voiceUriString != null && !project.voiceUriString.isEmpty()) {
            String dur = VideoUtils.formatDuration(
                    VideoUtils.queryMediaDurationMs(this, Uri.parse(project.voiceUriString)));
            tvVoiceStatus.setText(TranslationManager.format(this, "audio_voice_ready", dur));
        } else {
            tvVoiceStatus.setText(TranslationManager.get(this, "audio_no_voice"));
        }
        int voicePct = Math.round(project.voiceVolume * 100f);
        seekVoiceVol.setProgress(voicePct);
        tvVoiceVolPct.setText(voicePct + "%");
    }

    private void extractAudioFromFirstVideoClip() {
        VideoClipItem target = null;
        for (int i = 0; i < project.clips.size(); i++) {
            if (!project.clips.get(i).isImageClip) {
                target = project.clips.get(i);
                break;
            }
        }
        if (target == null) {
            Toast.makeText(this, TranslationManager.get(this, "msg_no_video_audio"), Toast.LENGTH_SHORT).show();
            return;
        }
        tvExtractStatus.setText(TranslationManager.get(this, "msg_extracting_audio"));
        File outDir = new File(getCacheDir(), "extracted_audio");
        if (!outDir.exists()) {
            outDir.mkdirs();
        }
        final File outFile = new File(outDir, "extracted_" + System.currentTimeMillis() + ".m4a");

        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(target.uriString));
        EditedMediaItem editedItem = new EditedMediaItem.Builder(mediaItem)
                .setRemoveVideo(true)
                .build();

        extractTransformer = new Transformer.Builder(this)
                .addListener(new Transformer.Listener() {
                    @Override
                    public void onCompleted(Composition composition, ExportResult exportResult) {
                        Uri savedMusicUri = VideoUtils.saveAudioToMusic(
                                AudioActivity.this, outFile, "Angkor_Extracted_" + (System.currentTimeMillis() % 10000));
                        Uri useUri = savedMusicUri != null ? savedMusicUri : Uri.fromFile(outFile);
                        project.musicUriString = useUri.toString();
                        project.musicName = TranslationManager.get(AudioActivity.this, "audio_extracted_track");
                        tvExtractStatus.setText(TranslationManager.get(AudioActivity.this, "msg_extract_done"));
                        bindState();
                        autoSave();
                        Toast.makeText(AudioActivity.this,
                                TranslationManager.get(AudioActivity.this, "msg_extract_ok_toast"),
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(Composition composition, ExportResult exportResult, ExportException exportException) {
                        String err = TranslationManager.get(AudioActivity.this, "msg_extract_err");
                        tvExtractStatus.setText(err);
                        Toast.makeText(AudioActivity.this, err, Toast.LENGTH_SHORT).show();
                    }
                })
                .build();
        extractTransformer.start(editedItem, outFile.getAbsolutePath());
    }

    private void startVoiceRecording() {
        try {
            File dir = new File(getFilesDir(), "voiceovers");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            currentVoiceFile = new File(dir, "voice_" + System.currentTimeMillis() + ".m4a");
            mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setAudioSamplingRate(44100);
            mediaRecorder.setAudioEncodingBitRate(128000);
            mediaRecorder.setOutputFile(currentVoiceFile.getAbsolutePath());
            mediaRecorder.prepare();
            mediaRecorder.start();

            isRecording = true;
            waveformView.setRecordingActive(true);
            tvRecordLabel.setText(TranslationManager.get(this, "audio_record_stop"));
            tvVoiceStatus.setText(TranslationManager.get(this, "msg_recording_live"));
            handler.post(amplitudeTicker);
        } catch (Exception e) {
            Toast.makeText(this,
                    TranslationManager.get(this, "msg_mic_unavail") + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
            isRecording = false;
        }
    }

    private void stopVoiceRecording() {
        isRecording = false;
        handler.removeCallbacks(amplitudeTicker);
        waveformView.setRecordingActive(false);
        tvRecordLabel.setText(TranslationManager.get(this, "audio_record_start"));
        if (mediaRecorder != null) {
            try {
                mediaRecorder.stop();
                mediaRecorder.release();
            } catch (Exception ignored) {
            }
            mediaRecorder = null;
        }
        if (currentVoiceFile != null && currentVoiceFile.exists()) {
            project.voiceUriString = Uri.fromFile(currentVoiceFile).toString();
            bindState();
            autoSave();
        }
    }

    private void playRecordedVoice() {
        if (project.voiceUriString == null || project.voiceUriString.isEmpty()) {
            Toast.makeText(this, TranslationManager.get(this, "msg_record_first"), Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (previewPlayer != null) {
                previewPlayer.release();
            }
            previewPlayer = new MediaPlayer();
            previewPlayer.setDataSource(this, Uri.parse(project.voiceUriString));
            previewPlayer.setVolume(project.voiceVolume, project.voiceVolume);
            previewPlayer.prepare();
            previewPlayer.start();
        } catch (Exception e) {
            Toast.makeText(this, TranslationManager.get(this, "msg_voice_play_err"), Toast.LENGTH_SHORT).show();
        }
    }

    private void autoSave() {
        if (ProjectRepository.getInstance().isAutoSaveEnabled(this)) {
            ProjectRepository.getInstance().saveActiveProject(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isRecording) {
            stopVoiceRecording();
        }
        if (previewPlayer != null) {
            previewPlayer.release();
            previewPlayer = null;
        }
        if (extractTransformer != null) {
            extractTransformer.cancel();
        }
    }
}
