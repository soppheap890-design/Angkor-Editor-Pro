package com.angkor.editor.ui;

import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.util.ArrayList;
import java.util.List;

public class ImageEditorActivity extends AppCompatActivity {

    private static final String[] IMG_FILTERS = new String[]{"NORMAL", "VIVID", "NOIR", "WARM"};
    private static final String[] IMG_ANIMS = new String[]{"NONE", "PULSE", "FLOATING", "SHAKE", "BLINK"};

    private ProjectRepository repo;
    private TranslationManager tm;
    private int selectedIdx = 0;
    private boolean binding = false;

    private ImageView ivPreview;
    private Spinner spLayers;
    private SeekBar sbOpacity;
    private SeekBar sbScale;
    private SeekBar sbRotation;
    private Spinner spFilter;
    private Spinner spAnim;
    private EditText etStartMs;
    private EditText etEndMs;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImagesLauncher =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(8), new ActivityResultCallback<List<Uri>>() {
                @Override
                public void onActivityResult(List<Uri> uris) {
                    if (uris == null || uris.isEmpty()) return;
                    repo.pushUndoSnapshot();
                    for (int i = 0; i < uris.size(); i++) {
                        ImageLayerItem item = new ImageLayerItem(uris.get(i).toString(), "", false, "IMAGE");
                        repo.getActiveProject().imageLayers.add(item);
                    }
                    selectedIdx = repo.getActiveProject().imageLayers.size() - 1;
                    repo.autoSaveActive();
                    refreshLayerSpinner();
                    loadSelectedToUi();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_editor);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.image_editor_root));

        repo = ProjectRepository.getInstance(this);
        tm = TranslationManager.getInstance(this);

        bindViews();
        spFilter.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, IMG_FILTERS));
        spAnim.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, IMG_ANIMS));
        refreshLayerSpinner();
        wireListeners();
        loadSelectedToUi();
    }

    private void bindViews() {
        ivPreview = findViewById(R.id.iv_img_preview);
        spLayers = findViewById(R.id.sp_img_layers);
        sbOpacity = findViewById(R.id.sb_img_opacity);
        sbScale = findViewById(R.id.sb_img_scale);
        sbRotation = findViewById(R.id.sb_img_rotation);
        spFilter = findViewById(R.id.sp_img_filter);
        spAnim = findViewById(R.id.sp_img_anim);
        etStartMs = findViewById(R.id.et_img_start_ms);
        etEndMs = findViewById(R.id.et_img_end_ms);
    }

    private void refreshLayerSpinner() {
        List<ImageLayerItem> list = repo.getActiveProject().imageLayers;
        List<String> labels = new ArrayList<String>();
        for (int i = 0; i < list.size(); i++) {
            ImageLayerItem m = list.get(i);
            labels.add((i + 1) + ". " + (m.isSticker ? m.stickerEmoji : m.category));
        }
        if (labels.isEmpty()) labels.add("No Image Layer");
        spLayers.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        if (selectedIdx >= list.size()) selectedIdx = Math.max(0, list.size() - 1);
        if (!list.isEmpty()) spLayers.setSelection(selectedIdx);
    }

    private void wireListeners() {
        findViewById(R.id.btn_img_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_img_import).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImagesLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            }
        });

        findViewById(R.id.btn_img_delete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<ImageLayerItem> list = repo.getActiveProject().imageLayers;
                if (list.isEmpty()) return;
                repo.pushUndoSnapshot();
                list.remove(selectedIdx);
                selectedIdx = Math.max(0, selectedIdx - 1);
                repo.autoSaveActive();
                refreshLayerSpinner();
                loadSelectedToUi();
            }
        });

        findViewById(R.id.btn_img_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ImageLayerItem m = getCurrent();
                if (m != null) {
                    try {
                        long s = Long.parseLong(etStartMs.getText().toString().trim());
                        long e = Long.parseLong(etEndMs.getText().toString().trim());
                        m.startMs = Math.max(0L, s);
                        m.endMs = Math.max(m.startMs + 300L, e);
                    } catch (Exception ignored) {
                    }
                    repo.autoSaveActive();
                }
                Toast.makeText(ImageEditorActivity.this, tm.get("save"), Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        spLayers.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (binding) return;
                selectedIdx = pos;
                loadSelectedToUi();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        SeekBar.OnSeekBarChangeListener sbListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || binding) return;
                ImageLayerItem m = getCurrent();
                if (m == null) return;
                m.opacity = Math.max(0.1f, sbOpacity.getProgress() / 100f);
                m.scale = Math.max(0.3f, (sbScale.getProgress() + 30) / 100f);
                m.rotationDegrees = sbRotation.getProgress() - 180f;
                applyPreview(m);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
        sbOpacity.setOnSeekBarChangeListener(sbListener);
        sbScale.setOnSeekBarChangeListener(sbListener);
        sbRotation.setOnSeekBarChangeListener(sbListener);

        spFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (!binding && getCurrent() != null) {
                    getCurrent().filterPreset = IMG_FILTERS[pos];
                    applyPreview(getCurrent());
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spAnim.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (!binding && getCurrent() != null) {
                    getCurrent().loopAnim = IMG_ANIMS[pos];
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadSelectedToUi() {
        ImageLayerItem m = getCurrent();
        if (m == null) {
            ivPreview.setImageResource(R.drawable.img_angkor_hero_1797423543531);
            return;
        }
        binding = true;
        sbOpacity.setProgress((int) (m.opacity * 100f));
        sbScale.setProgress(Math.max(0, Math.min(250, (int) (m.scale * 100f) - 30)));
        sbRotation.setProgress((int) (m.rotationDegrees + 180f));
        etStartMs.setText(String.valueOf(m.startMs));
        etEndMs.setText(String.valueOf(m.endMs));
        for (int i = 0; i < IMG_FILTERS.length; i++) {
            if (IMG_FILTERS[i].equals(m.filterPreset)) spFilter.setSelection(i);
        }
        for (int i = 0; i < IMG_ANIMS.length; i++) {
            if (IMG_ANIMS[i].equals(m.loopAnim)) spAnim.setSelection(i);
        }
        applyPreview(m);
        binding = false;
    }

    private void applyPreview(ImageLayerItem m) {
        if (m.uriString != null && !m.uriString.isEmpty()) {
            ivPreview.setImageURI(Uri.parse(m.uriString));
        } else {
            ivPreview.setImageResource(R.drawable.ic_angkor_logo_1797423543387);
        }
        ivPreview.setAlpha(m.opacity);
        ivPreview.setScaleX(m.scale);
        ivPreview.setScaleY(m.scale);
        ivPreview.setRotation(m.rotationDegrees);

        ColorMatrix cm = new ColorMatrix();
        if ("NOIR".equals(m.filterPreset)) {
            cm.setSaturation(0f);
        } else if ("VIVID".equals(m.filterPreset)) {
            cm.setSaturation(1.6f);
        } else if ("WARM".equals(m.filterPreset)) {
            cm.setScale(1.15f, 1.02f, 0.85f, 1f);
        }
        ivPreview.setColorFilter(new ColorMatrixColorFilter(cm));
    }

    private ImageLayerItem getCurrent() {
        List<ImageLayerItem> list = repo.getActiveProject().imageLayers;
        if (list.isEmpty()) return null;
        if (selectedIdx < 0 || selectedIdx >= list.size()) selectedIdx = 0;
        return list.get(selectedIdx);
    }
}
