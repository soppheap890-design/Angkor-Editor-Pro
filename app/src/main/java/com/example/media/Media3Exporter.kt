package com.example.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.model.ColorFilterPreset
import com.example.model.EditorProject
import com.example.model.ExportSettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object Media3Exporter {

    @OptIn(UnstableApi::class)
    suspend fun exportToGallery(
        context: Context,
        project: EditorProject,
        settings: ExportSettingsState,
        onProgress: (Int) -> Unit
    ): String {
        require(project.clips.isNotEmpty()) { "No clips to export" }

        val cacheDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val ext = if (project.audioConfig.extractAudioOnly) "m4a" else "mp4"
        val tempOut = File(cacheDir, "angkor_${System.currentTimeMillis()}.$ext")

        val videoEffects = buildList<Effect> {
            when (project.filterPreset) {
                ColorFilterPreset.NORMAL -> Unit
                ColorFilterPreset.VIVID -> add(
                    HslAdjustment.Builder().adjustSaturation(28f).adjustLightness(4f).build()
                )
                ColorFilterPreset.NOIR -> add(RgbFilter.createGrayscaleFilter())
                ColorFilterPreset.WARM_ANGKOR -> add(
                    HslAdjustment.Builder().adjustHue(-12f).adjustSaturation(16f).build()
                )
                ColorFilterPreset.CYBER_NEON -> add(
                    HslAdjustment.Builder().adjustHue(18f).adjustSaturation(35f).build()
                )
                ColorFilterPreset.CINEMA_COOL -> add(
                    HslAdjustment.Builder().adjustHue(10f).adjustSaturation(-10f).build()
                )
            }
            val c = project.colorAdjustments
            if (c.contrast != 1f) {
                add(Contrast((c.contrast - 1f).coerceIn(-0.8f, 0.8f)))
            }
            if (c.brightness != 0f || c.saturation != 1f) {
                add(
                    HslAdjustment.Builder()
                        .adjustLightness((c.brightness * 60f).coerceIn(-45f, 45f))
                        .adjustSaturation(((c.saturation - 1f) * 60f).coerceIn(-80f, 80f))
                        .build()
                )
            }
            add(Presentation.createForHeight(settings.resolution.height))
        }

        val editedVideoItems = project.clips.map { clip ->
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 300L))
                        .build()
                )
                .build()

            val clipEffects = buildList<Effect> {
                if (clip.rotationDegrees != 0) {
                    add(
                        ScaleAndRotateTransformation.Builder()
                            .setRotationDegrees(clip.rotationDegrees.toFloat())
                            .build()
                    )
                }
                addAll(videoEffects)
            }

            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(clip.muted || project.audioConfig.videoVolume <= 0.01f)
                .setRemoveVideo(project.audioConfig.extractAudioOnly)
                .setEffects(Effects(emptyList(), clipEffects))
                .build()
        }

        val sequences = mutableListOf(
            EditedMediaItemSequence.Builder(editedVideoItems).build()
        )

        val bgmUri = project.audioConfig.bgmUriString
        if (!bgmUri.isNullOrBlank()) {
            val bgmItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(bgmUri)))
                .setRemoveVideo(true)
                .build()
            sequences.add(EditedMediaItemSequence.Builder(listOf(bgmItem)).build())
        }

        val composition = Composition.Builder(sequences).build()

        withContext(Dispatchers.Main) {
            runTransformer(
                context = context,
                composition = composition,
                outputPath = tempOut.absolutePath,
                mimeType = if (project.audioConfig.extractAudioOnly) null else settings.codec.mimeType,
                onProgress = onProgress
            )
        }

        val savedName = saveToMediaStore(
            context = context,
            sourceFile = tempOut,
            isAudioOnly = project.audioConfig.extractAudioOnly
        )
        runCatching { tempOut.delete() }
        return savedName
    }

    @OptIn(UnstableApi::class)
    private suspend fun runTransformer(
        context: Context,
        composition: Composition,
        outputPath: String,
        mimeType: String?,
        onProgress: (Int) -> Unit
    ) = suspendCancellableCoroutine { cont ->
        val builder = Transformer.Builder(context)
        if (mimeType != null) {
            builder.setVideoMimeType(mimeType)
        }
        var polling = true
        val transformer = builder.addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                polling = false
                onProgress(100)
                if (cont.isActive) cont.resume(Unit)
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                polling = false
                if (cont.isActive) cont.resumeWithException(exportException)
            }
        }).build()

        transformer.start(composition, outputPath)

        val holder = ProgressHolder()
        val mainHandler = android.os.Handler(Looper.getMainLooper())
        val progressRunnable = object : Runnable {
            override fun run() {
                if (!polling || !cont.isActive) return
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress.coerceIn(0, 99))
                }
                mainHandler.postDelayed(this, 200L)
            }
        }
        mainHandler.post(progressRunnable)

        cont.invokeOnCancellation {
            polling = false
            mainHandler.removeCallbacks(progressRunnable)
            transformer.cancel()
        }
    }

    private suspend fun saveToMediaStore(
        context: Context,
        sourceFile: File,
        isAudioOnly: Boolean
    ): String = withContext(Dispatchers.IO) {
        val displayName = "Angkor_${System.currentTimeMillis()}.${if (isAudioOnly) "m4a" else "mp4"}"
        val resolver = context.contentResolver
        val collection = if (isAudioOnly) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
        }

        val values = ContentValues().apply {
            if (isAudioOnly) {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/AngkorEditor")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            } else {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AngkorEditor")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
        }

        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("Unable to create MediaStore output entry")

        resolver.openOutputStream(uri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
        } ?: throw IllegalStateException("Unable to open MediaStore output stream")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply {
                put(
                    if (isAudioOnly) MediaStore.Audio.Media.IS_PENDING else MediaStore.Video.Media.IS_PENDING,
                    0
                )
            }
            resolver.update(uri, done, null, null)
        }
        displayName
    }
}
