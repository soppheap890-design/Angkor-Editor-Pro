package com.angkor.editor.util;

import android.content.Context;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.OpenableColumns;
import com.angkor.editor.model.VideoClipItem;

public class MediaInfoHelper {

    public static VideoClipItem inspectVideo(Context context, Uri uri) {
        String name = resolveName(context, uri);
        long dur = readDuration(context, uri);
        return new VideoClipItem(uri.toString(), name, dur);
    }

    public static String resolveName(Context context, Uri uri) {
        Cursor c = null;
        try {
            c = context.getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String s = c.getString(idx);
                    if (s != null && !s.isEmpty()) return s;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        String last = uri.getLastPathSegment();
        return last != null ? last : "Clip";
    }

    private static long readDuration(Context context, Uri uri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            String val = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (val != null) {
                return Math.max(1000L, Long.parseLong(val));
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

    public static String formatTime(long ms) {
        long sec = Math.max(0L, ms / 1000L);
        long m = sec / 60L;
        long s = sec % 60L;
        return String.format(java.util.Locale.US, "%02d:%02d", m, s);
    }
}
