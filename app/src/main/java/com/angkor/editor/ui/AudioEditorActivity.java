package com.angkor.editor.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.media.VoiceRecorderManager;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.util.MediaInfoHelper;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;

public class AudioEditorActivity extends AppCompatActivity {

    private ProjectRepository repo;
    private TranslationManager tm;
    private VoiceRecorderManager recorder;
    private boolean recording = false;

    private TextView tvBgmSelected;
    private TextView tvVoiceStatus;
    private Button btnToggleRecord;
    private SeekBar sbVideoVol;
    private SeekBar sbBgmVol;
    private SeekBar sbVoiceVol;
    private SwitchCompat swFadeIn;
    private SwitchCompat swFadeOut;
    private SwitchCompat swNr;
    private SwitchCompat swExtractAudio;

    private final ActivityResultLauncher<String> audioPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri == null) return;
                    EditorProject p = repo.getActiveProject();
                    repo.pushUndoSnapshot();
                    p.bgmUriString = uri.toString();
                    p.bgmName = MediaInfoHelper.resolveName(AudioEditorActivity.this, uri);
                    repo.autoSaveActive();
                    tvBgmSelected.setText(p.bgmName);
                }
            });

    private final ActivityResultLauncher<String> micPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), new ActivityResultCallback<Boolean>() {
                @Override
                public void onActivityResult(Boolean granted) {
                    if (Boolean.TRUE.equals(granted)) {
                        toggleRecording();
                    } else {
                        Toast.makeText(AudioEditorActivity.this, "Microphone permission denied", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio_editor);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.audio_editor_root));

        repo = ProjectRepository.getInstance(this);
        tm = TranslationManager.getInstance(this);
        recorder = new VoiceRecorderManager(this);

        bindViews();
        loadFromProject();
        wireListeners();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        recorder.release();
    }

    private void bindViews() {
        tvBgmSelected = findViewById(R.id.tv_bgm_selected);
        tvVoiceStatus = findViewById(R.id.tv_voice_status);
        btnToggleRecord = findViewById(R.id.btn_toggle_record);
        sbVideoVol = findViewById(R.id.sb_video_vol);
        sbBgmVol = findViewById(R.id.sb_bgm_vol);
        sbVoiceVol = findViewById(R.id.sb_voice_vol);
        swFadeIn = findViewById(R.id.sw_audio_fade_in);
        swFadeOut = findViewById(R.id.sw_audio_fade_out);
        swNr = findViewById(R.id.sw_audio_nr);
        swExtractAudio = findViewById(R.id.sw_extract_audio);
        ((TextView) findViewById(R.id.tv_audio_title)).setText(tm.get("audio_editor"));
    }

    private void loadFromProject() {
        EditorProject p = repo.getActiveProject();
        tvBgmSelected.setText(p.bgmName != null && !p.bgmName.isEmpty() ? p.bgmName : "No BGM Selected");
        if (p.voiceoverPath != null && !p.voiceoverPath.isEmpty()) {
            tvVoiceStatus.setText("Voiceover: " + p.voiceoverPath);
        }
        sbVideoVol.setProgress((int) (p.videoVolume * 100f));
        sbBgmVol.setProgress((int) (p.bgmVolume * 100f));
        sbVoiceVol.setProgress((int) (p.voiceoverVolume * 100f));
        swFadeIn.setChecked(p.audioFadeIn);
        swFadeOut.setChecked(p.audioFadeOut);
        swNr.setChecked(p.noiseReduction);
        swExtractAudio.setChecked(p.extractAudioOnly);
    }

    private void wireListeners() {
        findViewById(R.id.btn_audio_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_pick_bgm).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                audioPicker.launch("audio/*");
            }
        });

        findViewById(R.id.btn_clear_bgm).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                p.bgmUriString = "";
                p.bgmName = "";
                repo.autoSaveActive();
                tvBgmSelected.setText("No BGM Selected");
            }
        });

        btnToggleRecord.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ContextCompat.checkSelfPermission(AudioEditorActivity.this, Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
                    return;
                }
                toggleRecording();
            }
        });

        SeekBar.OnSeekBarChangeListener volListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                EditorProject p = repo.getActiveProject();
                p.videoVolume = sbVideoVol.getProgress() / 100f;
                p.bgmVolume = sbBgmVol.getProgress() / 100f;
                p.voiceoverVolume = sbVoiceVol.getProgress() / 100f;
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                repo.autoSaveActive();
            }
        };
        sbVideoVol.setOnSeekBarChangeListener(volListener);
        sbBgmVol.setOnSeekBarChangeListener(volListener);
        sbVoiceVol.setOnSeekBarChangeListener(volListener);

        View.OnClickListener switchSave = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditorProject p = repo.getActiveProject();
                p.audioFadeIn = swFadeIn.isChecked();
                p.audioFadeOut = swFadeOut.isChecked();
                p.noiseReduction = swNr.isChecked();
                p.extractAudioOnly = swExtractAudio.isChecked();
                repo.autoSaveActive();
            }
        };
        swFadeIn.setOnClickListener(switchSave);
        swFadeOut.setOnClickListener(switchSave);
        swNr.setOnClickListener(switchSave);
        swExtractAudio.setOnClickListener(switchSave);
    }

    private void toggleRecording() {
        if (!recording) {
            try {
                recorder.startRecording();
                recording = true;
                btnToggleRecord.setText("Stop Recording");
                tvVoiceStatus.setText("Recording...");
            } catch (Exception e) {
                Toast.makeText(this, "Mic unavailable: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } else {
            String path = recorder.stopRecording();
            recording = false;
            btnToggleRecord.setText("Start Voice Recording");
            if (path != null) {
                repo.getActiveProject().voiceoverPath = path;
                repo.autoSaveActive();
                tvVoiceStatus.setText("Saved: " + path);
            } else {
                tvVoiceStatus.setText("Voice Recording: Ready");
            }
        }
    }
}
