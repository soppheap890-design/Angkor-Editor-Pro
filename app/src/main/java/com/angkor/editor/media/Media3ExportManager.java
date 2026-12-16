package com.angkor.editor.media;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.MediaStore;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import androidx.annotation.OptIn;
import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.effect.Contrast;
import androidx.media3.effect.HslAdjustment;
import androidx.media3.effect.OverlayEffect;
import androidx.media3.effect.Presentation;
import androidx.media3.effect.RgbFilter;
import androidx.media3.effect.ScaleAndRotateTransformation;
import androidx.media3.effect.TextOverlay;
import androidx.media3.effect.TextureOverlay;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.EditedMediaItemSequence;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.model.VideoClipItem;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Media3ExportManager {

    public interface ExportCallback {
        void onProgress(int percent);
        void onSuccess(String displayName);
        void onError(String message);
    }

    private Transformer activeTransformer;
    private volatile boolean cancelled = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    public static long getAvailableStorageMb(Context context) {
        try {
            StatFs stat = new StatFs(context.getFilesDir().getAbsolutePath());
            return (stat.getAvailableBlocksLong() * stat.getBlockSizeLong()) / (1024L * 1024L);
        } catch (Exception e) {
            return 1024L;
        }
    }

    @OptIn(markerClass = UnstableApi.class)
    public void exportProject(
            final Context context,
            final EditorProject project,
            final int targetHeight,
            final String videoMimeType,
            final int targetBitrateBps,
            final ExportCallback callback
    ) {
        if (project.clips.isEmpty()) {
            callback.onError("No video clips to export");
            return;
        }
        cancelled = false;
        File cacheDir = new File(context.getCacheDir(), "exports");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
        final boolean audioOnly = project.extractAudioOnly;
        final String ext = audioOnly ? "m4a" : "mp4";
        final File tempOut = new File(cacheDir, "angkor_" + System.currentTimeMillis() + "." + ext);

        List<Effect> globalVideoEffects = buildVideoEffects(project, targetHeight);
        List<EditedMediaItem> editedVideoItems = new ArrayList<EditedMediaItem>();

        for (int i = 0; i < project.clips.size(); i++) {
            VideoClipItem clip = project.clips.get(i);
            MediaItem mediaItem = new MediaItem.Builder()
                    .setUri(Uri.parse(clip.uriString))
                    .setClippingConfiguration(
                            new MediaItem.ClippingConfiguration.Builder()
                                    .setStartPositionMs(clip.trimStartMs)
                                    .setEndPositionMs(Math.max(clip.trimStartMs + 300L, clip.trimEndMs))
                                    .build()
                    )
                    .build();

            List<Effect> clipEffects = new ArrayList<Effect>();
            if (clip.rotationDegrees != 0 || clip.flipHorizontal || clip.flipVertical) {
                ScaleAndRotateTransformation.Builder sr = new ScaleAndRotateTransformation.Builder();
                if (clip.rotationDegrees != 0) {
                    sr.setRotationDegrees((float) clip.rotationDegrees);
                }
                if (clip.flipHorizontal || clip.flipVertical) {
                    sr.setScale(clip.flipHorizontal ? -1f : 1f, clip.flipVertical ? -1f : 1f);
                }
                clipEffects.add(sr.build());
            }
            clipEffects.addAll(globalVideoEffects);

            EditedMediaItem edited = new EditedMediaItem.Builder(mediaItem)
                    .setRemoveAudio(clip.muted || project.videoVolume <= 0.01f)
                    .setRemoveVideo(audioOnly)
                    .setEffects(new Effects(new ArrayList<androidx.media3.common.audio.AudioProcessor>(), clipEffects))
                    .build();
            editedVideoItems.add(edited);
        }

        List<EditedMediaItemSequence> sequences = new ArrayList<EditedMediaItemSequence>();
        sequences.add(new EditedMediaItemSequence.Builder(editedVideoItems).build());

        if (project.bgmUriString != null && !project.bgmUriString.isEmpty()) {
            EditedMediaItem bgmItem = new EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(project.bgmUriString)))
                    .setRemoveVideo(true)
                    .build();
            List<EditedMediaItem> bgmList = new ArrayList<EditedMediaItem>();
            bgmList.add(bgmItem);
            sequences.add(new EditedMediaItemSequence.Builder(bgmList).build());
        }

        Composition composition = new Composition.Builder(sequences).build();
        Transformer.Builder builder = new Transformer.Builder(context);
        if (!audioOnly && videoMimeType != null) {
            builder.setVideoMimeType(videoMimeType);
            if (targetBitrateBps > 0) {
                androidx.media3.transformer.VideoEncoderSettings videoSettings =
                        new androidx.media3.transformer.VideoEncoderSettings.Builder()
                                .setBitrate(targetBitrateBps)
                                .build();
                androidx.media3.transformer.DefaultEncoderFactory encoderFactory =
                        new androidx.media3.transformer.DefaultEncoderFactory.Builder(context)
                                .setRequestedVideoEncoderSettings(videoSettings)
                                .build();
                builder.setEncoderFactory(encoderFactory);
            }
        }

        final ProgressHolder holder = new ProgressHolder();
        final Runnable[] poller = new Runnable[1];

        activeTransformer = builder.addListener(new Transformer.Listener() {
            @Override
            public void onCompleted(Composition comp, ExportResult result) {
                if (poller[0] != null) {
                    mainHandler.removeCallbacks(poller[0]);
                }
                ioExecutor.execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            final String savedName = copyToMediaStore(context, tempOut, audioOnly);
                            tempOut.delete();
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    callback.onProgress(100);
                                    callback.onSuccess(savedName);
                                }
                            });
                        } catch (final Exception e) {
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    callback.onError(e.getMessage() != null ? e.getMessage() : "MediaStore save error");
                                }
                            });
                        }
                    }
                });
            }

            @Override
            public void onError(Composition comp, ExportResult result, final ExportException ex) {
                if (poller[0] != null) {
                    mainHandler.removeCallbacks(poller[0]);
                }
                tempOut.delete();
                if (!cancelled) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError(ex.getMessage() != null ? ex.getMessage() : "Export error");
                        }
                    });
                }
            }
        }).build();

        poller[0] = new Runnable() {
            @Override
            public void run() {
                if (cancelled || activeTransformer == null) return;
                int state = activeTransformer.getProgress(holder);
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    callback.onProgress(Math.max(0, Math.min(99, holder.progress)));
                }
                mainHandler.postDelayed(this, 250L);
            }
        };

        activeTransformer.start(composition, tempOut.getAbsolutePath());
        mainHandler.post(poller[0]);
    }

    @OptIn(markerClass = UnstableApi.class)
    public void cancel() {
        cancelled = true;
        if (activeTransformer != null) {
            try {
                activeTransformer.cancel();
            } catch (Exception ignored) {
            }
            activeTransformer = null;
        }
    }

    @OptIn(markerClass = UnstableApi.class)
    private List<Effect> buildVideoEffects(EditorProject project, int targetHeight) {
        List<Effect> list = new ArrayList<Effect>();
        if ("VIVID".equals(project.filterPreset)) {
            list.add(new HslAdjustment.Builder().adjustSaturation(28f).adjustLightness(4f).build());
        } else if ("NOIR".equals(project.filterPreset)) {
            list.add(RgbFilter.createGrayscaleFilter());
        } else if ("WARM".equals(project.filterPreset)) {
            list.add(new HslAdjustment.Builder().adjustHue(-12f).adjustSaturation(16f).build());
        } else if ("NEON".equals(project.filterPreset)) {
            list.add(new HslAdjustment.Builder().adjustHue(18f).adjustSaturation(35f).build());
        } else if ("COOL".equals(project.filterPreset)) {
            list.add(new HslAdjustment.Builder().adjustHue(10f).adjustSaturation(-10f).build());
        }

        if (Math.abs(project.contrast - 1.0f) > 0.02f) {
            list.add(new Contrast(Math.max(-0.8f, Math.min(0.8f, project.contrast - 1.0f))));
        }
        if (Math.abs(project.brightness) > 0.02f || Math.abs(project.saturation - 1.0f) > 0.02f) {
            list.add(new HslAdjustment.Builder()
                    .adjustLightness(Math.max(-45f, Math.min(45f, project.brightness * 60f)))
                    .adjustSaturation(Math.max(-80f, Math.min(80f, (project.saturation - 1.0f) * 60f)))
                    .build());
        }

        if (!project.textLayers.isEmpty()) {
            List<TextureOverlay> overlays = new ArrayList<TextureOverlay>();
            for (int i = 0; i < project.textLayers.size(); i++) {
                TextLayerItem t = project.textLayers.get(i);
                if (t.text == null || t.text.trim().isEmpty()) continue;
                SpannableString span = new SpannableString(t.text);
                span.setSpan(new ForegroundColorSpan(t.textColor), 0, span.length(), 0);
                overlays.add(TextOverlay.createStaticTextOverlay(span));
            }
            if (!overlays.isEmpty()) {
                list.add(new OverlayEffect(overlays));
            }
        }

        list.add(Presentation.createForHeight(targetHeight));
        return list;
    }

    private String copyToMediaStore(Context context, File src, boolean audioOnly) throws Exception {
        String name = "Angkor_" + System.currentTimeMillis() + "." + (audioOnly ? "m4a" : "mp4");
        Uri collection;
        if (audioOnly) {
            collection = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        } else {
            collection = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    : MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        }

        ContentValues values = new ContentValues();
        if (audioOnly) {
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/AngkorEditor");
                values.put(MediaStore.Audio.Media.IS_PENDING, 1);
            }
        } else {
            values.put(MediaStore.Video.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/AngkorEditor");
                values.put(MediaStore.Video.Media.IS_PENDING, 1);
            }
        }

        Uri outUri = context.getContentResolver().insert(collection, values);
        if (outUri == null) throw new IllegalStateException("MediaStore insert failed");
        OutputStream os = context.getContentResolver().openOutputStream(outUri);
        if (os == null) throw new IllegalStateException("Failed to open MediaStore stream");
        FileInputStream fis = new FileInputStream(src);
        byte[] buf = new byte[8192];
        int len;
        while ((len = fis.read(buf)) > 0) {
            os.write(buf, 0, len);
        }
        fis.close();
        os.close();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues done = new ContentValues();
            done.put(audioOnly ? MediaStore.Audio.Media.IS_PENDING : MediaStore.Video.Media.IS_PENDING, 0);
            context.getContentResolver().update(outUri, done, null, null);
        }
        return name;
    }
}
