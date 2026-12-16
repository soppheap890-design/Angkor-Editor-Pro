package com.angkor.editor.media;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;
import java.io.File;

public class VoiceRecorderManager {

    private final Context context;
    private MediaRecorder recorder;
    private File currentFile;

    public VoiceRecorderManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public File startRecording() throws Exception {
        stopRecording();
        File dir = new File(context.getFilesDir(), "voiceovers");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File out = new File(dir, "voice_" + System.currentTimeMillis() + ".m4a");
        MediaRecorder mr;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            mr = new MediaRecorder(context);
        } else {
            mr = new MediaRecorder();
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC);
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        mr.setAudioEncodingBitRate(128000);
        mr.setAudioSamplingRate(44100);
        mr.setOutputFile(out.getAbsolutePath());
        mr.prepare();
        mr.start();
        this.recorder = mr;
        this.currentFile = out;
        return out;
    }

    public String stopRecording() {
        String path = currentFile != null ? currentFile.getAbsolutePath() : null;
        if (recorder != null) {
            try {
                recorder.stop();
            } catch (Exception ignored) {
            }
            try {
                recorder.release();
            } catch (Exception ignored) {
            }
            recorder = null;
        }
        currentFile = null;
        if (path != null && new File(path).exists() && new File(path).length() > 0L) {
            return path;
        }
        return null;
    }

    public void release() {
        if (recorder != null) {
            try {
                recorder.release();
            } catch (Exception ignored) {
            }
            recorder = null;
        }
    }
}
