package com.angkor.editor.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.TextOverlayItem;
import com.angkor.editor.util.FontManager;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.VideoUtils;
import com.angkor.editor.view.IosSwitchView;
import com.angkor.editor.view.OverlayPreviewLayout;
import com.angkor.editor.view.TextTimelineView;
import com.example.R;

import java.util.List;
import java.util.Locale;

public class TextEditorController {

    public interface HostCallbacks {
        void onTimeJumpRequested(long timeMs);
        void onReplayAnimationRequested(long startMs);
        void onImportFontRequested();
        void onProjectChanged(boolean autoSave);
    }

    private final Activity activity;
    private final EditorProject project;
    private final OverlayPreviewLayout overlayStage;
    private final HostCallbacks callbacks;

    private TextOverlayItem selectedText;
    private int activeSubTab = 0;
    private boolean suppressInputEvents = false;
    private long currentTimeMs = 0L;

    // Sub panels & bottom nav
    private View subContent, subFonts, subStyle, subAnim, subTimeline;
    private View navContent, navFonts, navStyle, navAnim, navTimeline;
    private TextView tvNavContent, tvNavFonts, tvNavStyle, tvNavAnim, tvNavTimeline;

    // Content & layers
    private LinearLayout containerLayers;
    private EditText etText;

    // Fonts & styles
    private LinearLayout containerMyFonts;
    private LinearLayout containerBuiltInFonts;
    private LinearLayout containerFontStyles;

    // Style & customization
    private SeekBar seekSize;
    private TextView tvSizeVal;
    private LinearLayout containerTextColors;
    private IosSwitchView switchGradient;
    private LinearLayout containerGradientPresets;
    private IosSwitchView switchBgPill;
    private LinearLayout containerBgColors;
    private SeekBar seekStroke;
    private TextView tvStrokeVal;
    private LinearLayout containerStrokeColors;
    private SeekBar seekShadow;
    private TextView tvShadowVal;
    private SeekBar seekLetter;
    private TextView tvLetterVal;
    private SeekBar seekLine;
    private TextView tvLineVal;
    private TextView btnAlignLeft, btnAlignCenter, btnAlignRight;
    private SeekBar seekOpacity;
    private TextView tvOpacityVal;
    private SeekBar seekRotation;
    private TextView tvRotationVal;

    // Animation
    private LinearLayout containerEntrance, containerExit, containerLoop;
    private SeekBar seekAnimDur, seekAnimSpeed, seekAnimDelay;
    private TextView tvAnimDurVal, tvAnimSpeedVal, tvAnimDelayVal;

    // Timeline
    private TextTimelineView textTimeline;
    private TextView tvTlDurationBadge, tvTlStartVal, tvTlEndVal;

    private static final String[] FONT_STYLES = new String[]{
            TextOverlayItem.STYLE_REGULAR,
            TextOverlayItem.STYLE_THIN,
            TextOverlayItem.STYLE_LIGHT,
            TextOverlayItem.STYLE_MEDIUM,
            TextOverlayItem.STYLE_SEMI_BOLD,
            TextOverlayItem.STYLE_BOLD,
            TextOverlayItem.STYLE_EXTRA_BOLD,
            TextOverlayItem.STYLE_ITALIC,
            TextOverlayItem.STYLE_BOLD_ITALIC
    };

    private static final String[] ENTRANCE_ANIMS = new String[]{
            TextOverlayItem.ANIM_NONE,
            TextOverlayItem.ENT_FADE_IN,
            TextOverlayItem.ENT_SLIDE_UP,
            TextOverlayItem.ENT_SLIDE_DOWN,
            TextOverlayItem.ENT_SLIDE_LEFT,
            TextOverlayItem.ENT_SLIDE_RIGHT,
            TextOverlayItem.ENT_ZOOM_IN,
            TextOverlayItem.ENT_BOUNCE_IN,
            TextOverlayItem.ENT_TYPEWRITER
    };

    private static final String[] EXIT_ANIMS = new String[]{
            TextOverlayItem.ANIM_NONE,
            TextOverlayItem.EXT_FADE_OUT,
            TextOverlayItem.EXT_SLIDE_OUT,
            TextOverlayItem.EXT_ZOOM_OUT,
            TextOverlayItem.EXT_BOUNCE_OUT
    };

    private static final String[] LOOP_ANIMS = new String[]{
            TextOverlayItem.ANIM_NONE,
            TextOverlayItem.LOOP_PULSE,
            TextOverlayItem.LOOP_FLOATING,
            TextOverlayItem.LOOP_SHAKE,
            TextOverlayItem.LOOP_SWING,
            TextOverlayItem.LOOP_BLINK
    };

    public TextEditorController(
            Activity activity,
            EditorProject project,
            OverlayPreviewLayout overlayStage,
            HostCallbacks callbacks
    ) {
        this.activity = activity;
        this.project = project;
        this.overlayStage = overlayStage;
        this.callbacks = callbacks;
        if (!project.textOverlays.isEmpty()) {
            this.selectedText = project.textOverlays.get(project.textOverlays.size() - 1);
        }
        bindViews();
        buildStaticChips();
        refreshAll();
        selectSubTab(0);
    }

    private void bindViews() {
        subContent = activity.findViewById(R.id.sub_txt_content);
        subFonts = activity.findViewById(R.id.sub_txt_fonts);
        subStyle = activity.findViewById(R.id.sub_txt_style);
        subAnim = activity.findViewById(R.id.sub_txt_anim);
        subTimeline = activity.findViewById(R.id.sub_txt_timeline);

        navContent = activity.findViewById(R.id.nav_txt_content);
        navFonts = activity.findViewById(R.id.nav_txt_fonts);
        navStyle = activity.findViewById(R.id.nav_txt_style);
        navAnim = activity.findViewById(R.id.nav_txt_anim);
        navTimeline = activity.findViewById(R.id.nav_txt_timeline);

        tvNavContent = activity.findViewById(R.id.tv_nav_txt_content);
        tvNavFonts = activity.findViewById(R.id.tv_nav_txt_fonts);
        tvNavStyle = activity.findViewById(R.id.tv_nav_txt_style);
        tvNavAnim = activity.findViewById(R.id.tv_nav_txt_anim);
        tvNavTimeline = activity.findViewById(R.id.tv_nav_txt_timeline);

        View.OnClickListener navListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int id = v.getId();
                if (id == R.id.nav_txt_content) selectSubTab(0);
                else if (id == R.id.nav_txt_fonts) selectSubTab(1);
                else if (id == R.id.nav_txt_style) selectSubTab(2);
                else if (id == R.id.nav_txt_anim) selectSubTab(3);
                else if (id == R.id.nav_txt_timeline) selectSubTab(4);
            }
        };
        navContent.setOnClickListener(navListener);
        navFonts.setOnClickListener(navListener);
        navStyle.setOnClickListener(navListener);
        navAnim.setOnClickListener(navListener);
        navTimeline.setOnClickListener(navListener);

        containerLayers = activity.findViewById(R.id.container_text_layers);
        etText = activity.findViewById(R.id.et_overlay_text);
        etText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (suppressInputEvents) return;
                if (selectedText != null) {
                    selectedText.text = s.toString();
                    overlayStage.invalidate();
                    textTimeline.invalidate();
                    refreshLayerChips();
                    callbacks.onProjectChanged(false);
                }
            }
        });

        View.OnClickListener addLayerClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addNewTextLayer();
            }
        };
        activity.findViewById(R.id.btn_add_text_overlay).setOnClickListener(addLayerClick);
        activity.findViewById(R.id.btn_fx_quick_add_text).setOnClickListener(addLayerClick);

        activity.findViewById(R.id.btn_delete_selected_text).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedText != null) {
                    project.textOverlays.remove(selectedText);
                    selectedText = project.textOverlays.isEmpty()
                            ? null
                            : project.textOverlays.get(project.textOverlays.size() - 1);
                    overlayStage.setSelectedOverlayId(selectedText != null ? selectedText.id : null);
                    refreshAll();
                    callbacks.onProjectChanged(true);
                }
            }
        });

        // Fonts
        containerMyFonts = activity.findViewById(R.id.container_my_fonts);
        containerBuiltInFonts = activity.findViewById(R.id.container_font_chips);
        containerFontStyles = activity.findViewById(R.id.container_font_styles);
        activity.findViewById(R.id.btn_import_font).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VideoUtils.performHaptic(activity);
                callbacks.onImportFontRequested();
            }
        });

        // Size & Style
        seekSize = activity.findViewById(R.id.seek_text_size);
        tvSizeVal = activity.findViewById(R.id.tv_font_size_val);
        activity.findViewById(R.id.btn_size_dec).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextOverlayItem item = ensureSelected();
                item.fontSizePx = Math.max(8f, item.fontSizePx - 4f);
                syncStyleControls();
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });
        activity.findViewById(R.id.btn_size_inc).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextOverlayItem item = ensureSelected();
                item.fontSizePx = Math.min(200f, item.fontSizePx + 4f);
                syncStyleControls();
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });
        seekSize.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float px = 8f + progress;
                tvSizeVal.setText(Math.round(px) + " px");
                if (fromUser && selectedText != null) {
                    selectedText.fontSizePx = px;
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        containerTextColors = activity.findViewById(R.id.container_text_colors);
        activity.findViewById(R.id.btn_custom_text_color).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final TextOverlayItem item = ensureSelected();
                TextStudioDialogs.showColorPickerDialog(activity, item.textColor, new TextStudioDialogs.OnColorPickedListener() {
                    @Override
                    public void onColorPicked(int color) {
                        item.textColor = color;
                        item.gradientEnabled = false;
                        switchGradient.setChecked(false, false);
                        overlayStage.invalidate();
                        callbacks.onProjectChanged(true);
                    }
                });
            }
        });

        switchGradient = activity.findViewById(R.id.switch_text_gradient);
        switchGradient.setActiveColor(0xFFFF304F);
        switchGradient.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                TextOverlayItem item = ensureSelected();
                item.gradientEnabled = isChecked;
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });
        containerGradientPresets = activity.findViewById(R.id.container_gradient_presets);

        switchBgPill = activity.findViewById(R.id.switch_text_pill);
        switchBgPill.setActiveColor(0xFF287BFF);
        switchBgPill.setOnCheckedChangeListener(new IosSwitchView.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(IosSwitchView view, boolean isChecked) {
                TextOverlayItem item = ensureSelected();
                item.hasBackgroundPill = isChecked;
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });
        containerBgColors = activity.findViewById(R.id.container_bg_colors);

        seekStroke = activity.findViewById(R.id.seek_text_stroke);
        tvStrokeVal = activity.findViewById(R.id.tv_stroke_val);
        containerStrokeColors = activity.findViewById(R.id.container_stroke_colors);
        seekStroke.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvStrokeVal.setText(progress + " px");
                if (fromUser && selectedText != null) {
                    selectedText.strokeWidthPx = progress;
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        seekShadow = activity.findViewById(R.id.seek_text_shadow);
        tvShadowVal = activity.findViewById(R.id.tv_shadow_val);
        seekShadow.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvShadowVal.setText(String.valueOf(progress));
                if (fromUser && selectedText != null) {
                    selectedText.shadowRadius = progress;
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        seekLetter = activity.findViewById(R.id.seek_letter_spacing);
        tvLetterVal = activity.findViewById(R.id.tv_letter_val);
        seekLetter.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float spacing = -0.08f + (progress * 0.01f);
                tvLetterVal.setText(String.format(Locale.US, "%.2f", spacing));
                if (fromUser && selectedText != null) {
                    selectedText.letterSpacing = spacing;
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        seekLine = activity.findViewById(R.id.seek_line_spacing);
        tvLineVal = activity.findViewById(R.id.tv_line_val);
        seekLine.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float mult = 0.8f + (progress * 0.1f);
                tvLineVal.setText(String.format(Locale.US, "%.1fx", mult));
                if (fromUser && selectedText != null) {
                    selectedText.lineSpacingMult = mult;
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        btnAlignLeft = activity.findViewById(R.id.btn_align_left);
        btnAlignCenter = activity.findViewById(R.id.btn_align_center);
        btnAlignRight = activity.findViewById(R.id.btn_align_right);
        View.OnClickListener alignClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextOverlayItem item = ensureSelected();
                int id = v.getId();
                if (id == R.id.btn_align_left) item.textAlignment = TextOverlayItem.ALIGN_LEFT;
                else if (id == R.id.btn_align_right) item.textAlignment = TextOverlayItem.ALIGN_RIGHT;
                else item.textAlignment = TextOverlayItem.ALIGN_CENTER;
                refreshAlignmentButtons();
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        };
        btnAlignLeft.setOnClickListener(alignClick);
        btnAlignCenter.setOnClickListener(alignClick);
        btnAlignRight.setOnClickListener(alignClick);

        seekOpacity = activity.findViewById(R.id.seek_text_opacity);
        tvOpacityVal = activity.findViewById(R.id.tv_opacity_val);
        seekOpacity.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvOpacityVal.setText(progress + "%");
                if (fromUser && selectedText != null) {
                    selectedText.opacity = progress / 100f;
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        seekRotation = activity.findViewById(R.id.seek_text_rotation);
        tvRotationVal = activity.findViewById(R.id.tv_rotation_val);
        seekRotation.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int deg = progress - 180;
                tvRotationVal.setText(deg + "°");
                if (fromUser && selectedText != null) {
                    selectedText.rotationDeg = deg;
                    overlayStage.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });
        activity.findViewById(R.id.btn_reset_rotation).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextOverlayItem item = ensureSelected();
                item.rotationDeg = 0f;
                seekRotation.setProgress(180);
                tvRotationVal.setText("0°");
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });

        // Animation
        containerEntrance = activity.findViewById(R.id.container_anim_entrance);
        containerExit = activity.findViewById(R.id.container_anim_exit);
        containerLoop = activity.findViewById(R.id.container_anim_loop);
        seekAnimDur = activity.findViewById(R.id.seek_anim_duration);
        tvAnimDurVal = activity.findViewById(R.id.tv_anim_dur_val);
        seekAnimSpeed = activity.findViewById(R.id.seek_anim_speed);
        tvAnimSpeedVal = activity.findViewById(R.id.tv_anim_speed_val);
        seekAnimDelay = activity.findViewById(R.id.seek_anim_delay);
        tvAnimDelayVal = activity.findViewById(R.id.tv_anim_delay_val);

        activity.findViewById(R.id.btn_preview_text_anim).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TextOverlayItem item = ensureSelected();
                callbacks.onReplayAnimationRequested(item.startTimeMs);
            }
        });

        seekAnimDur.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                long ms = 200L + (progress * 100L);
                tvAnimDurVal.setText(String.format(Locale.US, "%.1fs", ms / 1000f));
                if (fromUser && selectedText != null) {
                    selectedText.animDurationMs = ms;
                    textTimeline.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        seekAnimSpeed.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float sp = 0.25f + (progress * 0.25f);
                tvAnimSpeedVal.setText(String.format(Locale.US, "%.2fx", sp));
                if (fromUser && selectedText != null) {
                    selectedText.animSpeed = sp;
                    textTimeline.invalidate();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        seekAnimDelay.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                long ms = progress * 100L;
                tvAnimDelayVal.setText(String.format(Locale.US, "%.1fs", ms / 1000f));
                if (fromUser && selectedText != null) {
                    selectedText.animDelayMs = ms;
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                callbacks.onProjectChanged(true);
            }
        });

        // Timeline
        textTimeline = activity.findViewById(R.id.text_timeline_view);
        tvTlDurationBadge = activity.findViewById(R.id.tv_tl_duration_badge);
        tvTlStartVal = activity.findViewById(R.id.tv_tl_start_val);
        tvTlEndVal = activity.findViewById(R.id.tv_tl_end_val);
        textTimeline.setOnTextTimelineListener(new TextTimelineView.OnTextTimelineListener() {
            @Override
            public void onPlayheadScrubbed(long timeMs) {
                currentTimeMs = timeMs;
                callbacks.onTimeJumpRequested(timeMs);
            }

            @Override
            public void onTextLayerSelected(TextOverlayItem item) {
                selectTextLayer(item, false);
            }

            @Override
            public void onTextLayerTimingChanged(TextOverlayItem item) {
                selectedText = item;
                syncTimelineControls();
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });

        activity.findViewById(R.id.btn_tl_start_minus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustTiming(-500L, 0L);
            }
        });
        activity.findViewById(R.id.btn_tl_start_plus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustTiming(500L, 0L);
            }
        });
        activity.findViewById(R.id.btn_tl_end_minus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustTiming(0L, -500L);
            }
        });
        activity.findViewById(R.id.btn_tl_end_plus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustTiming(0L, 500L);
            }
        });
    }

    private void adjustTiming(long dStart, long dEnd) {
        TextOverlayItem item = ensureSelected();
        long maxDur = Math.max(5000L, project.getTotalDurationMs());
        long newStart = Math.max(0L, item.startTimeMs + dStart);
        long newEnd = Math.max(newStart + 300L, Math.min(maxDur, item.endTimeMs + dEnd));
        if (newStart >= newEnd - 300L) {
            newStart = Math.max(0L, newEnd - 300L);
        }
        item.startTimeMs = newStart;
        item.endTimeMs = newEnd;
        textTimeline.invalidate();
        syncTimelineControls();
        overlayStage.invalidate();
        callbacks.onProjectChanged(true);
    }

    private void buildStaticChips() {
        float d = activity.getResources().getDisplayMetrics().density;

        // Text colors
        int[] textCols = new int[]{0xFFFFFFFF, 0xFFFF304F, 0xFF287BFF, 0xFFFFD166, 0xFF06D6A0, 0xFFB5179E, 0xFF08090D};
        buildColorSwatches(containerTextColors, textCols, d, new ColorSwatchTarget() {
            @Override
            public void onColorChosen(int col) {
                TextOverlayItem item = ensureSelected();
                item.textColor = col;
                item.gradientEnabled = false;
                switchGradient.setChecked(false, false);
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });

        // Gradient presets
        int[][] gradPairs = new int[][]{
                {0xFFFF304F, 0xFF287BFF},
                {0xFFFFD166, 0xFFFF6B35},
                {0xFF00F5D4, 0xFF7B2CBF},
                {0xFFFF4D6D, 0xFFFFC300},
                {0xFF06D6A0, 0xFF118AB2}
        };
        for (int i = 0; i < gradPairs.length; i++) {
            final int c1 = gradPairs[i][0];
            final int c2 = gradPairs[i][1];
            View pill = new View(activity);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (54 * d), (int) (30 * d));
            lp.setMarginEnd((int) (8 * d));
            pill.setLayoutParams(lp);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{c1, c2});
            gd.setCornerRadius(15f * d);
            gd.setStroke((int) (1.5f * d), 0x88FFFFFF);
            pill.setBackground(gd);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    TextOverlayItem item = ensureSelected();
                    item.gradientEnabled = true;
                    item.gradientStartColor = c1;
                    item.gradientEndColor = c2;
                    switchGradient.setChecked(true, false);
                    overlayStage.invalidate();
                    callbacks.onProjectChanged(true);
                }
            });
            containerGradientPresets.addView(pill);
        }

        // Background colors
        int[] bgCols = new int[]{0xAA08090D, 0xCCFF304F, 0xCC287BFF, 0xCC12192E, 0xCCFFFFFF};
        buildColorSwatches(containerBgColors, bgCols, d, new ColorSwatchTarget() {
            @Override
            public void onColorChosen(int col) {
                TextOverlayItem item = ensureSelected();
                item.hasBackgroundPill = true;
                item.backgroundColor = col;
                switchBgPill.setChecked(true, false);
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });

        // Stroke colors
        int[] strokeCols = new int[]{0xFF08090D, 0xFFFFFFFF, 0xFFFF304F, 0xFF287BFF, 0xFFFFD166};
        buildColorSwatches(containerStrokeColors, strokeCols, d, new ColorSwatchTarget() {
            @Override
            public void onColorChosen(int col) {
                TextOverlayItem item = ensureSelected();
                item.strokeColor = col;
                if (item.strokeWidthPx < 2f) {
                    item.strokeWidthPx = 4f;
                    seekStroke.setProgress(4);
                }
                overlayStage.invalidate();
                callbacks.onProjectChanged(true);
            }
        });
    }

    private interface ColorSwatchTarget {
        void onColorChosen(int col);
    }

    private void buildColorSwatches(LinearLayout parent, int[] colors, float d, final ColorSwatchTarget target) {
        parent.removeAllViews();
        for (int i = 0; i < colors.length; i++) {
            final int col = colors[i];
            View sw = new View(activity);
            int sz = (int) (32 * d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
            lp.setMarginEnd((int) (10 * d));
            sw.setLayoutParams(lp);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(col);
            gd.setStroke((int) (2 * d), 0x88FFFFFF);
            sw.setBackground(gd);
            sw.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    target.onColorChosen(col);
                }
            });
            parent.addView(sw);
        }
    }

    public void addNewTextLayer() {
        VideoUtils.performHaptic(activity);
        long maxDur = Math.max(5000L, project.getTotalDurationMs());
        long start = Math.max(0L, Math.min(maxDur - 1000L, currentTimeMs));
        long end = Math.min(maxDur, start + 4000L);

        TextOverlayItem item = new TextOverlayItem();
        String typed = etText.getText().toString().trim();
        item.text = typed.isEmpty() ? "ANGKOR STUDIO" : typed;
        item.startTimeMs = start;
        item.endTimeMs = end;
        if (selectedText != null) {
            item.fontName = selectedText.fontName;
            item.fontStyle = selectedText.fontStyle;
            item.fontSizePx = selectedText.fontSizePx;
            item.textColor = selectedText.textColor;
        }
        // Slight stagger if overlapping
        item.normY = 0.28f + ((project.textOverlays.size() % 4) * 0.14f);
        project.textOverlays.add(item);
        selectedText = item;
        overlayStage.setSelectedOverlayId(item.id);
        overlayStage.setCurrentTimeMs(start + 150L);
        callbacks.onTimeJumpRequested(start + 150L);
        refreshAll();
        callbacks.onProjectChanged(true);
    }

    public void selectTextLayer(TextOverlayItem item, boolean jumpPlayhead) {
        this.selectedText = item;
        overlayStage.setSelectedOverlayId(item != null ? item.id : null);
        textTimeline.setSelectedTextId(item != null ? item.id : null);
        if (item != null && jumpPlayhead) {
            long target = item.startTimeMs + Math.min(400L, item.getDurationMs() / 2L);
            if (!item.isVisibleAt(currentTimeMs)) {
                callbacks.onTimeJumpRequested(target);
            }
        }
        refreshAll();
    }

    public void onPinchSizeUpdated(TextOverlayItem item, float newSizePx) {
        if (item == selectedText) {
            int prog = Math.max(0, Math.min(192, Math.round(newSizePx - 8f)));
            seekSize.setProgress(prog);
            tvSizeVal.setText(Math.round(newSizePx) + " px");
        }
    }

    public void onTimeUpdated(long timeMs) {
        this.currentTimeMs = timeMs;
        textTimeline.setCurrentTimeMs(timeMs);
    }

    public void applyImportedFont(FontManager.FontItem fontItem) {
        if (fontItem == null) return;
        TextOverlayItem item = ensureSelected();
        item.fontName = fontItem.id;
        refreshFontLists();
        overlayStage.invalidate();
        callbacks.onProjectChanged(true);
    }

    public void applyLanguage() {
        ((TextView) activity.findViewById(R.id.tv_txt_layers_header)).setText(TranslationManager.get(activity, "txt_layers_label"));
        etText.setHint(TranslationManager.get(activity, "fx_text_hint"));
        ((TextView) activity.findViewById(R.id.btn_add_text_overlay)).setText(TranslationManager.get(activity, "txt_new_layer"));
        ((TextView) activity.findViewById(R.id.btn_fx_quick_add_text)).setText(TranslationManager.get(activity, "txt_new_layer"));
        ((TextView) activity.findViewById(R.id.btn_delete_selected_text)).setText(TranslationManager.get(activity, "fx_remove_text"));
        ((TextView) activity.findViewById(R.id.btn_fx_replay_anim)).setText(TranslationManager.get(activity, "txt_replay_anim"));

        ((TextView) activity.findViewById(R.id.tv_btn_import_font)).setText(TranslationManager.get(activity, "txt_import_font_btn"));
        ((TextView) activity.findViewById(R.id.tv_my_fonts_header)).setText(TranslationManager.get(activity, "txt_my_fonts_header"));
        ((TextView) activity.findViewById(R.id.tv_builtin_fonts_header)).setText(TranslationManager.get(activity, "txt_builtin_fonts_header"));
        ((TextView) activity.findViewById(R.id.tv_font_style_header)).setText(TranslationManager.get(activity, "txt_font_style_header"));

        ((TextView) activity.findViewById(R.id.tv_fx_size_label)).setText(TranslationManager.get(activity, "txt_font_size"));
        ((TextView) activity.findViewById(R.id.tv_fx_color_label)).setText(TranslationManager.get(activity, "fx_text_color"));
        ((TextView) activity.findViewById(R.id.btn_custom_text_color)).setText(TranslationManager.get(activity, "txt_custom_color"));
        ((TextView) activity.findViewById(R.id.tv_fx_gradient_label)).setText(TranslationManager.get(activity, "txt_gradient"));
        ((TextView) activity.findViewById(R.id.tv_fx_pill_label)).setText(TranslationManager.get(activity, "txt_background"));
        ((TextView) activity.findViewById(R.id.tv_fx_stroke_label)).setText(TranslationManager.get(activity, "txt_stroke"));
        ((TextView) activity.findViewById(R.id.tv_fx_shadow_label)).setText(TranslationManager.get(activity, "txt_shadow"));
        ((TextView) activity.findViewById(R.id.tv_fx_letter_label)).setText(TranslationManager.get(activity, "txt_letter_spacing"));
        ((TextView) activity.findViewById(R.id.tv_fx_line_label)).setText(TranslationManager.get(activity, "txt_line_spacing"));
        ((TextView) activity.findViewById(R.id.tv_fx_align_label)).setText(TranslationManager.get(activity, "txt_alignment"));
        btnAlignLeft.setText(TranslationManager.get(activity, "align_left"));
        btnAlignCenter.setText(TranslationManager.get(activity, "align_center"));
        btnAlignRight.setText(TranslationManager.get(activity, "align_right"));
        ((TextView) activity.findViewById(R.id.tv_fx_opacity_label)).setText(TranslationManager.get(activity, "txt_opacity"));
        ((TextView) activity.findViewById(R.id.tv_fx_rotation_label)).setText(TranslationManager.get(activity, "txt_rotation"));

        ((TextView) activity.findViewById(R.id.btn_preview_text_anim)).setText(TranslationManager.get(activity, "anim_preview_btn"));
        ((TextView) activity.findViewById(R.id.tv_anim_entrance_header)).setText(TranslationManager.get(activity, "anim_entrance_header"));
        ((TextView) activity.findViewById(R.id.tv_anim_exit_header)).setText(TranslationManager.get(activity, "anim_exit_header"));
        ((TextView) activity.findViewById(R.id.tv_anim_loop_header)).setText(TranslationManager.get(activity, "anim_loop_header"));
        ((TextView) activity.findViewById(R.id.tv_anim_dur_label)).setText(TranslationManager.get(activity, "anim_duration"));
        ((TextView) activity.findViewById(R.id.tv_anim_speed_label)).setText(TranslationManager.get(activity, "anim_speed"));
        ((TextView) activity.findViewById(R.id.tv_anim_delay_label)).setText(TranslationManager.get(activity, "anim_delay"));

        ((TextView) activity.findViewById(R.id.tv_txt_timeline_hint)).setText(TranslationManager.get(activity, "txt_timeline_hint"));
        ((TextView) activity.findViewById(R.id.tv_tl_start_label)).setText(TranslationManager.get(activity, "txt_start_time"));
        ((TextView) activity.findViewById(R.id.tv_tl_end_label)).setText(TranslationManager.get(activity, "txt_end_time"));

        tvNavContent.setText(TranslationManager.get(activity, "txt_tool_text"));
        tvNavFonts.setText(TranslationManager.get(activity, "txt_tool_fonts"));
        tvNavStyle.setText(TranslationManager.get(activity, "txt_tool_style"));
        tvNavAnim.setText(TranslationManager.get(activity, "txt_tool_anim"));
        tvNavTimeline.setText(TranslationManager.get(activity, "txt_tool_timeline"));

        refreshAll();
    }

    private void selectSubTab(int idx) {
        activeSubTab = idx;
        subContent.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        subFonts.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        subStyle.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        subAnim.setVisibility(idx == 3 ? View.VISIBLE : View.GONE);
        subTimeline.setVisibility(idx == 4 ? View.VISIBLE : View.GONE);

        navContent.setBackgroundResource(idx == 0 ? R.drawable.bg_neon_blue_button : 0);
        navFonts.setBackgroundResource(idx == 1 ? R.drawable.bg_neon_blue_button : 0);
        navStyle.setBackgroundResource(idx == 2 ? R.drawable.bg_neon_blue_button : 0);
        navAnim.setBackgroundResource(idx == 3 ? R.drawable.bg_neon_blue_button : 0);
        navTimeline.setBackgroundResource(idx == 4 ? R.drawable.bg_neon_blue_button : 0);

        tvNavContent.setTextColor(idx == 0 ? Color.WHITE : 0xB3FFFFFF);
        tvNavFonts.setTextColor(idx == 1 ? Color.WHITE : 0xB3FFFFFF);
        tvNavStyle.setTextColor(idx == 2 ? Color.WHITE : 0xB3FFFFFF);
        tvNavAnim.setTextColor(idx == 3 ? Color.WHITE : 0xB3FFFFFF);
        tvNavTimeline.setTextColor(idx == 4 ? Color.WHITE : 0xB3FFFFFF);
    }

    public void refreshAll() {
        refreshLayerChips();
        syncContentInput();
        refreshFontLists();
        refreshStyleChips();
        syncStyleControls();
        refreshAnimationChips();
        syncAnimControls();
        textTimeline.setProject(project);
        textTimeline.setSelectedTextId(selectedText != null ? selectedText.id : null);
        syncTimelineControls();
    }

    private void syncContentInput() {
        suppressInputEvents = true;
        if (selectedText != null) {
            etText.setText(selectedText.text);
        } else {
            etText.setText("");
        }
        suppressInputEvents = false;
    }

    private void refreshLayerChips() {
        containerLayers.removeAllViews();
        float d = activity.getResources().getDisplayMetrics().density;
        for (int i = 0; i < project.textOverlays.size(); i++) {
            final TextOverlayItem item = project.textOverlays.get(i);
            String preview = item.text != null ? item.text.replace("\n", " ").trim() : "";
            if (preview.length() > 14) preview = preview.substring(0, 14) + "…";
            if (preview.isEmpty()) preview = "Layer " + (i + 1);
            TextView chip = createChip((i + 1) + ". " + preview, d);
            boolean sel = selectedText != null && item.id.equals(selectedText.id);
            chip.setBackgroundResource(sel ? R.drawable.bg_neon_red_button : R.drawable.bg_glass_pill);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTextLayer(item, true);
                }
            });
            containerLayers.addView(chip);
        }
    }

    private void refreshFontLists() {
        float d = activity.getResources().getDisplayMetrics().density;
        String activeFont = selectedText != null ? selectedText.fontName : "Outfit";

        // 1. My Fonts (Imported .TTF / .OTF)
        containerMyFonts.removeAllViews();
        List<FontManager.FontItem> customFonts = FontManager.getCustomFonts(activity);
        if (customFonts.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(TranslationManager.get(activity, "txt_my_fonts_empty"));
            empty.setTextColor(0x88FFFFFF);
            empty.setTextSize(12f);
            empty.setPadding(0, (int) (4 * d), 0, (int) (4 * d));
            containerMyFonts.addView(empty);
        } else {
            for (int i = 0; i < customFonts.size(); i++) {
                final FontManager.FontItem fi = customFonts.get(i);
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackgroundResource(fi.id.equals(activeFont) ? R.drawable.bg_glass_card_active : R.drawable.bg_glass_input);
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, (int) (48 * d));
                rLp.bottomMargin = (int) (6 * d);
                row.setLayoutParams(rLp);
                row.setPadding((int) (12 * d), 0, (int) (6 * d), 0);

                TextView label = new TextView(activity);
                label.setText(fi.displayName + " • សួស្តី");
                label.setTextColor(Color.WHITE);
                label.setTextSize(14f);
                label.setSingleLine(true);
                label.setTypeface(FontManager.resolveBaseTypeface(activity, fi.id));
                label.setTag("keep_custom_font");
                label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(label);

                TextView badge = new TextView(activity);
                badge.setText(fi.formatTag);
                badge.setTextColor(0xFF287BFF);
                badge.setTextSize(10.5f);
                badge.setTag("keep_mono");
                badge.setPadding((int) (6 * d), 0, (int) (6 * d), 0);
                row.addView(badge);

                TextView btnDel = new TextView(activity);
                btnDel.setText("✕");
                btnDel.setTextColor(0xFFFF304F);
                btnDel.setTextSize(14f);
                btnDel.setGravity(Gravity.CENTER);
                btnDel.setLayoutParams(new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d)));
                btnDel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        FontManager.deleteCustomFont(activity, fi.id);
                        for (int k = 0; k < project.textOverlays.size(); k++) {
                            if (fi.id.equals(project.textOverlays.get(k).fontName)) {
                                project.textOverlays.get(k).fontName = "Outfit";
                            }
                        }
                        Toast.makeText(activity, TranslationManager.get(activity, "msg_font_deleted"), Toast.LENGTH_SHORT).show();
                        refreshFontLists();
                        overlayStage.invalidate();
                        callbacks.onProjectChanged(true);
                    }
                });
                row.addView(btnDel);

                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        TextOverlayItem item = ensureSelected();
                        item.fontName = fi.id;
                        refreshFontLists();
                        overlayStage.invalidate();
                        callbacks.onProjectChanged(true);
                    }
                });
                containerMyFonts.addView(row);
            }
        }

        // 2. Built-in Studio Fonts
        containerBuiltInFonts.removeAllViews();
        List<FontManager.FontItem> builtIns = FontManager.getBuiltInFonts();
        for (int i = 0; i < builtIns.size(); i++) {
            final FontManager.FontItem fi = builtIns.get(i);
            TextView chip = createChip(fi.displayName, d);
            chip.setTypeface(FontManager.resolveBaseTypeface(activity, fi.id));
            chip.setTag("keep_custom_font");
            chip.setBackgroundResource(fi.id.equals(activeFont) ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    TextOverlayItem item = ensureSelected();
                    item.fontName = fi.id;
                    refreshFontLists();
                    refreshStyleChips();
                    overlayStage.invalidate();
                    callbacks.onProjectChanged(true);
                }
            });
            containerBuiltInFonts.addView(chip);
        }
    }

    private void refreshStyleChips() {
        containerFontStyles.removeAllViews();
        float d = activity.getResources().getDisplayMetrics().density;
        String activeFont = selectedText != null ? selectedText.fontName : "Outfit";
        String activeStyle = selectedText != null ? selectedText.fontStyle : TextOverlayItem.STYLE_BOLD;

        for (int i = 0; i < FONT_STYLES.length; i++) {
            final String st = FONT_STYLES[i];
            String label = TranslationManager.get(activity, "fstyle_" + st);
            TextView chip = createChip(label, d);
            chip.setTypeface(FontManager.resolveStyledTypeface(activity, activeFont, st));
            chip.setTag("keep_custom_font");
            chip.setBackgroundResource(st.equals(activeStyle) ? R.drawable.bg_neon_red_button : R.drawable.bg_glass_pill);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    TextOverlayItem item = ensureSelected();
                    item.fontStyle = st;
                    refreshStyleChips();
                    overlayStage.invalidate();
                    callbacks.onProjectChanged(true);
                }
            });
            containerFontStyles.addView(chip);
        }
    }

    private void syncStyleControls() {
        TextOverlayItem item = selectedText;
        if (item == null) return;
        int sizeProg = Math.max(0, Math.min(192, Math.round(item.fontSizePx - 8f)));
        seekSize.setProgress(sizeProg);
        tvSizeVal.setText(Math.round(item.fontSizePx) + " px");

        switchGradient.setChecked(item.gradientEnabled, false);
        switchBgPill.setChecked(item.hasBackgroundPill, false);

        int strokeProg = Math.max(0, Math.min(18, Math.round(item.strokeWidthPx)));
        seekStroke.setProgress(strokeProg);
        tvStrokeVal.setText(strokeProg + " px");

        int shProg = Math.max(0, Math.min(24, Math.round(item.shadowRadius)));
        seekShadow.setProgress(shProg);
        tvShadowVal.setText(String.valueOf(shProg));

        int letProg = Math.max(0, Math.min(58, Math.round((item.letterSpacing + 0.08f) / 0.01f)));
        seekLetter.setProgress(letProg);
        tvLetterVal.setText(String.format(Locale.US, "%.2f", item.letterSpacing));

        int lineProg = Math.max(0, Math.min(16, Math.round((item.lineSpacingMult - 0.8f) / 0.1f)));
        seekLine.setProgress(lineProg);
        tvLineVal.setText(String.format(Locale.US, "%.1fx", item.lineSpacingMult));

        refreshAlignmentButtons();

        int opProg = Math.max(0, Math.min(100, Math.round(item.opacity * 100f)));
        seekOpacity.setProgress(opProg);
        tvOpacityVal.setText(opProg + "%");

        int rotProg = Math.max(0, Math.min(360, Math.round(item.rotationDeg + 180f)));
        seekRotation.setProgress(rotProg);
        tvRotationVal.setText(Math.round(item.rotationDeg) + "°");
    }

    private void refreshAlignmentButtons() {
        int align = selectedText != null ? selectedText.textAlignment : TextOverlayItem.ALIGN_CENTER;
        btnAlignLeft.setBackgroundResource(align == TextOverlayItem.ALIGN_LEFT ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
        btnAlignCenter.setBackgroundResource(align == TextOverlayItem.ALIGN_CENTER ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
        btnAlignRight.setBackgroundResource(align == TextOverlayItem.ALIGN_RIGHT ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
    }

    private void refreshAnimationChips() {
        float d = activity.getResources().getDisplayMetrics().density;
        String activeEnt = selectedText != null ? selectedText.entranceAnim : TextOverlayItem.ANIM_NONE;
        String activeExt = selectedText != null ? selectedText.exitAnim : TextOverlayItem.ANIM_NONE;
        String activeLoop = selectedText != null ? selectedText.loopAnim : TextOverlayItem.ANIM_NONE;

        containerEntrance.removeAllViews();
        for (int i = 0; i < ENTRANCE_ANIMS.length; i++) {
            final String key = ENTRANCE_ANIMS[i];
            TextView chip = createChip(TranslationManager.get(activity, "anim_" + key), d);
            chip.setBackgroundResource(key.equals(activeEnt) ? R.drawable.bg_neon_red_button : R.drawable.bg_glass_pill);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    TextOverlayItem item = ensureSelected();
                    item.entranceAnim = key;
                    refreshAnimationChips();
                    textTimeline.invalidate();
                    callbacks.onReplayAnimationRequested(item.startTimeMs);
                    callbacks.onProjectChanged(true);
                }
            });
            containerEntrance.addView(chip);
        }

        containerExit.removeAllViews();
        for (int i = 0; i < EXIT_ANIMS.length; i++) {
            final String key = EXIT_ANIMS[i];
            TextView chip = createChip(TranslationManager.get(activity, "anim_" + key), d);
            chip.setBackgroundResource(key.equals(activeExt) ? R.drawable.bg_neon_blue_button : R.drawable.bg_glass_pill);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    TextOverlayItem item = ensureSelected();
                    item.exitAnim = key;
                    refreshAnimationChips();
                    textTimeline.invalidate();
                    callbacks.onReplayAnimationRequested(Math.max(item.startTimeMs, item.endTimeMs - item.animDurationMs - 200L));
                    callbacks.onProjectChanged(true);
                }
            });
            containerExit.addView(chip);
        }

        containerLoop.removeAllViews();
        for (int i = 0; i < LOOP_ANIMS.length; i++) {
            final String key = LOOP_ANIMS[i];
            TextView chip = createChip(TranslationManager.get(activity, "anim_" + key), d);
            chip.setBackgroundResource(key.equals(activeLoop) ? R.drawable.bg_neon_red_button : R.drawable.bg_glass_pill);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    TextOverlayItem item = ensureSelected();
                    item.loopAnim = key;
                    refreshAnimationChips();
                    callbacks.onReplayAnimationRequested(item.startTimeMs);
                    callbacks.onProjectChanged(true);
                }
            });
            containerLoop.addView(chip);
        }
    }

    private void syncAnimControls() {
        if (selectedText == null) return;
        int durProg = Math.max(0, Math.min(28, (int) ((selectedText.animDurationMs - 200L) / 100L)));
        seekAnimDur.setProgress(durProg);
        tvAnimDurVal.setText(String.format(Locale.US, "%.1fs", selectedText.animDurationMs / 1000f));

        int spProg = Math.max(0, Math.min(11, Math.round((selectedText.animSpeed - 0.25f) / 0.25f)));
        seekAnimSpeed.setProgress(spProg);
        tvAnimSpeedVal.setText(String.format(Locale.US, "%.2fx", selectedText.animSpeed));

        int delProg = Math.max(0, Math.min(30, (int) (selectedText.animDelayMs / 100L)));
        seekAnimDelay.setProgress(delProg);
        tvAnimDelayVal.setText(String.format(Locale.US, "%.1fs", selectedText.animDelayMs / 1000f));
    }

    private void syncTimelineControls() {
        if (selectedText == null) {
            tvTlDurationBadge.setText("0.0s");
            tvTlStartVal.setText("00:00.0");
            tvTlEndVal.setText("00:00.0");
            return;
        }
        String dur = String.format(Locale.US, "%.1fs", selectedText.getDurationMs() / 1000f);
        tvTlDurationBadge.setText(TranslationManager.format(activity, "txt_duration_fmt", dur));
        tvTlStartVal.setText(VideoUtils.formatDurationPrecise(selectedText.startTimeMs));
        tvTlEndVal.setText(VideoUtils.formatDurationPrecise(selectedText.endTimeMs));
    }

    private TextOverlayItem ensureSelected() {
        if (selectedText == null) {
            if (!project.textOverlays.isEmpty()) {
                selectedText = project.textOverlays.get(project.textOverlays.size() - 1);
            } else {
                addNewTextLayer();
            }
        }
        return selectedText;
    }

    private TextView createChip(String label, float d) {
        TextView chip = new TextView(activity);
        chip.setText(label);
        chip.setTextColor(Color.WHITE);
        chip.setTextSize(12f);
        chip.setGravity(Gravity.CENTER);
        chip.setTypeface(TranslationManager.getUiTypeface(activity));
        chip.setPadding((int) (13 * d), (int) (9 * d), (int) (13 * d), (int) (9 * d));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd((int) (8 * d));
        chip.setLayoutParams(lp);
        return chip;
    }

    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }
}
