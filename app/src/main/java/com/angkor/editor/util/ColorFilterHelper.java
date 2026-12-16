package com.angkor.editor.util;

import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.RenderEffect;
import android.os.Build;
import android.view.View;

import com.angkor.editor.model.EditorProject;

public class ColorFilterHelper {

    public static ColorMatrix buildColorMatrix(EditorProject project) {
        ColorMatrix matrix = new ColorMatrix();
        if (project == null) {
            return matrix;
        }

        String preset = project.filterPreset != null ? project.filterPreset : "Original";
        ColorMatrix presetMatrix = getPresetMatrix(preset);
        matrix.postConcat(presetMatrix);

        if (Math.abs(project.saturation - 1.0f) > 0.01f) {
            ColorMatrix sat = new ColorMatrix();
            sat.setSaturation(Math.max(0f, Math.min(2f, project.saturation)));
            matrix.postConcat(sat);
        }

        float contrast = Math.max(0.5f, Math.min(2.0f, project.contrast));
        float brightnessOffset = project.brightness * 120f;
        float translate = (-0.5f * contrast + 0.5f) * 255f + brightnessOffset;
        float warmR = 1.0f + Math.max(0f, project.warmth) * 0.25f;
        float warmB = 1.0f + Math.max(0f, -project.warmth) * 0.25f;

        ColorMatrix bcw = new ColorMatrix(new float[]{
                contrast * warmR, 0, 0, 0, translate,
                0, contrast, 0, 0, translate,
                0, 0, contrast * warmB, 0, translate,
                0, 0, 0, 1, 0
        });
        matrix.postConcat(bcw);
        return matrix;
    }

    public static ColorMatrix getPresetMatrix(String preset) {
        ColorMatrix cm = new ColorMatrix();
        if ("Angkor Gold".equals(preset)) {
            cm.set(new float[]{
                    1.18f, 0.08f, 0f, 0f, 12f,
                    0.04f, 1.08f, 0f, 0f, 6f,
                    0f, 0f, 0.82f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f
            });
        } else if ("Neon Cyber".equals(preset)) {
            cm.set(new float[]{
                    1.22f, 0f, 0.12f, 0f, -6f,
                    0f, 0.94f, 0.14f, 0f, 0f,
                    0.12f, 0.08f, 1.30f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
            });
        } else if ("Cinema Noir".equals(preset)) {
            cm.setSaturation(0f);
            ColorMatrix c = new ColorMatrix(new float[]{
                    1.25f, 0, 0, 0, -28f,
                    0, 1.25f, 0, 0, -28f,
                    0, 0, 1.25f, 0, -28f,
                    0, 0, 0, 1, 0
            });
            cm.postConcat(c);
        } else if ("Teal Orange".equals(preset)) {
            cm.set(new float[]{
                    1.15f, 0.06f, -0.05f, 0f, 8f,
                    0f, 1.02f, 0.08f, 0f, 2f,
                    -0.06f, 0.12f, 1.18f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
            });
        } else if ("Sunset".equals(preset)) {
            cm.set(new float[]{
                    1.24f, 0.06f, 0f, 0f, 18f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.85f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
            });
        } else if ("Arctic".equals(preset)) {
            cm.set(new float[]{
                    0.88f, 0f, 0.05f, 0f, -4f,
                    0f, 1.04f, 0.06f, 0f, 4f,
                    0.06f, 0.08f, 1.26f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
            });
        } else if ("Vintage".equals(preset)) {
            cm.set(new float[]{
                    0.95f, 0.18f, 0.05f, 0f, 16f,
                    0.05f, 0.92f, 0.06f, 0f, 12f,
                    0f, 0.08f, 0.78f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
            });
        }
        return cm;
    }

    public static void applyToPreviewView(View targetView, View fallbackTintOverlay, EditorProject project) {
        if (targetView == null) {
            return;
        }
        ColorMatrix matrix = buildColorMatrix(project);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isIdentity(project)) {
                targetView.setRenderEffect(null);
            } else {
                RenderEffect effect = RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(matrix));
                targetView.setRenderEffect(effect);
            }
            if (fallbackTintOverlay != null) {
                fallbackTintOverlay.setVisibility(View.GONE);
            }
        } else if (fallbackTintOverlay != null) {
            int tintColor = getPresetFallbackOverlayColor(project);
            if (tintColor == 0) {
                fallbackTintOverlay.setVisibility(View.GONE);
            } else {
                fallbackTintOverlay.setVisibility(View.VISIBLE);
                fallbackTintOverlay.setBackgroundColor(tintColor);
            }
        }
    }

    private static boolean isIdentity(EditorProject p) {
        if (p == null) {
            return true;
        }
        return "Original".equals(p.filterPreset)
                && Math.abs(p.brightness) < 0.02f
                && Math.abs(p.contrast - 1.0f) < 0.02f
                && Math.abs(p.saturation - 1.0f) < 0.02f
                && Math.abs(p.warmth) < 0.02f;
    }

    private static int getPresetFallbackOverlayColor(EditorProject p) {
        if (p == null || p.filterPreset == null) {
            return 0;
        }
        String preset = p.filterPreset;
        if ("Angkor Gold".equals(preset) || "Sunset".equals(preset)) {
            return 0x26FFAA33;
        } else if ("Neon Cyber".equals(preset)) {
            return 0x26287BFF;
        } else if ("Cinema Noir".equals(preset)) {
            return 0x55000000;
        } else if ("Teal Orange".equals(preset)) {
            return 0x2200C8FF;
        } else if ("Arctic".equals(preset)) {
            return 0x2688CCFF;
        } else if ("Vintage".equals(preset)) {
            return 0x26D4A373;
        }
        return 0;
    }
}
