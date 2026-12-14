package com.lanzkila.kvideo.model

data class LocalFolder(
    val treeUri: String,
    val displayName: String,
    val addedAtMs: Long = 0L,
)

data class LocalVideo(
    val uri: String,
    val displayName: String,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val addedAtMs: Long = 0L,
    val lastPlayedAtMs: Long = 0L,
    val resumePositionMs: Long = 0L,
    val folderPath: String = "",
)

enum class LibraryFilter(
    val label: String,
) {
    ALL("Semua"),
    RECENT("Terbaru"),
    CONTINUE("Sambung tonton"),
    FOLDERS("Folder"),
}

enum class LibrarySort(
    val label: String,
) {
    NAME("Nama A–Z"),
    RECENT("Terakhir dimainkan"),
    SIZE("Saiz terbesar"),
    DURATION("Durasi terpanjang"),
}

enum class LibraryLayout {
    LIST,
    GRID,
}

fun filterLocalVideos(
    videos: List<LocalVideo>,
    query: String,
    filter: LibraryFilter = LibraryFilter.ALL,
): List<LocalVideo> {
    val normalizedQuery = query.trim()
    val matchingVideos = videos.filter { video ->
        normalizedQuery.isEmpty() ||
            video.displayName.contains(normalizedQuery, ignoreCase = true)
    }

    return when (filter) {
        LibraryFilter.ALL -> matchingVideos
        LibraryFilter.RECENT -> matchingVideos.filter { it.lastPlayedAtMs > 0L }
        LibraryFilter.CONTINUE -> matchingVideos.filter { video ->
            video.resumePositionMs >= MIN_RESUME_POSITION_MS &&
                (video.durationMs <= 0L ||
                    video.resumePositionMs < video.durationMs - COMPLETION_TOLERANCE_MS)
        }
        LibraryFilter.FOLDERS -> matchingVideos.filter { it.folderPath.isNotBlank() }
    }
}

fun sortLocalVideos(
    videos: List<LocalVideo>,
    sort: LibrarySort,
): List<LocalVideo> {
    return when (sort) {
        LibrarySort.NAME -> videos.sortedBy { it.displayName.lowercase() }
        LibrarySort.RECENT -> videos.sortedByDescending { it.lastPlayedAtMs }
        LibrarySort.SIZE -> videos.sortedByDescending { it.sizeBytes }
        LibrarySort.DURATION -> videos.sortedByDescending { it.durationMs }
    }
}

const val MIN_RESUME_POSITION_MS = 15_000L
private const val COMPLETION_TOLERANCE_MS = 10_000L
