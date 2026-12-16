package com.example.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceoverRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun startRecording(): File {
        stopRecording()
        val dir = File(context.filesDir, "voiceovers").apply { if (!exists()) mkdirs() }
        val target = File(dir, "voice_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(target.absolutePath)
            prepare()
            start()
        }
        recorder = rec
        outputFile = target
        return target
    }

    fun stopRecording(): String? {
        val path = outputFile?.absolutePath
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        outputFile = null
        return path?.takeIf { File(it).exists() && File(it).length() > 0L }
    }

    fun release() {
        runCatching { recorder?.release() }
        recorder = null
    }
}
