package com.example;

import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.model.VideoClipItem;
import org.junit.Assert;
import org.junit.Test;

public class AngkorEditorJavaTest {

    @Test
    public void videoClipEffectiveDurationRespectsTrimAndSpeed() {
        VideoClipItem clip = new VideoClipItem("content://test/1", "clip1.mp4", 10000L);
        clip.trimStartMs = 2000L;
        clip.trimEndMs = 8000L;
        clip.speed = 2.0f;
        Assert.assertEquals(3000L, clip.getEffectiveDurationMs());
    }

    @Test
    public void editorProjectDeepCopyIsIsolated() {
        EditorProject orig = new EditorProject();
        orig.title = "Khmer Reel";
        orig.clips.add(new VideoClipItem("content://v/1", "a.mp4", 4000L));
        orig.textLayers.add(new TextLayerItem("សួស្តី"));
        orig.imageLayers.add(new ImageLayerItem("", "🔥", true, "EMOJI"));

        EditorProject copy = orig.deepCopy();
        copy.title = "Modified";
        copy.clips.get(0).speed = 0.5f;
        copy.textLayers.get(0).fontSizePx = 120f;

        Assert.assertEquals("Khmer Reel", orig.title);
        Assert.assertEquals(1.0f, orig.clips.get(0).speed, 0.001f);
        Assert.assertEquals(32f, orig.textLayers.get(0).fontSizePx, 0.001f);
        Assert.assertEquals(4000L, orig.getTotalDurationMs());
    }
}
