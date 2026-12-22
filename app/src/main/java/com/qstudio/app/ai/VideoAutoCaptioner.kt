package com.qstudio.app.ai

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer

object VideoAutoCaptioner {

    suspend fun transcribeVideo(
        context: Context,
        videoUri: Uri,
        apiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        var tempAudio: File? = null
        try {
            tempAudio = extractAudioToM4a(context, videoUri)
                ?: return@withContext Result.failure(Exception("Video không có rãnh âm thanh"))
            Result.success(uploadToGroqWhisper(tempAudio, apiKey.trim()))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempAudio?.delete()
        }
    }

    private fun extractAudioToM4a(context: Context, videoUri: Uri): File? {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, videoUri, null)

        var audioIdx = -1
        var audioFmt: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) {
                audioIdx = i
                audioFmt = fmt
                break
            }
        }
        if (audioIdx == -1 || audioFmt == null) {
            extractor.release()
            return null
        }

        val outFile = File(context.cacheDir, "qstudio_cap_${System.currentTimeMillis()}.m4a")
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val muxIdx = muxer.addTrack(audioFmt)
        muxer.start()

        extractor.selectTrack(audioIdx)
        val buffer = ByteBuffer.allocate(256 * 1024)
        val info = MediaCodec.BufferInfo()

        while (true) {
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            info.offset = 0
            info.size = size
            info.presentationTimeUs = extractor.sampleTime
            info.flags = extractor.sampleFlags
            muxer.writeSampleData(muxIdx, buffer, info)
            extractor.advance()
        }

        muxer.stop()
        muxer.release()
        extractor.release()
        return outFile
    }

    private fun uploadToGroqWhisper(audioFile: File, apiKey: String): String {
        val boundary = "----QStudioBoundary${System.currentTimeMillis()}"
        val conn = (URL("https://api.groq.com/openai/v1/audio/transcriptions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }

        DataOutputStream(conn.outputStream).use { out ->
            out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"model\"\r\n\r\nwhisper-large-v3-turbo\r\n")
            out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"language\"\r\n\r\nvi\r\n")
            out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"audio.m4a\"\r\nContent-Type: audio/mp4\r\n\r\n")
            audioFile.inputStream().use { it.copyTo(out) }
            out.writeBytes("\r\n--$boundary--\r\n")
            out.flush()
        }

        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        conn.disconnect()

        if (code !in 200..299) throw Exception("Lỗi Groq ($code): ${body.take(120)}")
        val text = JSONObject(body).optString("text").trim()
        if (text.isEmpty()) throw Exception("Không phát hiện lời thoại trong video")
        return text
    }
}
