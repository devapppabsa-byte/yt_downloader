package com.example.navigate_downloader.manager

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.example.navigate_downloader.model.DownloadItem
import com.example.navigate_downloader.model.DownloadStatus
import com.example.navigate_downloader.service.DownloadService
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object DownloadManager {

    private const val PREFS_NAME = "download_prefs"
    private const val KEY_HISTORY = "download_history"
    private const val KEY_FOLDER = "download_folder"

    private val _activeDownloads = MutableStateFlow<List<DownloadItem>>(emptyList())
    val activeDownloads: StateFlow<List<DownloadItem>> = _activeDownloads.asStateFlow()

    private val _history = MutableStateFlow<List<DownloadItem>>(emptyList())
    val history: StateFlow<List<DownloadItem>> = _history.asStateFlow()

    private lateinit var prefs: SharedPreferences
    private var applicationContext: Context? = null

    fun init(context: Context) {
        applicationContext = context.applicationContext
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _history.value = loadHistory()
    }

    fun getDownloadFolder(): String {
        val default = "${getDownloadsDir()}/NavigateDownloader"
        return prefs.getString(KEY_FOLDER, default) ?: default
    }

    fun setDownloadFolder(path: String) {
        prefs.edit().putString(KEY_FOLDER, path).apply()
    }

    fun startDownload(videoTitle: String, videoUrl: String, type: String) {
        val processId = java.util.UUID.randomUUID().toString()
        val item = DownloadItem(
            videoTitle = videoTitle,
            videoUrl = videoUrl,
            type = type,
            status = DownloadStatus.QUEUED,
            processId = processId
        )
        _activeDownloads.value = _activeDownloads.value + item

        val intent = Intent(applicationContext, DownloadService::class.java).apply {
            putExtra(DownloadService.EXTRA_ITEM_ID, item.id)
            putExtra(DownloadService.EXTRA_URL, videoUrl)
            putExtra(DownloadService.EXTRA_FILE_NAME, sanitize(videoTitle))
            putExtra(DownloadService.EXTRA_TYPE, type)
            putExtra(DownloadService.EXTRA_PROCESS_ID, processId)
            putExtra(DownloadService.EXTRA_OUTPUT_DIR, getDownloadFolder())
        }
        applicationContext?.startForegroundService(intent)
    }

    fun updateProgress(itemId: String, progress: Int) {
        _activeDownloads.value = _activeDownloads.value.map {
            if (it.id == itemId) it.copy(progress = progress, status = DownloadStatus.DOWNLOADING)
            else it
        }
    }

    fun markCompleted(itemId: String, filePath: String?) {
        val item = _activeDownloads.value.find { it.id == itemId } ?: return
        val completed = item.copy(
            status = DownloadStatus.COMPLETED,
            progress = 100,
            filePath = filePath
        )
        _activeDownloads.value = _activeDownloads.value.filter { it.id != itemId }
        _history.value = listOf(completed) + _history.value
        saveHistory()
    }

    fun markFailed(itemId: String, error: String) {
        val item = _activeDownloads.value.find { it.id == itemId } ?: return
        val failed = item.copy(status = DownloadStatus.FAILED, errorMessage = error)
        _activeDownloads.value = _activeDownloads.value.filter { it.id != itemId }
        _history.value = listOf(failed) + _history.value
        saveHistory()
    }

    fun cancelDownload(itemId: String) {
        val item = _activeDownloads.value.find { it.id == itemId } ?: return
        item.processId?.let { pid ->
            YoutubeDL.getInstance().destroyProcessById(pid)
        }
        val cancelled = item.copy(status = DownloadStatus.CANCELLED)
        _activeDownloads.value = _activeDownloads.value.filter { it.id != itemId }
        _history.value = listOf(cancelled) + _history.value
        saveHistory()
    }

    fun removeFromHistory(itemId: String) {
        _history.value = _history.value.filter { it.id != itemId }
        saveHistory()
    }

    fun clearHistory() {
        _history.value = emptyList()
        saveHistory()
    }

    private fun sanitize(name: String): String {
        return name.replace(Regex("[/\\\\:*?\"<>|]"), "_").take(100)
    }

    private fun getDownloadsDir(): String {
        return android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_DOWNLOADS
        ).absolutePath
    }

    private fun saveHistory() {
        val arr = JSONArray()
        for (item in _history.value) {
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("videoTitle", item.videoTitle)
                put("videoUrl", item.videoUrl)
                put("type", item.type)
                put("status", item.status.name)
                put("progress", item.progress)
                put("filePath", item.filePath ?: "")
                put("timestamp", item.timestamp)
                put("fileSize", item.fileSize ?: "")
                put("errorMessage", item.errorMessage ?: "")
            })
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun loadHistory(): List<DownloadItem> {
        val json = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        val arr = JSONArray(json)
        val list = mutableListOf<DownloadItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(DownloadItem(
                id = obj.getString("id"),
                videoTitle = obj.getString("videoTitle"),
                videoUrl = obj.getString("videoUrl"),
                type = obj.getString("type"),
                status = DownloadStatus.valueOf(obj.getString("status")),
                progress = obj.getInt("progress"),
                filePath = obj.optString("filePath", "").ifEmpty { null },
                timestamp = obj.getLong("timestamp"),
                fileSize = obj.optString("fileSize", "").ifEmpty { null },
                errorMessage = obj.optString("errorMessage", "").ifEmpty { null }
            ))
        }
        return list
    }
}
