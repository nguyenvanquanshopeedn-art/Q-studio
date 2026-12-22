package com.qstudio.app.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceoverRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimestampMs: Long = 0L

    fun startRecording(): File {
        val dir = File(context.cacheDir, "voiceovers").apply { mkdirs() }
        val file = File(dir, "vo_${System.currentTimeMillis()}.m4a")
        outputFile = file

        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }

        recorder = mediaRecorder
        startTimestampMs = System.currentTimeMillis()
        return file
    }

    fun stopRecording(): Pair<File, Long>? {
        val file = outputFile ?: return null
        val durationMs = (System.currentTimeMillis() - startTimestampMs).coerceAtLeast(500L)
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            file to durationMs
        } catch (e: RuntimeException) {
            recorder?.release()
            recorder = null
            null
        }
    }
}
