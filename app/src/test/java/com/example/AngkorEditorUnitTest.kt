package com.example

import com.example.model.EditorProject
import com.example.model.VideoClipItem
import com.example.util.AppLanguage
import com.example.util.TranslationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AngkorEditorUnitTest {

    @Test
    fun translationStrings_provideKhmerDefaultAndEnglish() {
        assertEquals(AppLanguage.KM, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))
        assertEquals("ទំព័រដើម", TranslationManager.kmStrings.home)
        assertEquals("កាត់តវីដេអូ", TranslationManager.kmStrings.videoEditor)
        assertEquals("នាំចូលវីដេអូ", TranslationManager.kmStrings.importVideo)
        assertEquals("Home", TranslationManager.enStrings.home)
        assertEquals("Video Editor", TranslationManager.enStrings.videoEditor)
    }

    @Test
    fun editorProject_computesTrimmedAndSpedUpTotalDuration() {
        val clip1 = VideoClipItem(
            uriString = "content://video/1",
            displayName = "Clip 1",
            durationMs = 10_000L,
            trimStartMs = 2_000L,
            trimEndMs = 8_000L,
            speed = 2.0f
        )
        val clip2 = VideoClipItem(
            uriString = "content://video/2",
            displayName = "Clip 2",
            durationMs = 4_000L
        )
        val project = EditorProject(clips = listOf(clip1, clip2))
        assertEquals(3_000L, clip1.effectiveDurationMs)
        assertEquals(7_000L, project.totalDurationMs)
        assertTrue(project.title.isNotBlank())
    }
}
