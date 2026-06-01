package com.example.navigate_downloader

import android.app.Application
import android.content.Context
import android.util.Log
import com.example.navigate_downloader.manager.DownloadManager
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DownloaderApp : Application() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        DownloadManager.init(this)
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    YoutubeDL.getInstance().init(this@DownloaderApp)
                    FFmpeg.getInstance().init(this@DownloaderApp)
                }
                val ver = YoutubeDL.getInstance().version(this@DownloaderApp)
                if (ver == null) {
                    saveVersion(this@DownloaderApp, "2026.05.25.232152")
                }
                Log.i("yt-dlp", "Init OK, versión: ${YoutubeDL.getInstance().version(this@DownloaderApp)}")
            } catch (e: Exception) {
                Log.e("yt-dlp", "Init failed: ${e.message}")
            }
        }
    }

    companion object {
        fun saveVersion(context: Context, version: String) {
            val prefs = context.getSharedPreferences("youtubedl-android", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("dlpVersion", version)
                .putString("dlpVersionName", version)
                .apply()
        }
    }
}
