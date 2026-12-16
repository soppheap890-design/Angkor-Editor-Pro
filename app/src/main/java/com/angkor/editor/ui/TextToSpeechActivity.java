package com.angkor.editor.ui;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.io.File;
import java.util.Locale;

public class TextToSpeechActivity extends AppCompatActivity {

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private ProjectRepository repo;

    private EditText etInput;
    private RadioButton rbKm;
    private RadioButton rbFemale;
    private SeekBar sbSpeed;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text_to_speech);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.tts_root));

        repo = ProjectRepository.getInstance(this);
        TranslationManager tm = TranslationManager.getInstance(this);
        ((TextView) findViewById(R.id.tv_tts_title)).setText(tm.get("text_to_speech"));

        etInput = findViewById(R.id.et_tts_input);
        rbKm = findViewById(R.id.rb_tts_km);
        rbFemale = findViewById(R.id.rb_tts_female);
        sbSpeed = findViewById(R.id.sb_tts_speed);
        tvStatus = findViewById(R.id.tv_tts_status);

        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                ttsReady = (status == TextToSpeech.SUCCESS);
                tvStatus.setText(ttsReady ? "TTS Engine Ready" : "TTS Engine Unavailable");
            }
        });

        findViewById(R.id.btn_tts_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_tts_preview).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!ttsReady) return;
                String text = etInput.getText().toString().trim();
                if (text.isEmpty()) return;
                configureTts();
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "angkor_tts_preview");
            }
        });

        findViewById(R.id.btn_tts_export_wav).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!ttsReady) return;
                String text = etInput.getText().toString().trim();
                if (text.isEmpty()) {
                    Toast.makeText(TextToSpeechActivity.this, "Enter text first", Toast.LENGTH_SHORT).show();
                    return;
                }
                configureTts();
                File dir = new File(getFilesDir(), "voiceovers");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, "tts_" + System.currentTimeMillis() + ".wav");
                int code = tts.synthesizeToFile(text, null, out, "angkor_tts_wav");
                if (code == TextToSpeech.SUCCESS) {
                    repo.getActiveProject().voiceoverPath = out.getAbsolutePath();
                    repo.autoSaveActive();
                    tvStatus.setText("Attached WAV: " + out.getAbsolutePath());
                    Toast.makeText(TextToSpeechActivity.this, "Exported & Attached to Timeline", Toast.LENGTH_SHORT).show();
                } else {
                    tvStatus.setText("WAV synthesis failed");
                }
            }
        });
    }

    private void configureTts() {
        Locale loc = rbKm.isChecked() ? new Locale("km", "KH") : Locale.US;
        int res = tts.setLanguage(loc);
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US);
        }
        float rate = Math.max(0.5f, (sbSpeed.getProgress() + 50) / 100f);
        tts.setSpeechRate(rate);
        tts.setPitch(rbFemale.isChecked() ? 1.15f : 0.85f);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }
}
