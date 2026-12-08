package com.lanzkila.kvideo.model

data class LocalVideo(
    val uri: String,
    val displayName: String,
)

fun filterLocalVideos(
    videos: List<LocalVideo>,
    query: String,
): List<LocalVideo> {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isEmpty()) {
        return videos
    }

    return videos.filter { video ->
        video.displayName.contains(normalizedQuery, ignoreCase = true)
    }
}
