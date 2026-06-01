package com.example.navigate_downloader.utils

import com.example.navigate_downloader.model.YouTubeVideo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URLEncoder

object YouTubeSearchHelper {

    suspend fun search(query: String): List<YouTubeVideo> {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.youtube.com/results?search_query=$encodedQuery"

        val doc: Document = Jsoup.connect(url)
            .userAgent(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/120.0.0.0 Safari/537.36"
            )
            .get()

        val html = doc.html()
        val videos = mutableListOf<YouTubeVideo>()

        val initialDataRegex = """var ytInitialData\s*=\s*(\{.*?\});</script>""".toRegex()
        val match = initialDataRegex.find(html)

        if (match != null) {
            val jsonStr = match.groupValues[1]
            videos.addAll(parseSearchResults(jsonStr))
        }

        return videos
    }

    private fun parseSearchResults(jsonStr: String): List<YouTubeVideo> {
        val videos = mutableListOf<YouTubeVideo>()

        try {
            val videoRendererRegex =
                """videoRenderer":\{"videoId":"([^"]+)".*?"title":.*?"text":"([^"]+)".*?"shortBylineText":.*?"text":"([^"]+)".*?"lengthText":.*?"text":"([^"]+)".*?\{.*?thumbnail""".toRegex(
                    setOf(RegexOption.DOT_MATCHES_ALL)
                )

            val matches = videoRendererRegex.findAll(jsonStr)

            for (match in matches) {
                val videoId = match.groupValues[1]
                val title = match.groupValues[2]
                val channel = match.groupValues[3]
                val duration = match.groupValues[4]
                val thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

                videos.add(
                    YouTubeVideo(
                        videoId = videoId,
                        title = title,
                        channel = channel,
                        duration = duration,
                        thumbnailUrl = thumbnailUrl
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return videos
    }
}
