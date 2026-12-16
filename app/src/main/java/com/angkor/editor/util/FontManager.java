package com.angkor.editor.util;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.OpenableColumns;
import androidx.core.content.res.ResourcesCompat;
import com.example.R;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class FontManager {

    public static class FontEntry {
        public final String key;
        public final String displayName;
        public final String filePath;
        public final boolean isCustom;

        public FontEntry(String key, String displayName, String filePath, boolean isCustom) {
            this.key = key;
            this.displayName = displayName;
            this.filePath = filePath;
            this.isCustom = isCustom;
        }
    }

    public static List<FontEntry> getAllFonts(Context context) {
        List<FontEntry> list = new ArrayList<FontEntry>();
        list.add(new FontEntry("kantumruy", "Kantumruy Pro (ខ្មែរ)", "", false));
        list.add(new FontEntry("noto_khmer", "Noto Sans Khmer", "", false));
        list.add(new FontEntry("outfit", "Outfit Modern", "", false));
        list.add(new FontEntry("jakarta", "Plus Jakarta Sans", "", false));
        list.add(new FontEntry("bebas", "Bebas Neue", "", false));
        list.add(new FontEntry("pacifico", "Pacifico Script", "", false));
        list.add(new FontEntry("playfair", "Playfair Display", "", false));
        list.add(new FontEntry("mono", "JetBrains Mono", "", false));

        File dir = new File(context.getFilesDir(), "custom_fonts");
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (int i = 0; i < files.length; i++) {
                    File f = files[i];
                    if (f.isFile()) {
                        list.add(new FontEntry("custom_" + f.getName(), f.getName(), f.getAbsolutePath(), true));
                    }
                }
            }
        }
        return list;
    }

    public static Typeface resolveTypeface(Context context, String fontKey, String customPath, String styleName) {
        Typeface base = null;
        if (customPath != null && !customPath.isEmpty()) {
            File f = new File(customPath);
            if (f.exists()) {
                try {
                    base = Typeface.createFromFile(f);
                } catch (Exception ignored) {
                }
            }
        }
        if (base == null) {
            int resId = R.font.kantumruy_pro;
            if ("noto_khmer".equals(fontKey)) resId = R.font.noto_sans_khmer;
            else if ("outfit".equals(fontKey)) resId = R.font.outfit;
            else if ("jakarta".equals(fontKey)) resId = R.font.plus_jakarta_sans;
            else if ("bebas".equals(fontKey)) resId = R.font.bebas_neue;
            else if ("pacifico".equals(fontKey)) resId = R.font.pacifico;
            else if ("playfair".equals(fontKey)) resId = R.font.playfair_display;
            else if ("mono".equals(fontKey)) resId = R.font.jetbrains_mono;
            try {
                base = ResourcesCompat.getFont(context, resId);
            } catch (Exception ignored) {
                base = Typeface.DEFAULT;
            }
        }
        int style = Typeface.NORMAL;
        if ("BOLD".equals(styleName) || "SEMI_BOLD".equals(styleName) || "EXTRA_BOLD".equals(styleName)) {
            style = Typeface.BOLD;
        } else if ("ITALIC".equals(styleName)) {
            style = Typeface.ITALIC;
        }
        return Typeface.create(base, style);
    }

    public static FontEntry importFontUri(Context context, Uri uri) {
        String name = resolveFileName(context, uri);
        String lower = name.toLowerCase();
        if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
            name = name + ".ttf";
        }
        File dir = new File(context.getFilesDir(), "custom_fonts");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File outFile = new File(dir, name.replaceAll("[^A-Za-z0-9._-]", "_"));
        try {
            InputStream in = context.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            FileOutputStream out = new FileOutputStream(outFile);
            byte[] buf = new byte[4096];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.close();
            in.close();
            return new FontEntry("custom_" + outFile.getName(), outFile.getName(), outFile.getAbsolutePath(), true);
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean deleteCustomFont(String filePath) {
        if (filePath == null || filePath.isEmpty()) return false;
        File f = new File(filePath);
        return f.exists() && f.delete();
    }

    public static String resolveFileName(Context context, Uri uri) {
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String s = cursor.getString(idx);
                    if (s != null && !s.isEmpty()) return s;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        String seg = uri.getLastPathSegment();
        return seg != null ? seg : "font.ttf";
    }
}
