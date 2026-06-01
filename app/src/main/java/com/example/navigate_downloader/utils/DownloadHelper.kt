package com.example.navigate_downloader.utils

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object DownloadHelper {

    suspend fun ensureInitialized(context: Context) = withContext(Dispatchers.IO) {
        try {
            YoutubeDL.getInstance().init(context)
        } catch (e: Exception) {
            throw RuntimeException("Error inicializando yt-dlp: ${e.message}", e)
        }
    }

    suspend fun downloadVideo(
        context: Context,
        url: String,
        fileName: String,
        outputDir: String,
        processId: String,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        YoutubeDL.getInstance().init(context)

        val dir = File(outputDir)
        if (!dir.exists()) dir.mkdirs()

        val safeName = fileName.replace(Regex("[/\\\\:*?\"<>|]"), "_").take(80)
        val outputFile = File(dir, "$safeName.mp4")

        val request = YoutubeDLRequest(listOf(
            "-f", "bestvideo+bestaudio",
            "--merge-output-format", "mp4",
            "--no-part",
            "-o", outputFile.absolutePath,
            url
        ))

        YoutubeDL.getInstance().execute(request, processId) { progress, _, _ ->
            val pct = ((progress ?: 0f) * 100).toInt().coerceIn(0, 100)
            onProgress(pct)
        }

        outputFile
    }

    suspend fun downloadAudio(
        context: Context,
        url: String,
        fileName: String,
        outputDir: String,
        processId: String,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        YoutubeDL.getInstance().init(context)

        val dir = File(outputDir)
        if (!dir.exists()) dir.mkdirs()

        val safeName = fileName.replace(Regex("[/\\\\:*?\"<>|]"), "_").take(80)
        val outputFile = File(dir, "$safeName.mp3")

        val request = YoutubeDLRequest(listOf(
            "-f", "bestaudio",
            "-x",
            "--audio-format", "mp3",
            "--audio-quality", "0",
            "--no-part",
            "-o", outputFile.absolutePath,
            url
        ))

        YoutubeDL.getInstance().execute(request, processId) { progress, _, _ ->
            val pct = ((progress ?: 0f) * 100).toInt().coerceIn(0, 100)
            onProgress(pct)
        }

        outputFile
    }
}
