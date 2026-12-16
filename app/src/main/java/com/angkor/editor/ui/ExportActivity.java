package com.angkor.editor.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.media.Media3ExportManager;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.util.MediaCodecCapabilityHelper;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.util.List;

public class ExportActivity extends AppCompatActivity {

    private static final String[] FPS_LABELS = new String[]{"24 FPS", "30 FPS", "60 FPS", "90 FPS", "120 FPS"};
    private static final int[] FPS_VALUES = new int[]{24, 30, 60, 90, 120};
    private static final String[] CODECS = new String[]{"H.264 (video/avc)", "H.265 HEVC (video/hevc)"};
    private static final String[] MIME_TYPES = new String[]{"video/avc", "video/hevc"};

    private TranslationManager tm;
    private ProjectRepository repo;
    private Media3ExportManager exportManager;

    private TextView tvCaps;
    private TextView tvStorage;
    private TextView tvStatus;
    private TextView tvHistoryList;
    private RadioGroup rgRes;
    private Spinner spFps;
    private Spinner spCodec;
    private ProgressBar progressBar;
    private Button btnStart;
    private Button btnCancel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_export);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.export_root));

        tm = TranslationManager.getInstance(this);
        repo = ProjectRepository.getInstance(this);
        exportManager = new Media3ExportManager();

        bindViews();
        wireListeners();
        updateCapabilitiesDisplay();
        refreshHistory();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        exportManager.cancel();
    }

    private void bindViews() {
        tvCaps = findViewById(R.id.tv_export_caps);
        tvStorage = findViewById(R.id.tv_export_storage);
        tvStatus = findViewById(R.id.tv_export_status);
        tvHistoryList = findViewById(R.id.tv_export_history_list);
        rgRes = findViewById(R.id.rg_export_res);
        spFps = findViewById(R.id.sp_export_fps);
        spCodec = findViewById(R.id.sp_export_codec);
        progressBar = findViewById(R.id.pb_export_progress);
        btnStart = findViewById(R.id.btn_start_export);
        btnCancel = findViewById(R.id.btn_cancel_export);

        ((TextView) findViewById(R.id.tv_export_title)).setText(tm.get("export_settings"));
        ((TextView) findViewById(R.id.tv_export_history_header)).setText(tm.get("export_history"));
        btnStart.setText(tm.get("start_export"));
        btnCancel.setText(tm.get("cancel_export"));

        spFps.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, FPS_LABELS));
        spFps.setSelection(1); // 30 FPS default
        spCodec.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, CODECS));

        long freeMb = Media3ExportManager.getAvailableStorageMb(this);
        tvStorage.setText("Available Storage: " + freeMb + " MB");
    }

    private void wireListeners() {
        findViewById(R.id.btn_export_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        rgRes.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                updateCapabilitiesDisplay();
            }
        });

        AdapterView.OnItemSelectedListener capUpdater = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateCapabilitiesDisplay();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spFps.setOnItemSelectedListener(capUpdater);
        spCodec.setOnItemSelectedListener(capUpdater);

        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startExport();
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportManager.cancel();
                btnStart.setEnabled(true);
                btnCancel.setEnabled(false);
                tvStatus.setText(tm.get("cancel"));
            }
        });
    }

    private int getSelectedWidth() {
        int id = rgRes.getCheckedRadioButtonId();
        if (id == R.id.rb_res_480) return 854;
        if (id == R.id.rb_res_720) return 1280;
        if (id == R.id.rb_res_2k) return 2560;
        if (id == R.id.rb_res_4k) return 3840;
        return 1920;
    }

    private int getSelectedHeight() {
        int id = rgRes.getCheckedRadioButtonId();
        if (id == R.id.rb_res_480) return 480;
        if (id == R.id.rb_res_720) return 720;
        if (id == R.id.rb_res_2k) return 1440;
        if (id == R.id.rb_res_4k) return 2160;
        return 1080;
    }

    private void updateCapabilitiesDisplay() {
        String mime = MIME_TYPES[Math.max(0, spCodec.getSelectedItemPosition())];
        int w = getSelectedWidth();
        int h = getSelectedHeight();
        int fps = FPS_VALUES[Math.max(0, spFps.getSelectedItemPosition())];
        boolean supported = MediaCodecCapabilityHelper.isVideoConfigSupported(mime, w, h, fps);
        String summary = MediaCodecCapabilityHelper.describeDeviceSupport(mime);
        tvCaps.setText(summary + "\nSelected (" + w + "x" + h + "@" + fps + "fps): " + (supported ? "SUPPORTED" : "UNSUPPORTED ON DEVICE"));
        tvCaps.setTextColor(supported ? 0xFF10B981 : 0xFFFF304F);
    }

    private void startExport() {
        EditorProject project = repo.getActiveProject();
        if (project.clips.isEmpty()) {
            Toast.makeText(this, tm.get("no_clips"), Toast.LENGTH_SHORT).show();
            return;
        }
        String mime = MIME_TYPES[Math.max(0, spCodec.getSelectedItemPosition())];
        int w = getSelectedWidth();
        int h = getSelectedHeight();
        int fps = FPS_VALUES[Math.max(0, spFps.getSelectedItemPosition())];
        if (!project.extractAudioOnly && !MediaCodecCapabilityHelper.isVideoConfigSupported(mime, w, h, fps)) {
            String msg = (h >= 2160 && fps >= 120)
                    ? tm.get("unsupported_4k_120")
                    : ("Device encoder does not support " + w + "x" + h + " @ " + fps + " FPS");
            tvStatus.setText(msg);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            return;
        }

        btnStart.setEnabled(false);
        btnCancel.setEnabled(true);
        progressBar.setProgress(0);
        tvStatus.setText("Exporting...");

        exportManager.exportProject(this, project, h, mime, new Media3ExportManager.ExportCallback() {
            @Override
            public void onProgress(int percent) {
                progressBar.setProgress(percent);
                tvStatus.setText("Exporting " + percent + "%");
            }

            @Override
            public void onSuccess(String displayName) {
                btnStart.setEnabled(true);
                btnCancel.setEnabled(false);
                tvStatus.setText(tm.get("export_success") + " (" + displayName + ")");
                repo.addExportHistory(displayName + " • " + h + "p@" + fps + "fps");
                refreshHistory();
                Toast.makeText(ExportActivity.this, tm.get("export_success"), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onError(String message) {
                btnStart.setEnabled(true);
                btnCancel.setEnabled(false);
                tvStatus.setText(tm.get("export_failed") + message);
            }
        });
    }

    private void refreshHistory() {
        List<String> list = repo.getExportHistory();
        if (list.isEmpty()) {
            tvHistoryList.setText("No exports yet.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            sb.append("• ").append(list.get(i)).append("\n");
        }
        tvHistoryList.setText(sb.toString().trim());
    }
}
