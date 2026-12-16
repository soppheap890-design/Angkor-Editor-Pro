package com.angkor.editor;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.angkor.editor.util.TranslationManager;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class TranslationManagerTest {

    @Test
    public void defaultLanguageIsKhmerAndSwitchesPersistently() {
        Context context = ApplicationProvider.getApplicationContext();

        Assert.assertEquals(TranslationManager.LANG_KHMER, TranslationManager.getLanguage(context));
        Assert.assertTrue(TranslationManager.isKhmer(context));
        Assert.assertEquals("ការកំណត់", TranslationManager.get(context, "settings_title"));
        Assert.assertEquals("នាំចូលវីដេអូ", TranslationManager.get(context, "btn_import_video"));

        TranslationManager.setLanguage(context, TranslationManager.LANG_ENGLISH);
        Assert.assertEquals(TranslationManager.LANG_ENGLISH, TranslationManager.getLanguage(context));
        Assert.assertFalse(TranslationManager.isKhmer(context));
        Assert.assertEquals("Studio Settings", TranslationManager.get(context, "settings_title"));
        Assert.assertEquals("Import Video", TranslationManager.get(context, "btn_import_video"));

        TranslationManager.setLanguage(context, TranslationManager.LANG_KHMER);
        Assert.assertEquals("នាំចូលវីដេអូ", TranslationManager.get(context, "btn_import_video"));
    }
}
