package com.angkor.editor.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class SpeechToTextActivity extends AppCompatActivity {

    private SpeechRecognizer recognizer;
    private RadioButton rbKm;
    private TextView tvStatus;
    private EditText etTranscript;
    private ProjectRepository repo;

    private final ActivityResultLauncher<String> micPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), new ActivityResultCallback<Boolean>() {
                @Override
                public void onActivityResult(Boolean granted) {
                    if (Boolean.TRUE.equals(granted)) {
                        startListening();
                    } else {
                        tvStatus.setText("Microphone permission denied");
                    }
                }
            });

    private final ActivityResultLauncher<String> createSrtLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/x-subrip"), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri == null) return;
                    try {
                        OutputStream os = getContentResolver().openOutputStream(uri);
                        if (os != null) {
                            String txt = etTranscript.getText().toString().trim();
                            String srt = "1\n00:00:00,000 --> 00:00:05,000\n" + txt + "\n";
                            os.write(srt.getBytes(StandardCharsets.UTF_8));
                            os.close();
                            Toast.makeText(SpeechToTextActivity.this, "Exported .SRT", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(SpeechToTextActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_speech_to_text);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.stt_root));

        repo = ProjectRepository.getInstance(this);
        TranslationManager tm = TranslationManager.getInstance(this);
        ((TextView) findViewById(R.id.tv_stt_title)).setText(tm.get("speech_to_text"));

        rbKm = findViewById(R.id.rb_stt_km);
        tvStatus = findViewById(R.id.tv_stt_status);
        etTranscript = findViewById(R.id.et_stt_transcript);

        findViewById(R.id.btn_stt_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_stt_listen).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ContextCompat.checkSelfPermission(SpeechToTextActivity.this, Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
                    return;
                }
                startListening();
            }
        });

        findViewById(R.id.btn_stt_add_caption).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = etTranscript.getText().toString().trim();
                if (text.isEmpty()) return;
                repo.pushUndoSnapshot();
                TextLayerItem t = new TextLayerItem(text);
                repo.getActiveProject().textLayers.add(t);
                repo.autoSaveActive();
                Toast.makeText(SpeechToTextActivity.this, "Added subtitle layer", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_stt_export_srt).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = etTranscript.getText().toString().trim();
                if (text.isEmpty()) {
                    Toast.makeText(SpeechToTextActivity.this, "Transcript is empty", Toast.LENGTH_SHORT).show();
                    return;
                }
                createSrtLauncher.launch("angkor_captions_" + System.currentTimeMillis() + ".srt");
            }
        });
    }

    private void startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tvStatus.setText("Speech recognition service unavailable on this device. You can type subtitles manually below.");
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                    tvStatus.setText("Listening...");
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                    tvStatus.setText("Processing...");
                }

                @Override
                public void onError(int error) {
                    tvStatus.setText("Speech error code: " + error);
                }

                @Override
                public void onResults(Bundle results) {
                    ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (list != null && !list.isEmpty()) {
                        String existing = etTranscript.getText().toString().trim();
                        String joined = existing.isEmpty() ? list.get(0) : existing + "\n" + list.get(0);
                        etTranscript.setText(joined);
                        tvStatus.setText("Done");
                    }
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, rbKm.isChecked() ? "km-KH" : "en-US");
        recognizer.startListening(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
    }
}
