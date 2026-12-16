package com.angkor.editor.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RadioButton;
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
import java.util.ArrayList;
import java.util.List;

public class ExportActivity extends AppCompatActivity {

    private static final int[] ALL_FPS = new int[]{24, 30, 60, 120};
    private static final String[] QUALITY_LABELS = new String[]{"High (MP4)", "Balanced (MP4)", "Compact (MP4)"};
    private static final String[] BITRATE_LABELS = new String[]{"Auto", "8 Mbps", "16 Mbps", "35 Mbps"};
    private static final int[] BITRATE_BPS = new int[]{0, 8_000_000, 16_000_000, 35_000_000};
    private static final String MIME_AVC = "video/avc";

    private TranslationManager tm;
    private ProjectRepository repo;
    private Media3ExportManager exportManager;

    private TextView tvCaps;
    private TextView tvStatus;
    private TextView tvHistoryList;
    private RadioGroup rgRes;
    private RadioButton rb720;
    private RadioButton rb1080;
    private RadioButton rb2k;
    private RadioButton rb4k;
    private Spinner spFps;
    private Spinner spQuality;
    private Spinner spBitrate;
    private ProgressBar progressBar;
    private Button btnStart;
    private Button btnCancel;

    private final List<Integer> supportedFpsValues = new ArrayList<Integer>();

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
        filterHardwareSupportedResolutions();
        refreshSupportedFps();
        wireListeners();
        refreshHistory();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        exportManager.cancel();
    }

    private void bindViews() {
        tvCaps = findViewById(R.id.tv_export_caps);
        tvStatus = findViewById(R.id.tv_export_status);
        tvHistoryList = findViewById(R.id.tv_export_history_list);
        rgRes = findViewById(R.id.rg_export_res);
        rb720 = findViewById(R.id.rb_res_720);
        rb1080 = findViewById(R.id.rb_res_1080);
        rb2k = findViewById(R.id.rb_res_2k);
        rb4k = findViewById(R.id.rb_res_4k);
        spFps = findViewById(R.id.sp_export_fps);
        spQuality = findViewById(R.id.sp_export_quality);
        spBitrate = findViewById(R.id.sp_export_bitrate);
        progressBar = findViewById(R.id.pb_export_progress);
        btnStart = findViewById(R.id.btn_start_export);
        btnCancel = findViewById(R.id.btn_cancel_export);

        ((TextView) findViewById(R.id.tv_export_title)).setText(tm.get("export_settings"));
        ((TextView) findViewById(R.id.tv_export_res_label)).setText(tm.get("resolution_label"));
        ((TextView) findViewById(R.id.tv_export_fps_label)).setText(tm.get("fps_label"));
        ((TextView) findViewById(R.id.tv_export_quality_label)).setText(tm.get("quality_label"));
        ((TextView) findViewById(R.id.tv_export_bitrate_label)).setText(tm.get("bitrate_label"));
        ((TextView) findViewById(R.id.tv_export_history_header)).setText(tm.get("export_history"));
        btnStart.setText(tm.get("start_export"));
        btnCancel.setText(tm.get("cancel_export"));

        spQuality.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, QUALITY_LABELS));
        spBitrate.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, BITRATE_LABELS));
    }

    private void filterHardwareSupportedResolutions() {
        boolean sup720 = MediaCodecCapabilityHelper.isVideoConfigSupported(MIME_AVC, 1280, 720, 30);
        boolean sup1080 = MediaCodecCapabilityHelper.isVideoConfigSupported(MIME_AVC, 1920, 1080, 30);
        boolean sup2k = MediaCodecCapabilityHelper.isVideoConfigSupported(MIME_AVC, 2560, 1440, 30);
        boolean sup4k = MediaCodecCapabilityHelper.isVideoConfigSupported(MIME_AVC, 3840, 2160, 30);

        // Always keep 720p as universal safe baseline if device codec probe returns sparse info
        rb720.setVisibility(View.VISIBLE);
        rb1080.setVisibility(sup1080 || !sup720 ? View.VISIBLE : View.GONE);
        rb2k.setVisibility(sup2k ? View.VISIBLE : View.GONE);
        rb4k.setVisibility(sup4k ? View.VISIBLE : View.GONE);

        if (rb1080.getVisibility() == View.VISIBLE) {
            rb1080.setChecked(true);
        } else {
            rb720.setChecked(true);
        }
    }

    private void refreshSupportedFps() {
        int w = getSelectedWidth();
        int h = getSelectedHeight();
        supportedFpsValues.clear();
        List<String> labels = new ArrayList<String>();
        for (int i = 0; i < ALL_FPS.length; i++) {
            int fps = ALL_FPS[i];
            if (MediaCodecCapabilityHelper.isVideoConfigSupported(MIME_AVC, w, h, fps)) {
                supportedFpsValues.add(fps);
                labels.add(fps + " FPS");
            }
        }
        if (supportedFpsValues.isEmpty()) {
            supportedFpsValues.add(30);
            labels.add("30 FPS");
        }
        spFps.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        int idx30 = supportedFpsValues.indexOf(30);
        if (idx30 >= 0) {
            spFps.setSelection(idx30);
        }
        tvCaps.setText("MP4 H.264 • " + w + "x" + h + " • " + Media3ExportManager.getAvailableStorageMb(this) + " MB free");
    }

    private void wireListeners() {
        findViewById(R.id.btn_export_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
        });

        rgRes.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                refreshSupportedFps();
            }
        });

        spFps.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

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
        if (id == R.id.rb_res_720) return 1280;
        if (id == R.id.rb_res_2k) return 2560;
        if (id == R.id.rb_res_4k) return 3840;
        return 1920;
    }

    private int getSelectedHeight() {
        int id = rgRes.getCheckedRadioButtonId();
        if (id == R.id.rb_res_720) return 720;
        if (id == R.id.rb_res_2k) return 1440;
        if (id == R.id.rb_res_4k) return 2160;
        return 1080;
    }

    private int computeBitrateBps() {
        int pos = Math.max(0, spBitrate.getSelectedItemPosition());
        int chosen = BITRATE_BPS[pos];
        if (chosen > 0) return chosen;

        int qIdx = Math.max(0, spQuality.getSelectedItemPosition());
        if (qIdx == 0) return 18_000_000; // High
        if (qIdx == 2) return 5_000_000;  // Compact
        return 10_000_000;                // Balanced
    }

    private void startExport() {
        EditorProject project = repo.getActiveProject();
        if (project.clips.isEmpty()) {
            Toast.makeText(this, tm.get("no_clips"), Toast.LENGTH_SHORT).show();
            return;
        }
        final int h = getSelectedHeight();
        int fpsPos = Math.max(0, spFps.getSelectedItemPosition());
        final int fps = fpsPos < supportedFpsValues.size() ? supportedFpsValues.get(fpsPos) : 30;
        int bitrate = computeBitrateBps();

        btnStart.setEnabled(false);
        btnCancel.setEnabled(true);
        progressBar.setProgress(0);
        tvStatus.setText("Exporting...");

        exportManager.exportProject(this, project, h, MIME_AVC, bitrate, new Media3ExportManager.ExportCallback() {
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
