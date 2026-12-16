package com.angkor.editor;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;

import androidx.test.core.app.ApplicationProvider;

import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.TextOverlayItem;
import com.angkor.editor.util.FontManager;
import com.angkor.editor.util.TextAnimationRenderer;
import com.angkor.editor.util.TranslationManager;

import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class AdvancedTextSystemTest {

    @Test
    public void textOverlayItemJsonRoundTripAndClamping() throws Exception {
        TextOverlayItem item = new TextOverlayItem();
        item.text = "សួស្តី Angkor";
        item.fontName = "Khmer";
        item.fontStyle = TextOverlayItem.STYLE_EXTRA_BOLD;
        item.fontSizePx = 148f;
        item.textColor = Color.YELLOW;
        item.gradientEnabled = true;
        item.gradientStartColor = 0xFFFF304F;
        item.gradientEndColor = 0xFF287BFF;
        item.hasBackgroundPill = false;
        item.backgroundColor = 0xCC112233;
        item.strokeWidthPx = 6.5f;
        item.strokeColor = Color.BLACK;
        item.shadowRadius = 12f;
        item.shadowColor = 0xAA000000;
        item.letterSpacing = 0.14f;
        item.lineSpacingMult = 1.45f;
        item.textAlignment = TextOverlayItem.ALIGN_RIGHT;
        item.opacity = 0.85f;
        item.rotationDeg = -35f;
        item.normX = 0.35f;
        item.normY = 0.72f;
        item.startTimeMs = 1200L;
        item.endTimeMs = 5600L;
        item.entranceAnim = TextOverlayItem.ENT_TYPEWRITER;
        item.exitAnim = TextOverlayItem.EXT_BOUNCE_OUT;
        item.loopAnim = TextOverlayItem.LOOP_FLOATING;
        item.animDurationMs = 900L;
        item.animSpeed = 1.5f;
        item.animDelayMs = 250L;

        JSONObject json = item.toJson();
        TextOverlayItem restored = TextOverlayItem.fromJson(json);

        Assert.assertEquals(item.text, restored.text);
        Assert.assertEquals(item.fontName, restored.fontName);
        Assert.assertEquals(TextOverlayItem.STYLE_EXTRA_BOLD, restored.fontStyle);
        Assert.assertEquals(148f, restored.fontSizePx, 0.01f);
        Assert.assertTrue(restored.gradientEnabled);
        Assert.assertEquals(0xFFFF304F, restored.gradientStartColor);
        Assert.assertEquals(0xFF287BFF, restored.gradientEndColor);
        Assert.assertFalse(restored.hasBackgroundPill);
        Assert.assertEquals(6.5f, restored.strokeWidthPx, 0.01f);
        Assert.assertEquals(12f, restored.shadowRadius, 0.01f);
        Assert.assertEquals(0.14f, restored.letterSpacing, 0.01f);
        Assert.assertEquals(1.45f, restored.lineSpacingMult, 0.01f);
        Assert.assertEquals(TextOverlayItem.ALIGN_RIGHT, restored.textAlignment);
        Assert.assertEquals(0.85f, restored.opacity, 0.01f);
        Assert.assertEquals(-35f, restored.rotationDeg, 0.01f);
        Assert.assertEquals(1200L, restored.startTimeMs);
        Assert.assertEquals(5600L, restored.endTimeMs);
        Assert.assertEquals(TextOverlayItem.ENT_TYPEWRITER, restored.entranceAnim);
        Assert.assertEquals(TextOverlayItem.EXT_BOUNCE_OUT, restored.exitAnim);
        Assert.assertEquals(TextOverlayItem.LOOP_FLOATING, restored.loopAnim);
        Assert.assertEquals(900L, restored.animDurationMs);
        Assert.assertEquals(1.5f, restored.animSpeed, 0.01f);
        Assert.assertEquals(250L, restored.animDelayMs);

        // Bounds check for 8px .. 200px clamping
        JSONObject clampedJson = item.toJson();
        clampedJson.put("fontSizePx", 450.0);
        Assert.assertEquals(200f, TextOverlayItem.fromJson(clampedJson).fontSizePx, 0.01f);

        clampedJson.put("fontSizePx", 2.0);
        Assert.assertEquals(8f, TextOverlayItem.fromJson(clampedJson).fontSizePx, 0.01f);
    }

    @Test
    public void khmerGraphemeSlicingPreservesClusters() {
        String khmer = "សួស្តី";
        Assert.assertEquals("", TextAnimationRenderer.sliceGraphemes(khmer, 0f));
        String partial = TextAnimationRenderer.sliceGraphemes(khmer, 0.5f);
        Assert.assertFalse(partial.isEmpty());
        Assert.assertTrue(khmer.startsWith(partial));
        Assert.assertEquals(khmer, TextAnimationRenderer.sliceGraphemes(khmer, 1.0f));
    }

    @Test
    public void rendererDrawsAllEntranceExitLoopCombinationsSafely() {
        Context context = ApplicationProvider.getApplicationContext();
        EditorProject project = new EditorProject();

        String[] entrances = new String[] {
                TextOverlayItem.ANIM_NONE, TextOverlayItem.ENT_FADE_IN, TextOverlayItem.ENT_SLIDE_UP,
                TextOverlayItem.ENT_SLIDE_DOWN, TextOverlayItem.ENT_SLIDE_LEFT, TextOverlayItem.ENT_SLIDE_RIGHT,
                TextOverlayItem.ENT_ZOOM_IN, TextOverlayItem.ENT_BOUNCE_IN, TextOverlayItem.ENT_TYPEWRITER
        };
        String[] exits = new String[] {
                TextOverlayItem.ANIM_NONE, TextOverlayItem.EXT_FADE_OUT, TextOverlayItem.EXT_SLIDE_OUT,
                TextOverlayItem.EXT_ZOOM_OUT, TextOverlayItem.EXT_BOUNCE_OUT
        };
        String[] loops = new String[] {
                TextOverlayItem.ANIM_NONE, TextOverlayItem.LOOP_PULSE, TextOverlayItem.LOOP_FLOATING,
                TextOverlayItem.LOOP_SHAKE, TextOverlayItem.LOOP_SWING, TextOverlayItem.LOOP_BLINK
        };

        Bitmap bmp = Bitmap.createBitmap(720, 480, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        List<TextAnimationRenderer.HitBox> hitBoxes = new ArrayList<TextAnimationRenderer.HitBox>();

        for (int i = 0; i < entrances.length; i++) {
            project.textOverlays.clear();
            TextOverlayItem item = new TextOverlayItem();
            item.text = "អង្គរវត្ត Angkor";
            item.fontName = "Khmer";
            item.fontStyle = TextOverlayItem.STYLE_BOLD_ITALIC;
            item.gradientEnabled = (i % 2 == 0);
            item.strokeWidthPx = 3f;
            item.startTimeMs = 0L;
            item.endTimeMs = 4000L;
            item.entranceAnim = entrances[i];
            item.exitAnim = exits[i % exits.length];
            item.loopAnim = loops[i % loops.length];
            project.textOverlays.add(item);

            long[] sampleTimes = new long[] { 150L, 1800L, 3850L };
            for (int t = 0; t < sampleTimes.length; t++) {
                TextAnimationRenderer.drawProjectOverlaysAtTime(
                        canvas, context, project, 720, 480, sampleTimes[t], item.id, true, hitBoxes
                );
                Assert.assertEquals(1, hitBoxes.size());
            }
        }
        bmp.recycle();
    }

    @Test
    public void builtInFontsAndBilingualTextTranslationsAvailable() {
        Context context = ApplicationProvider.getApplicationContext();
        List<FontManager.FontItem> builtIn = FontManager.getBuiltInFonts();
        Assert.assertTrue(builtIn.size() >= 8);

        String[] keys = new String[] {
                "fstyle_EXTRA_BOLD", "anim_TYPEWRITER", "anim_BOUNCE_OUT",
                "anim_FLOATING", "txt_import_font_btn", "txt_tool_timeline"
        };

        TranslationManager.setLanguage(context, TranslationManager.LANG_KHMER);
        for (int i = 0; i < keys.length; i++) {
            String val = TranslationManager.get(context, keys[i]);
            Assert.assertNotEquals(keys[i], val);
            Assert.assertFalse(val.trim().isEmpty());
        }

        TranslationManager.setLanguage(context, TranslationManager.LANG_ENGLISH);
        for (int i = 0; i < keys.length; i++) {
            String val = TranslationManager.get(context, keys[i]);
            Assert.assertNotEquals(keys[i], val);
            Assert.assertFalse(val.trim().isEmpty());
        }

        TranslationManager.setLanguage(context, TranslationManager.LANG_KHMER);
    }
}
