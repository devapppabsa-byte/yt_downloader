package com.example.navigate_downloader.model

enum class DownloadStatus {
    QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED
}

data class DownloadItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val videoTitle: String,
    val videoUrl: String,
    val type: String,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Int = 0,
    val filePath: String? = null,
    val processId: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val fileSize: String? = null,
    val errorMessage: String? = null
)
