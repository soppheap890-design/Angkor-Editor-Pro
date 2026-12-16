package com.angkor.editor.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.util.FontManager;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.util.ArrayList;
import java.util.List;

public class TextEditorActivity extends AppCompatActivity {

    private static final String[] WEIGHTS = new String[]{
            "REGULAR", "BOLD", "ITALIC", "THIN", "LIGHT", "MEDIUM", "SEMI_BOLD", "EXTRA_BOLD"
    };
    private static final String[] ENTRANCE_ANIMS = new String[]{
            "NONE", "FADE_IN", "SLIDE_UP", "SLIDE_DOWN", "SLIDE_LEFT", "SLIDE_RIGHT", "ZOOM_IN", "BOUNCE_IN", "TYPEWRITER"
    };
    private static final String[] EXIT_ANIMS = new String[]{
            "NONE", "FADE_OUT", "SLIDE_OUT", "ZOOM_OUT", "BOUNCE_OUT"
    };
    private static final String[] LOOP_ANIMS = new String[]{
            "NONE", "PULSE", "FLOATING", "SHAKE", "SWING", "BLINK"
    };
    private static final int[] PALETTE = new int[]{
            0xFFFFFFFF, 0xFFFF304F, 0xFF287BFF, 0xFFF59E0B, 0xFF10B981, 0xFFA855F7, 0xFF08090D
    };

    private ProjectRepository repo;
    private TranslationManager tm;
    private List<FontManager.FontEntry> fontList = new ArrayList<FontManager.FontEntry>();
    private int selectedLayerIndex = 0;
    private boolean binding = false;

    private TextView tvLivePreview;
    private TextView tvSizeLabel;
    private Spinner spLayers;
    private EditText etContent;
    private Spinner spFont;
    private Spinner spWeight;
    private SeekBar sbFontSize;
    private LinearLayout llColors;
    private SwitchCompat swGradient;
    private SwitchCompat swShadow;
    private SwitchCompat swBackground;
    private SeekBar sbOpacity;
    private SeekBar sbRotation;
    private SeekBar sbLetterSpacing;
    private Spinner spAnimIn;
    private Spinner spAnimOut;
    private Spinner spAnimLoop;
    private EditText etStartMs;
    private EditText etEndMs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text_editor);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.text_editor_root));

        repo = ProjectRepository.getInstance(this);
        tm = TranslationManager.getInstance(this);

        ensureAtLeastOneTextLayer();
        bindViews();
        populateSpinners();
        buildColorSwatches();
        wireListeners();
        loadSelectedLayerToUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshFontSpinner();
        loadSelectedLayerToUi();
    }

    private void ensureAtLeastOneTextLayer() {
        EditorProject p = repo.getActiveProject();
        if (p.textLayers.isEmpty()) {
            p.textLayers.add(new TextLayerItem("សួស្តី Angkor Editor"));
            repo.autoSaveActive();
        }
    }

    private void bindViews() {
        tvLivePreview = findViewById(R.id.tv_text_live_preview);
        tvSizeLabel = findViewById(R.id.tv_font_size_label);
        spLayers = findViewById(R.id.sp_text_layers);
        etContent = findViewById(R.id.et_text_content);
        spFont = findViewById(R.id.sp_text_font);
        spWeight = findViewById(R.id.sp_text_weight);
        sbFontSize = findViewById(R.id.sb_font_size);
        llColors = findViewById(R.id.ll_text_colors);
        swGradient = findViewById(R.id.sw_text_gradient);
        swShadow = findViewById(R.id.sw_text_shadow);
        swBackground = findViewById(R.id.sw_text_background);
        sbOpacity = findViewById(R.id.sb_text_opacity);
        sbRotation = findViewById(R.id.sb_text_rotation);
        sbLetterSpacing = findViewById(R.id.sb_text_letter_spacing);
        spAnimIn = findViewById(R.id.sp_text_anim_in);
        spAnimOut = findViewById(R.id.sp_text_anim_out);
        spAnimLoop = findViewById(R.id.sp_text_anim_loop);
        etStartMs = findViewById(R.id.et_text_start_ms);
        etEndMs = findViewById(R.id.et_text_end_ms);
    }

    private void populateSpinners() {
        refreshLayerSpinner();
        refreshFontSpinner();
        spWeight.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, WEIGHTS));
        spAnimIn.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, ENTRANCE_ANIMS));
        spAnimOut.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, EXIT_ANIMS));
        spAnimLoop.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, LOOP_ANIMS));
    }

    private void refreshLayerSpinner() {
        List<TextLayerItem> layers = repo.getActiveProject().textLayers;
        List<String> labels = new ArrayList<String>();
        for (int i = 0; i < layers.size(); i++) {
            String txt = layers.get(i).text;
            labels.add("Layer " + (i + 1) + ": " + (txt.length() > 14 ? txt.substring(0, 14) : txt));
        }
        spLayers.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        if (selectedLayerIndex >= layers.size()) selectedLayerIndex = Math.max(0, layers.size() - 1);
        spLayers.setSelection(selectedLayerIndex);
    }

    private void refreshFontSpinner() {
        fontList = FontManager.getAllFonts(this);
        List<String> names = new ArrayList<String>();
        for (int i = 0; i < fontList.size(); i++) {
            names.add(fontList.get(i).displayName);
        }
        spFont.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, names));
    }

    private void buildColorSwatches() {
        llColors.removeAllViews();
        for (int i = 0; i < PALETTE.length; i++) {
            final int col = PALETTE[i];
            Button swatch = new Button(this);
            swatch.setBackgroundColor(col);
            swatch.setContentDescription("Color swatch");
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(144, 144);
            lp.rightMargin = 10;
            swatch.setLayoutParams(lp);
            swatch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    TextLayerItem t = getCurrentLayer();
                    if (t == null) return;
                    t.textColor = col;
                    updateLivePreview();
                }
            });
            llColors.addView(swatch);
        }
    }

    private void wireListeners() {
        findViewById(R.id.btn_text_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_text_add_layer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                repo.pushUndoSnapshot();
                TextLayerItem newLayer = new TextLayerItem("New Text");
                repo.getActiveProject().textLayers.add(newLayer);
                selectedLayerIndex = repo.getActiveProject().textLayers.size() - 1;
                refreshLayerSpinner();
                loadSelectedLayerToUi();
            }
        });

        findViewById(R.id.btn_text_delete_layer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<TextLayerItem> layers = repo.getActiveProject().textLayers;
                if (layers.size() <= 1) {
                    Toast.makeText(TextEditorActivity.this, "Minimum 1 layer", Toast.LENGTH_SHORT).show();
                    return;
                }
                repo.pushUndoSnapshot();
                layers.remove(selectedLayerIndex);
                selectedLayerIndex = Math.max(0, selectedLayerIndex - 1);
                repo.autoSaveActive();
                refreshLayerSpinner();
                loadSelectedLayerToUi();
            }
        });

        findViewById(R.id.btn_text_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveTimingFields();
                repo.autoSaveActive();
                Toast.makeText(TextEditorActivity.this, tm.get("save"), Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        findViewById(R.id.btn_open_font_library).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(TextEditorActivity.this, FontLibraryActivity.class));
            }
        });

        spLayers.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (binding) return;
                selectedLayerIndex = pos;
                loadSelectedLayerToUi();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        etContent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (binding) return;
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.text = s.toString();
                    updateLivePreview();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spFont.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (binding || pos >= fontList.size()) return;
                TextLayerItem t = getCurrentLayer();
                if (t == null) return;
                FontManager.FontEntry entry = fontList.get(pos);
                t.fontKey = entry.key;
                t.customFontPath = entry.isCustom ? entry.filePath : "";
                updateLivePreview();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spWeight.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (binding) return;
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.fontStyle = WEIGHTS[pos];
                    updateLivePreview();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        findViewById(R.id.btn_font_dec).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t == null) return;
                t.fontSizePx = Math.max(8f, t.fontSizePx - 2f);
                sbFontSize.setProgress((int) (t.fontSizePx - 8f));
                updateLivePreview();
            }
        });

        findViewById(R.id.btn_font_inc).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t == null) return;
                t.fontSizePx = Math.min(200f, t.fontSizePx + 2f);
                sbFontSize.setProgress((int) (t.fontSizePx - 8f));
                updateLivePreview();
            }
        });

        sbFontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || binding) return;
                TextLayerItem t = getCurrentLayer();
                if (t == null) return;
                t.fontSizePx = Math.max(8f, Math.min(200f, 8f + progress));
                updateLivePreview();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        swGradient.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.useGradient = swGradient.isChecked();
                    updateLivePreview();
                }
            }
        });

        swShadow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.shadowEnabled = swShadow.isChecked();
                    updateLivePreview();
                }
            }
        });

        swBackground.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.backgroundColor = swBackground.isChecked() ? 0xAA10131B : 0x00000000;
                    updateLivePreview();
                }
            }
        });

        findViewById(R.id.btn_align_left).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.alignment = 0;
                    updateLivePreview();
                }
            }
        });
        findViewById(R.id.btn_align_center).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.alignment = 1;
                    updateLivePreview();
                }
            }
        });
        findViewById(R.id.btn_align_right).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextLayerItem t = getCurrentLayer();
                if (t != null) {
                    t.alignment = 2;
                    updateLivePreview();
                }
            }
        });

        SeekBar.OnSeekBarChangeListener styleSeek = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || binding) return;
                TextLayerItem t = getCurrentLayer();
                if (t == null) return;
                t.opacity = Math.max(0.1f, sbOpacity.getProgress() / 100f);
                t.rotationDegrees = sbRotation.getProgress() - 180f;
                t.letterSpacing = sbLetterSpacing.getProgress() / 100f;
                updateLivePreview();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
        sbOpacity.setOnSeekBarChangeListener(styleSeek);
        sbRotation.setOnSeekBarChangeListener(styleSeek);
        sbLetterSpacing.setOnSeekBarChangeListener(styleSeek);

        spAnimIn.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (!binding && getCurrentLayer() != null) getCurrentLayer().entranceAnim = ENTRANCE_ANIMS[pos];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spAnimOut.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (!binding && getCurrentLayer() != null) getCurrentLayer().exitAnim = EXIT_ANIMS[pos];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spAnimLoop.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (!binding && getCurrentLayer() != null) getCurrentLayer().loopAnim = LOOP_ANIMS[pos];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        findViewById(R.id.btn_preview_text_anim).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playPreviewAnimation();
            }
        });
    }

    private void loadSelectedLayerToUi() {
        TextLayerItem t = getCurrentLayer();
        if (t == null) return;
        binding = true;
        etContent.setText(t.text);
        sbFontSize.setProgress(Math.max(0, Math.min(192, (int) (t.fontSizePx - 8f))));
        swGradient.setChecked(t.useGradient);
        swShadow.setChecked(t.shadowEnabled);
        swBackground.setChecked(Color.alpha(t.backgroundColor) > 0);
        sbOpacity.setProgress((int) (t.opacity * 100f));
        sbRotation.setProgress((int) (t.rotationDegrees + 180f));
        sbLetterSpacing.setProgress((int) (t.letterSpacing * 100f));
        etStartMs.setText(String.valueOf(t.startMs));
        etEndMs.setText(String.valueOf(t.endMs));

        for (int i = 0; i < fontList.size(); i++) {
            if (fontList.get(i).key.equals(t.fontKey)) {
                spFont.setSelection(i);
                break;
            }
        }
        spWeight.setSelection(indexOf(WEIGHTS, t.fontStyle));
        spAnimIn.setSelection(indexOf(ENTRANCE_ANIMS, t.entranceAnim));
        spAnimOut.setSelection(indexOf(EXIT_ANIMS, t.exitAnim));
        spAnimLoop.setSelection(indexOf(LOOP_ANIMS, t.loopAnim));
        binding = false;
        updateLivePreview();
    }

    private void updateLivePreview() {
        TextLayerItem t = getCurrentLayer();
        if (t == null) return;
        tvSizeLabel.setText("Font Size: " + Math.round(t.fontSizePx) + "px");
        tvLivePreview.setText(t.text);
        tvLivePreview.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(8f, Math.min(200f, t.fontSizePx * 2f)));
        Typeface tf = FontManager.resolveTypeface(this, t.fontKey, t.customFontPath, t.fontStyle);
        tvLivePreview.setTypeface(tf);
        tvLivePreview.setAlpha(t.opacity);
        tvLivePreview.setRotation(t.rotationDegrees);
        tvLivePreview.setLetterSpacing(t.letterSpacing);
        tvLivePreview.setBackgroundColor(t.backgroundColor);

        if (t.alignment == 0) tvLivePreview.setGravity(Gravity.START);
        else if (t.alignment == 2) tvLivePreview.setGravity(Gravity.END);
        else tvLivePreview.setGravity(Gravity.CENTER);

        if (t.shadowEnabled) {
            tvLivePreview.setShadowLayer(6f, 3f, 3f, t.strokeColor);
        } else {
            tvLivePreview.setShadowLayer(0f, 0f, 0f, 0);
        }

        if (t.useGradient) {
            tvLivePreview.getPaint().setShader(new LinearGradient(0f, 0f, 360f, 0f, t.textColor, t.gradientEndColor, Shader.TileMode.CLAMP));
        } else {
            tvLivePreview.getPaint().setShader(null);
            tvLivePreview.setTextColor(t.textColor);
        }
        tvLivePreview.invalidate();
    }

    private void playPreviewAnimation() {
        TextLayerItem t = getCurrentLayer();
        if (t == null) return;
        Animation anim;
        if ("ZOOM_IN".equals(t.entranceAnim) || "BOUNCE_IN".equals(t.entranceAnim)) {
            anim = new ScaleAnimation(0.4f, 1.0f, 0.4f, 1.0f,
                    Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
        } else if ("SLIDE_UP".equals(t.entranceAnim)) {
            anim = new TranslateAnimation(0f, 0f, 80f, 0f);
        } else if ("SLIDE_DOWN".equals(t.entranceAnim)) {
            anim = new TranslateAnimation(0f, 0f, -80f, 0f);
        } else if ("SLIDE_LEFT".equals(t.entranceAnim)) {
            anim = new TranslateAnimation(120f, 0f, 0f, 0f);
        } else if ("SLIDE_RIGHT".equals(t.entranceAnim)) {
            anim = new TranslateAnimation(-120f, 0f, 0f, 0f);
        } else {
            anim = new AlphaAnimation(0f, 1f);
        }
        anim.setDuration(t.animDurationMs);
        tvLivePreview.startAnimation(anim);
    }

    private void saveTimingFields() {
        TextLayerItem t = getCurrentLayer();
        if (t == null) return;
        try {
            long s = Long.parseLong(etStartMs.getText().toString().trim());
            long e = Long.parseLong(etEndMs.getText().toString().trim());
            t.startMs = Math.max(0L, s);
            t.endMs = Math.max(t.startMs + 300L, e);
        } catch (Exception ignored) {
        }
    }

    private TextLayerItem getCurrentLayer() {
        List<TextLayerItem> layers = repo.getActiveProject().textLayers;
        if (layers.isEmpty()) return null;
        if (selectedLayerIndex < 0 || selectedLayerIndex >= layers.size()) selectedLayerIndex = 0;
        return layers.get(selectedLayerIndex);
    }

    private int indexOf(String[] arr, String val) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].equals(val)) return i;
        }
        return 0;
    }
}
