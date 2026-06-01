package com.example.navigate_downloader.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.navigate_downloader.MainActivity
import com.example.navigate_downloader.R
import com.example.navigate_downloader.manager.DownloadManager
import com.example.navigate_downloader.utils.DownloadHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class DownloadService : Service() {

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    companion object {
        const val CHANNEL_ID = "download_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_FILE_NAME = "extra_file_name"
        const val EXTRA_TYPE = "extra_type"
        const val EXTRA_PROCESS_ID = "extra_process_id"
        const val EXTRA_OUTPUT_DIR = "extra_output_dir"
        const val TYPE_VIDEO = "video"
        const val TYPE_AUDIO = "audio"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val itemId = intent?.getStringExtra(EXTRA_ITEM_ID) ?: return START_NOT_STICKY
        val url = intent.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
        val fileName = intent.getStringExtra(EXTRA_FILE_NAME) ?: "download"
        val type = intent.getStringExtra(EXTRA_TYPE) ?: TYPE_VIDEO
        val processId = intent.getStringExtra(EXTRA_PROCESS_ID) ?: return START_NOT_STICKY
        val outputDir = intent.getStringExtra(EXTRA_OUTPUT_DIR)
            ?: "${getExternalFilesDir(null)?.absolutePath ?: "/sdcard/Download"}/NavigateDownloader"

        startForeground(NOTIFICATION_ID, createNotification(0, "Iniciando descarga..."))

        scope.launch {
            try {
                DownloadManager.updateProgress(itemId, 0)

                when (type) {
                    TYPE_AUDIO -> DownloadHelper.downloadAudio(
                        this@DownloadService, url, fileName, outputDir, processId
                    ) { progress ->
                        DownloadManager.updateProgress(itemId, progress)
                        updateNotification(progress, "Descargando audio...")
                    }
                    else -> DownloadHelper.downloadVideo(
                        this@DownloadService, url, fileName, outputDir, processId
                    ) { progress ->
                        DownloadManager.updateProgress(itemId, progress)
                        updateNotification(progress, "Descargando video...")
                    }
                }

                val ext = if (type == TYPE_AUDIO) "mp3" else "mp4"
                val filePath = "$outputDir/$fileName.$ext"
                DownloadManager.markCompleted(itemId, filePath)
                updateNotification(100, "Descarga completada")
                Thread.sleep(1500)
                stopSelf()
            } catch (e: Exception) {
                val msg = e.message ?: "Error desconocido"
                if (msg.contains("cancel", ignoreCase = true) ||
                    msg.contains("destroy", ignoreCase = true)
                ) {
                    DownloadManager.cancelDownload(itemId)
                    updateNotification(0, "Cancelada")
                } else {
                    DownloadManager.markFailed(itemId, msg)
                    updateNotification(0, "Error: ${msg.take(80)}")
                }
                Thread.sleep(2000)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun updateNotification(progress: Int, status: String) {
        val notification = createNotification(progress, status)
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotification(progress: Int, status: String): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Navigate Downloader")
            .setContentText(status)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentIntent(pendingIntent)
            .setOngoing(progress < 100)
            .apply {
                if (progress > 0) {
                    setProgress(100, progress, false)
                } else {
                    setProgress(0, 0, true)
                }
            }
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Descargas",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
