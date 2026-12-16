package com.angkor.editor.util;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

import androidx.core.content.res.ResourcesCompat;

import com.angkor.editor.data.ProjectRepository;
import com.example.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

public class VideoUtils {

    public static String formatDuration(long ms) {
        long safeMs = Math.max(0L, ms);
        long totalSec = safeMs / 1000L;
        long minutes = totalSec / 60L;
        long seconds = totalSec % 60L;
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }

    public static String formatDurationPrecise(long ms) {
        long safeMs = Math.max(0L, ms);
        long totalSec = safeMs / 1000L;
        long minutes = totalSec / 60L;
        long seconds = totalSec % 60L;
        long tenths = (safeMs % 1000L) / 100L;
        return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths);
    }

    public static long queryMediaDurationMs(Context context, Uri uri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            String durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (durStr != null) {
                return Long.parseLong(durStr);
            }
        } catch (Exception ignored) {
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }
        return 5000L;
    }

    public static String queryDisplayName(Context context, Uri uri) {
        if (uri == null) {
            return "Media";
        }
        String result = null;
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = null;
            try {
                cursor = context.getContentResolver().query(uri, null, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        result = cursor.getString(idx);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
        }
        if (result == null) {
            result = uri.getLastPathSegment();
        }
        if (result == null || result.trim().isEmpty()) {
            return "Clip_" + (System.currentTimeMillis() % 10000);
        }
        return result;
    }

    public static Uri createTitleIntroClip(Context context, String titleText) {
        int width = 1280;
        int height = 720;
        Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setShader(new LinearGradient(
                0f, 0f, width, height,
                new int[]{0xFF08090D, 0xFF1A0B18, 0xFF0A1B36, 0xFF08090D},
                new float[]{0f, 0.35f, 0.72f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0f, 0f, width, height, bgPaint);

        Paint orbRed = new Paint(Paint.ANTI_ALIAS_FLAG);
        orbRed.setColor(0x33FF304F);
        canvas.drawCircle(width * 0.25f, height * 0.35f, 260f, orbRed);

        Paint orbBlue = new Paint(Paint.ANTI_ALIAS_FLAG);
        orbBlue.setColor(0x33287BFF);
        canvas.drawCircle(width * 0.75f, height * 0.65f, 280f, orbBlue);

        Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardPaint.setColor(0xAA141826);
        canvas.drawRoundRect(160f, 170f, width - 160f, height - 170f, 44f, 44f, cardPaint);

        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(3f);
        strokePaint.setColor(0x44FFFFFF);
        canvas.drawRoundRect(160f, 170f, width - 160f, height - 170f, 44f, 44f, strokePaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(78f);
        textPaint.setTypeface(resolveFont(context, "Outfit"));
        String safeTitle = (titleText == null || titleText.trim().isEmpty()) ? "ANGKOR STUDIO" : titleText.trim();
        canvas.drawText(safeTitle, width / 2f, height / 2f + 12f, textPaint);

        Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(0xB3FFFFFF);
        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setTextSize(30f);
        subPaint.setTypeface(resolveFont(context, "Jakarta"));
        canvas.drawText("ANGKOR EDITOR • CINEMA CUT", width / 2f, height / 2f + 78f, subPaint);

        File outDir = new File(context.getFilesDir(), "title_clips");
        if (!outDir.exists()) {
            outDir.mkdirs();
        }
        File outFile = new File(outDir, "title_" + System.currentTimeMillis() + ".png");
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(outFile);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            return Uri.fromFile(outFile);
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (fos != null) {
                    fos.close();
                }
            } catch (Exception ignored) {
            }
            bmp.recycle();
        }
    }

    public static Typeface resolveFont(Context context, String fontName) {
        return FontManager.resolveBaseTypeface(context, fontName);
    }

    public static Uri saveVideoToGallery(Context context, File sourceMp4, String displayName) {
        if (sourceMp4 == null || !sourceMp4.exists()) {
            return null;
        }
        String fileName = (displayName != null ? displayName : "Angkor_Export_" + System.currentTimeMillis()) + ".mp4";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Video.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            values.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Angkor Editor");
            values.put(MediaStore.Video.Media.IS_PENDING, 1);

            Uri itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
            if (itemUri == null) {
                return null;
            }
            InputStream in = null;
            OutputStream out = null;
            try {
                in = new FileInputStream(sourceMp4);
                out = resolver.openOutputStream(itemUri);
                if (out != null) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) > 0) {
                        out.write(buf, 0, len);
                    }
                    out.flush();
                }
                values.clear();
                values.put(MediaStore.Video.Media.IS_PENDING, 0);
                resolver.update(itemUri, values, null, null);
                return itemUri;
            } catch (Exception e) {
                return null;
            } finally {
                try {
                    if (in != null) in.close();
                    if (out != null) out.close();
                } catch (Exception ignored) {
                }
            }
        } else {
            File extDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES);
            if (extDir == null) {
                extDir = context.getFilesDir();
            }
            File dest = new File(extDir, fileName);
            copyFile(sourceMp4, dest);
            return Uri.fromFile(dest);
        }
    }

    public static Uri saveAudioToMusic(Context context, File sourceAudio, String displayName) {
        if (sourceAudio == null || !sourceAudio.exists()) {
            return null;
        }
        String fileName = (displayName != null ? displayName : "Angkor_Audio_" + System.currentTimeMillis()) + ".m4a";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4");
            values.put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/Angkor Editor");
            values.put(MediaStore.Audio.Media.IS_PENDING, 1);

            Uri itemUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
            if (itemUri == null) {
                return null;
            }
            InputStream in = null;
            OutputStream out = null;
            try {
                in = new FileInputStream(sourceAudio);
                out = resolver.openOutputStream(itemUri);
                if (out != null) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) > 0) {
                        out.write(buf, 0, len);
                    }
                    out.flush();
                }
                values.clear();
                values.put(MediaStore.Audio.Media.IS_PENDING, 0);
                resolver.update(itemUri, values, null, null);
                return itemUri;
            } catch (Exception e) {
                return null;
            } finally {
                try {
                    if (in != null) in.close();
                    if (out != null) out.close();
                } catch (Exception ignored) {
                }
            }
        } else {
            File extDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC);
            if (extDir == null) {
                extDir = context.getFilesDir();
            }
            File dest = new File(extDir, fileName);
            copyFile(sourceAudio, dest);
            return Uri.fromFile(dest);
        }
    }

    public static void copyFile(File src, File dst) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new FileInputStream(src);
            out = new FileOutputStream(dst);
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.flush();
        } catch (Exception ignored) {
        } finally {
            try {
                if (in != null) in.close();
                if (out != null) out.close();
            } catch (Exception ignored) {
            }
        }
    }

    public static long getFolderSizeBytes(File dir) {
        if (dir == null || !dir.exists()) {
            return 0L;
        }
        long size = 0L;
        File[] files = dir.listFiles();
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                if (files[i].isDirectory()) {
                    size += getFolderSizeBytes(files[i]);
                } else {
                    size += files[i].length();
                }
            }
        }
        return size;
    }

    public static void clearFolder(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        File[] files = dir.listFiles();
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                if (files[i].isDirectory()) {
                    clearFolder(files[i]);
                }
                files[i].delete();
            }
        }
    }

    public static void performHaptic(Context context) {
        if (!ProjectRepository.getInstance().isHapticsEnabled(context)) {
            return;
        }
        try {
            Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    v.vibrate(18L);
                }
            }
        } catch (Exception ignored) {
        }
    }
}
