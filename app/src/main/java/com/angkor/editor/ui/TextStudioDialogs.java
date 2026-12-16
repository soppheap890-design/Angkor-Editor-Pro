package com.angkor.editor.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.angkor.editor.util.FontManager;
import com.angkor.editor.util.TranslationManager;
import com.example.R;

public class TextStudioDialogs {

    public interface OnFontConfirmedListener {
        void onFontConfirmed(FontManager.StagedFont staged);
    }

    public interface OnColorPickedListener {
        void onColorPicked(int color);
    }

    public static void showFontPreviewDialog(
            final Context context,
            final FontManager.StagedFont staged,
            final OnFontConfirmedListener listener
    ) {
        if (staged == null) return;
        float d = context.getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_glass_card);
        int pad = (int) (20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(context);
        title.setText(TranslationManager.get(context, "dlg_font_preview_title"));
        title.setTextColor(Color.WHITE);
        title.setTextSize(17f);
        title.setTypeface(TranslationManager.getUiTypeface(context), Typeface.BOLD);
        root.addView(title);

        TextView meta = new TextView(context);
        meta.setText(staged.displayName + " • " + staged.extension);
        meta.setTextColor(0xFF287BFF);
        meta.setTextSize(12.5f);
        meta.setPadding(0, (int) (4 * d), 0, (int) (12 * d));
        root.addView(meta);

        TextView previewBox = new TextView(context);
        previewBox.setText(TranslationManager.get(context, "dlg_font_preview_sample"));
        previewBox.setTextColor(Color.WHITE);
        previewBox.setTextSize(22f);
        previewBox.setGravity(Gravity.CENTER);
        previewBox.setTypeface(staged.typeface);
        previewBox.setBackgroundResource(R.drawable.bg_glass_input);
        int boxPad = (int) (16 * d);
        previewBox.setPadding(boxPad, boxPad, boxPad, boxPad);
        root.addView(previewBox);

        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = (int) (16 * d);
        actions.setLayoutParams(actLp);

        TextView btnCancel = new TextView(context);
        btnCancel.setText(TranslationManager.get(context, "btn_cancel"));
        btnCancel.setTextColor(Color.WHITE);
        btnCancel.setTextSize(13.5f);
        btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setBackgroundResource(R.drawable.bg_glass_pill);
        btnCancel.setTypeface(TranslationManager.getUiTypeface(context));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int) (46 * d), 1f);
        cLp.setMarginEnd((int) (8 * d));
        btnCancel.setLayoutParams(cLp);

        TextView btnApply = new TextView(context);
        btnApply.setText(TranslationManager.get(context, "dlg_font_add_apply"));
        btnApply.setTextColor(Color.WHITE);
        btnApply.setTextSize(13.5f);
        btnApply.setGravity(Gravity.CENTER);
        btnApply.setBackgroundResource(R.drawable.bg_neon_blue_button);
        btnApply.setTypeface(TranslationManager.getUiTypeface(context), Typeface.BOLD);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, (int) (46 * d), 1.6f);
        btnApply.setLayoutParams(aLp);

        actions.addView(btnCancel);
        actions.addView(btnApply);
        root.addView(actions);

        final AlertDialog dlg = new AlertDialog.Builder(context)
                .setView(root)
                .create();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (staged.tempFile != null && staged.tempFile.exists()) {
                    staged.tempFile.delete();
                }
                dlg.dismiss();
            }
        });

        btnApply.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                if (listener != null) {
                    listener.onFontConfirmed(staged);
                }
            }
        });

        dlg.show();
    }

    public static void showColorPickerDialog(
            final Context context,
            int initialColor,
            final OnColorPickedListener listener
    ) {
        float d = context.getResources().getDisplayMetrics().density;
        final int[] rgb = new int[]{Color.red(initialColor), Color.green(initialColor), Color.blue(initialColor)};

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_glass_card);
        int pad = (int) (20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(context);
        title.setText(TranslationManager.get(context, "dlg_color_picker_title"));
        title.setTextColor(Color.WHITE);
        title.setTextSize(17f);
        title.setTypeface(TranslationManager.getUiTypeface(context), Typeface.BOLD);
        root.addView(title);

        final View previewSwatch = new View(context);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (48 * d));
        swLp.topMargin = (int) (12 * d);
        swLp.bottomMargin = (int) (12 * d);
        previewSwatch.setLayoutParams(swLp);

        final GradientDrawable swBg = new GradientDrawable();
        swBg.setCornerRadius(14f * d);
        swBg.setColor(Color.rgb(rgb[0], rgb[1], rgb[2]));
        swBg.setStroke((int) (2 * d), 0x66FFFFFF);
        previewSwatch.setBackground(swBg);
        root.addView(previewSwatch);

        final SeekBar seekR = addChannelSeek(context, root, "R", rgb[0], 0xFFFF304F, d);
        final SeekBar seekG = addChannelSeek(context, root, "G", rgb[1], 0xFF06D6A0, d);
        final SeekBar seekB = addChannelSeek(context, root, "B", rgb[2], 0xFF287BFF, d);

        SeekBar.OnSeekBarChangeListener updater = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                rgb[0] = seekR.getProgress();
                rgb[1] = seekG.getProgress();
                rgb[2] = seekB.getProgress();
                swBg.setColor(Color.rgb(rgb[0], rgb[1], rgb[2]));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
        seekR.setOnSeekBarChangeListener(updater);
        seekG.setOnSeekBarChangeListener(updater);
        seekB.setOnSeekBarChangeListener(updater);

        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = (int) (16 * d);
        actions.setLayoutParams(actLp);

        TextView btnCancel = new TextView(context);
        btnCancel.setText(TranslationManager.get(context, "btn_cancel"));
        btnCancel.setTextColor(Color.WHITE);
        btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setBackgroundResource(R.drawable.bg_glass_pill);
        btnCancel.setTypeface(TranslationManager.getUiTypeface(context));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int) (46 * d), 1f);
        cLp.setMarginEnd((int) (8 * d));
        btnCancel.setLayoutParams(cLp);

        TextView btnOk = new TextView(context);
        btnOk.setText(TranslationManager.get(context, "btn_apply"));
        btnOk.setTextColor(Color.WHITE);
        btnOk.setGravity(Gravity.CENTER);
        btnOk.setBackgroundResource(R.drawable.bg_neon_red_button);
        btnOk.setTypeface(TranslationManager.getUiTypeface(context), Typeface.BOLD);
        LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(0, (int) (46 * d), 1f);
        btnOk.setLayoutParams(oLp);

        actions.addView(btnCancel);
        actions.addView(btnOk);
        root.addView(actions);

        final AlertDialog dlg = new AlertDialog.Builder(context).setView(root).create();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        btnOk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                if (listener != null) {
                    listener.onColorPicked(Color.rgb(rgb[0], rgb[1], rgb[2]));
                }
            }
        });
        dlg.show();
    }

    private static SeekBar addChannelSeek(Context ctx, LinearLayout parent, String label, int initial, int tint, float d) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (6 * d);
        row.setLayoutParams(lp);

        TextView lbl = new TextView(ctx);
        lbl.setText(label);
        lbl.setTextColor(tint);
        lbl.setTextSize(13f);
        lbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        lbl.setLayoutParams(new LinearLayout.LayoutParams((int) (24 * d), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(lbl);

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(255);
        sb.setProgress(initial);
        sb.setProgressDrawable(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.bg_seekbar_track));
        sb.setThumb(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.bg_seekbar_thumb));
        sb.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(sb);

        parent.addView(row);
        return sb;
    }
}
