package com.example.util

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.VideoClipItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaMetadataHelper {

    suspend fun inspectVideoClip(context: Context, uri: Uri): VideoClipItem = withContext(Dispatchers.IO) {
        val name = resolveDisplayName(context, uri)
        val duration = readDurationMs(context, uri).coerceAtLeast(1000L)
        VideoClipItem(
            uriString = uri.toString(),
            displayName = name,
            durationMs = duration,
            trimStartMs = 0L,
            trimEndMs = duration
        )
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    return cursor.getString(idx) ?: "Clip"
                }
            }
        }
        return uri.lastPathSegment ?: "Clip"
    }

    fun importFontFile(context: Context, uri: Uri): Pair<String, String>? {
        val rawName = resolveDisplayName(context, uri)
        val cleanName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = File(context.filesDir, "custom_fonts").apply { if (!exists()) mkdirs() }
        val target = File(dir, "${System.currentTimeMillis()}_$cleanName")
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            if (target.exists() && target.length() > 0L) {
                rawName.substringBeforeLast('.') to target.absolutePath
            } else {
                null
            }
        }.getOrNull()
    }

    private fun readDurationMs(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L
        } catch (_: Exception) {
            5000L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
