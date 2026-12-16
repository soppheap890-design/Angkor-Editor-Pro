package com.angkor.editor.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.ai.AiGeminiService;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;

public class AiAutoGenActivity extends AppCompatActivity {

    private static final String[] STYLES = new String[]{
            "Cinematic", "Gaming", "Anime", "Documentary", "Travel", "Social Media", "Professional", "Music Video"
    };
    private static final String[] DURATIONS = new String[]{"15s", "30s", "60s", "2m", "5m"};
    private static final String[] ASPECTS = new String[]{"9:16 Vertical", "16:9 Landscape", "1:1 Square"};

    private AiGeminiService aiService;
    private ProjectRepository repo;
    private TranslationManager tm;
    private EditText etPrompt;
    private Spinner spStyle;
    private Spinner spDuration;
    private Spinner spAspect;
    private ProgressBar progressBar;
    private TextView tvOutput;
    private String lastPlan = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_auto_gen);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.ai_autogen_root));

        aiService = new AiGeminiService();
        repo = ProjectRepository.getInstance(this);
        tm = TranslationManager.getInstance(this);

        etPrompt = findViewById(R.id.et_ai_prompt);
        spStyle = findViewById(R.id.sp_ai_style);
        spDuration = findViewById(R.id.sp_ai_duration);
        spAspect = findViewById(R.id.sp_ai_aspect);
        progressBar = findViewById(R.id.pb_ai_autogen);
        tvOutput = findViewById(R.id.tv_ai_plan_output);

        ((TextView) findViewById(R.id.tv_autogen_title)).setText(tm.get("ai_auto_gen"));
        spStyle.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, STYLES));
        spDuration.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, DURATIONS));
        spAspect.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, ASPECTS));

        findViewById(R.id.btn_autogen_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_ai_generate_plan).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String prompt = etPrompt.getText().toString().trim();
                if (prompt.isEmpty()) {
                    Toast.makeText(AiAutoGenActivity.this, "Please enter a prompt", Toast.LENGTH_SHORT).show();
                    return;
                }
                progressBar.setVisibility(View.VISIBLE);
                tvOutput.setText("Generating AI Director plan...");
                String style = STYLES[spStyle.getSelectedItemPosition()];
                String dur = DURATIONS[spDuration.getSelectedItemPosition()];
                String aspect = ASPECTS[spAspect.getSelectedItemPosition()];
                aiService.generateEditingPlan(prompt, style, dur, aspect, new AiGeminiService.AiCallback() {
                    @Override
                    public void onResult(String responseText) {
                        progressBar.setVisibility(View.GONE);
                        lastPlan = responseText;
                        tvOutput.setText(responseText);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        progressBar.setVisibility(View.GONE);
                        tvOutput.setText(errorMessage);
                    }
                });
            }
        });

        findViewById(R.id.btn_ai_apply_project).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                repo.pushUndoSnapshot();
                EditorProject p = repo.getActiveProject();
                String style = STYLES[spStyle.getSelectedItemPosition()];
                if ("Gaming".equals(style) || "Anime".equals(style)) {
                    p.filterPreset = "NEON";
                    p.transitionPreset = "ZOOM";
                } else if ("Documentary".equals(style)) {
                    p.filterPreset = "NOIR";
                    p.transitionPreset = "CROSSFADE";
                } else {
                    p.filterPreset = "VIVID";
                    p.transitionPreset = "CROSSFADE";
                }
                String titleLine = etPrompt.getText().toString().trim();
                if (!titleLine.isEmpty()) {
                    TextLayerItem t = new TextLayerItem(titleLine.length() > 40 ? titleLine.substring(0, 40) : titleLine);
                    p.textLayers.add(t);
                } else if (!lastPlan.isEmpty()) {
                    p.textLayers.add(new TextLayerItem("Angkor AI Cut"));
                }
                repo.autoSaveActive();
                startActivity(new Intent(AiAutoGenActivity.this, VideoEditorActivity.class));
            }
        });
    }
}
