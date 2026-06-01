package com.example.navigate_downloader.model

data class YouTubeVideo(
    val videoId: String,
    val title: String,
    val channel: String,
    val duration: String,
    val thumbnailUrl: String
) {
    val videoUrl: String get() = "https://www.youtube.com/watch?v=$videoId"
}
