package com.angkor.editor.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.provider.OpenableColumns;

import androidx.core.content.res.ResourcesCompat;

import com.angkor.editor.model.TextOverlayItem;
import com.example.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class FontManager {

    private static final String PREFS_NAME = "angkor_custom_fonts";
    private static final String KEY_CUSTOM_FONTS = "custom_fonts_json";
    private static final String DIR_FONTS = "custom_fonts";
    public static final String CUSTOM_PREFIX = "custom:";

    private static final Map<String, Typeface> TYPEFACE_CACHE = new HashMap<String, Typeface>();

    public static class FontItem {
        public String id;
        public String displayName;
        public String filePath;
        public boolean isCustom;
        public boolean isKhmerRecommended;
        public String formatTag; // TTF / OTF / SYS

        public FontItem(String id, String displayName, String filePath, boolean isCustom, boolean isKhmerRecommended, String formatTag) {
            this.id = id;
            this.displayName = displayName;
            this.filePath = filePath;
            this.isCustom = isCustom;
            this.isKhmerRecommended = isKhmerRecommended;
            this.formatTag = formatTag;
        }
    }

    public static class StagedFont {
        public File tempFile;
        public String displayName;
        public String extension;
        public Typeface typeface;
    }

    public static List<FontItem> getBuiltInFonts() {
        List<FontItem> list = new ArrayList<FontItem>();
        list.add(new FontItem("Khmer", "ខ្មែរ (Kantumruy)", "", false, true, "TTF"));
        list.add(new FontItem("Noto Khmer", "ខ្មែរ (Noto Sans)", "", false, true, "TTF"));
        list.add(new FontItem("Outfit", "Outfit", "", false, false, "TTF"));
        list.add(new FontItem("Jakarta", "Jakarta", "", false, false, "TTF"));
        list.add(new FontItem("Playfair", "Playfair", "", false, false, "TTF"));
        list.add(new FontItem("Bebas", "Bebas Neue", "", false, false, "TTF"));
        list.add(new FontItem("Pacifico", "Pacifico", "", false, false, "TTF"));
        list.add(new FontItem("Mono", "JetBrains Mono", "", false, false, "TTF"));
        return list;
    }

    public static List<FontItem> getCustomFonts(Context context) {
        List<FontItem> result = new ArrayList<FontItem>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_CUSTOM_FONTS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;
                String id = obj.optString("id", "");
                String name = obj.optString("displayName", "Custom Font");
                String path = obj.optString("filePath", "");
                String ext = obj.optString("formatTag", "TTF");
                if (!id.isEmpty() && !path.isEmpty() && new File(path).exists()) {
                    result.add(new FontItem(id, name, path, true, false, ext));
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public static List<FontItem> getAllFonts(Context context) {
        List<FontItem> all = new ArrayList<FontItem>();
        all.addAll(getCustomFonts(context));
        all.addAll(getBuiltInFonts());
        return all;
    }

    public static StagedFont stageFontFromUri(Context context, Uri uri) {
        if (uri == null) {
            return null;
        }
        String fileName = queryFileName(context, uri);
        String lower = fileName.toLowerCase(Locale.US);
        String ext = lower.endsWith(".otf") ? "otf" : "ttf";

        File cacheDir = new File(context.getCacheDir(), "staged_fonts");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
        File tempFile = new File(cacheDir, "preview_" + System.currentTimeMillis() + "." + ext);

        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = context.getContentResolver().openInputStream(uri);
            if (in == null) {
                return null;
            }
            byte[] header = new byte[4];
            int hRead = in.read(header);
            if (hRead < 4) {
                return null;
            }
            boolean isValidHeader = isSfntFontHeader(header);
            if (!isValidHeader && !lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
                return null;
            }
            if (header[0] == 'O' && header[1] == 'T' && header[2] == 'T' && header[3] == 'O') {
                ext = "otf";
            }

            out = new FileOutputStream(tempFile);
            out.write(header, 0, hRead);
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.flush();

            Typeface tf = Typeface.createFromFile(tempFile);
            if (tf == null) {
                tempFile.delete();
                return null;
            }

            String cleanName = fileName;
            int dot = cleanName.lastIndexOf('.');
            if (dot > 0) {
                cleanName = cleanName.substring(0, dot);
            }
            cleanName = cleanName.replace('_', ' ').replace('-', ' ').trim();
            if (cleanName.isEmpty()) {
                cleanName = "Custom Font";
            }

            StagedFont staged = new StagedFont();
            staged.tempFile = tempFile;
            staged.displayName = cleanName;
            staged.extension = ext.toUpperCase(Locale.US);
            staged.typeface = tf;
            return staged;
        } catch (Exception e) {
            if (tempFile.exists()) {
                tempFile.delete();
            }
            return null;
        } finally {
            try {
                if (in != null) in.close();
                if (out != null) out.close();
            } catch (Exception ignored) {
            }
        }
    }

    public static FontItem commitStagedFont(Context context, StagedFont staged) {
        if (staged == null || staged.tempFile == null || !staged.tempFile.exists()) {
            return null;
        }
        File dir = new File(context.getFilesDir(), DIR_FONTS);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String rawUuid = UUID.randomUUID().toString();
        String fontId = CUSTOM_PREFIX + rawUuid;
        String ext = staged.extension.toLowerCase(Locale.US);
        File dest = new File(dir, rawUuid + "." + ext);
        VideoUtils.copyFile(staged.tempFile, dest);
        staged.tempFile.delete();

        if (!dest.exists() || dest.length() == 0) {
            return null;
        }

        List<FontItem> current = getCustomFonts(context);
        FontItem created = new FontItem(fontId, staged.displayName, dest.getAbsolutePath(), true, false, staged.extension);
        current.add(0, created);
        saveCustomFonts(context, current);
        TYPEFACE_CACHE.put(fontId, Typeface.createFromFile(dest));
        return created;
    }

    public static void deleteCustomFont(Context context, String fontId) {
        List<FontItem> current = getCustomFonts(context);
        List<FontItem> kept = new ArrayList<FontItem>();
        for (int i = 0; i < current.size(); i++) {
            FontItem item = current.get(i);
            if (item.id.equals(fontId)) {
                File f = new File(item.filePath);
                if (f.exists()) {
                    f.delete();
                }
                TYPEFACE_CACHE.remove(fontId);
            } else {
                kept.add(item);
            }
        }
        saveCustomFonts(context, kept);
    }

    private static void saveCustomFonts(Context context, List<FontItem> items) {
        JSONArray arr = new JSONArray();
        try {
            for (int i = 0; i < items.size(); i++) {
                FontItem it = items.get(i);
                JSONObject obj = new JSONObject();
                obj.put("id", it.id);
                obj.put("displayName", it.displayName);
                obj.put("filePath", it.filePath);
                obj.put("formatTag", it.formatTag);
                arr.put(obj);
            }
        } catch (Exception ignored) {
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_FONTS, arr.toString())
                .apply();
    }

    private static boolean isSfntFontHeader(byte[] h) {
        if (h == null || h.length < 4) return false;
        // TrueType: 0x00010000 or 'true'
        boolean ttf = (h[0] == 0x00 && h[1] == 0x01 && h[2] == 0x00 && h[3] == 0x00)
                || (h[0] == 't' && h[1] == 'r' && h[2] == 'u' && h[3] == 'e');
        // OpenType CFF: 'OTTO'
        boolean otf = (h[0] == 'O' && h[1] == 'T' && h[2] == 'T' && h[3] == 'O');
        return ttf || otf;
    }

    private static String queryFileName(Context context, Uri uri) {
        String name = null;
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = null;
            try {
                cursor = context.getContentResolver().query(uri, null, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        name = cursor.getString(idx);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
        }
        if (name == null) {
            name = uri.getLastPathSegment();
        }
        return name != null ? name : "custom_font.ttf";
    }

    public static Typeface resolveBaseTypeface(Context context, String fontName) {
        if (fontName == null || fontName.isEmpty()) {
            fontName = "Outfit";
        }
        Typeface cached = TYPEFACE_CACHE.get(fontName);
        if (cached != null) {
            return cached;
        }
        if (fontName.startsWith(CUSTOM_PREFIX)) {
            List<FontItem> custom = getCustomFonts(context);
            for (int i = 0; i < custom.size(); i++) {
                if (custom.get(i).id.equals(fontName)) {
                    try {
                        Typeface tf = Typeface.createFromFile(custom.get(i).filePath);
                        if (tf != null) {
                            TYPEFACE_CACHE.put(fontName, tf);
                            return tf;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            return resolveBaseTypeface(context, "Outfit");
        }

        int resId = R.font.outfit;
        if ("Khmer".equals(fontName) || "Kantumruy".equals(fontName)) {
            resId = R.font.kantumruy_pro;
        } else if ("Noto Khmer".equals(fontName)) {
            resId = R.font.noto_sans_khmer;
        } else if ("Jakarta".equals(fontName)) {
            resId = R.font.plus_jakarta_sans;
        } else if ("Playfair".equals(fontName)) {
            resId = R.font.playfair_display;
        } else if ("Bebas".equals(fontName)) {
            resId = R.font.bebas_neue;
        } else if ("Pacifico".equals(fontName)) {
            resId = R.font.pacifico;
        } else if ("Mono".equals(fontName)) {
            resId = R.font.jetbrains_mono;
        }
        Typeface tf = ResourcesCompat.getFont(context, resId);
        if (tf != null) {
            TYPEFACE_CACHE.put(fontName, tf);
            return tf;
        }
        return Typeface.DEFAULT;
    }

    public static Typeface resolveStyledTypeface(Context context, String fontName, String style) {
        Typeface base = resolveBaseTypeface(context, fontName);
        if (style == null) {
            return base;
        }
        boolean italic = TextOverlayItem.STYLE_ITALIC.equals(style)
                || TextOverlayItem.STYLE_BOLD_ITALIC.equals(style);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            int weight = 400;
            if (TextOverlayItem.STYLE_THIN.equals(style)) weight = 100;
            else if (TextOverlayItem.STYLE_LIGHT.equals(style)) weight = 300;
            else if (TextOverlayItem.STYLE_REGULAR.equals(style)) weight = 400;
            else if (TextOverlayItem.STYLE_MEDIUM.equals(style)) weight = 500;
            else if (TextOverlayItem.STYLE_SEMI_BOLD.equals(style)) weight = 600;
            else if (TextOverlayItem.STYLE_BOLD.equals(style) || TextOverlayItem.STYLE_BOLD_ITALIC.equals(style)) weight = 700;
            else if (TextOverlayItem.STYLE_EXTRA_BOLD.equals(style)) weight = 900;
            return Typeface.create(base, weight, italic);
        } else {
            boolean bold = TextOverlayItem.STYLE_SEMI_BOLD.equals(style)
                    || TextOverlayItem.STYLE_BOLD.equals(style)
                    || TextOverlayItem.STYLE_EXTRA_BOLD.equals(style)
                    || TextOverlayItem.STYLE_BOLD_ITALIC.equals(style);
            int tfStyle = Typeface.NORMAL;
            if (bold && italic) tfStyle = Typeface.BOLD_ITALIC;
            else if (bold) tfStyle = Typeface.BOLD;
            else if (italic) tfStyle = Typeface.ITALIC;
            return Typeface.create(base, tfStyle);
        }
    }

    public static boolean needsFakeBold(String style) {
        return TextOverlayItem.STYLE_BOLD.equals(style)
                || TextOverlayItem.STYLE_EXTRA_BOLD.equals(style)
                || TextOverlayItem.STYLE_SEMI_BOLD.equals(style)
                || TextOverlayItem.STYLE_BOLD_ITALIC.equals(style);
    }

    public static float getExtraWeightStrokeRatio(String style) {
        if (TextOverlayItem.STYLE_EXTRA_BOLD.equals(style)) {
            return 0.048f;
        } else if (TextOverlayItem.STYLE_BOLD.equals(style) || TextOverlayItem.STYLE_BOLD_ITALIC.equals(style)) {
            return 0.025f;
        } else if (TextOverlayItem.STYLE_SEMI_BOLD.equals(style)) {
            return 0.015f;
        } else if (TextOverlayItem.STYLE_MEDIUM.equals(style)) {
            return 0.008f;
        }
        return 0f;
    }

    public static float getWeightAlphaFactor(String style) {
        if (TextOverlayItem.STYLE_THIN.equals(style)) {
            return 0.72f;
        } else if (TextOverlayItem.STYLE_LIGHT.equals(style)) {
            return 0.85f;
        }
        return 1.0f;
    }

    public static float getItalicSkewX(String style) {
        if (TextOverlayItem.STYLE_ITALIC.equals(style) || TextOverlayItem.STYLE_BOLD_ITALIC.equals(style)) {
            return -0.22f;
        }
        return 0f;
    }
}
