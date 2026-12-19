package com.lanzkila.kvideo.model

const val LOCAL_MEDIA_STORE_TREE_URI = "kvideo://local-media-store/external"
const val LOCAL_MEDIA_STORE_ROOT = "On this device"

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
    val folderTreeUri: String = "",
)

data class LocalFolderEntry(
    val id: String,
    val treeUri: String,
    val folderPath: String,
    val displayName: String,
    val videoCount: Int,
    val isRoot: Boolean,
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

fun buildLocalFolderEntries(
    folders: List<LocalFolder>,
    videos: List<LocalVideo>,
): List<LocalFolderEntry> {
    val entries = LinkedHashMap<String, LocalFolderEntry>()

    val distinctFolders = folders.distinctBy(LocalFolder::treeUri)
    val duplicateNameCounts = distinctFolders.groupingBy(LocalFolder::displayName).eachCount()
    val duplicateNameIndexes = HashMap<String, Int>()

    distinctFolders.forEach { folder ->
        val sourceVideos = videos.filter { it.folderTreeUri == folder.treeUri }
        val rootPath = folder.displayName
        val duplicateNameIndex = (duplicateNameIndexes[rootPath] ?: 0) + 1
        duplicateNameIndexes[rootPath] = duplicateNameIndex
        val rootLabel = if ((duplicateNameCounts[rootPath] ?: 0) > 1) {
            "$rootPath ($duplicateNameIndex)"
        } else {
            rootPath
        }
        val rootId = "${folder.treeUri}::$rootPath"

        entries[rootId] = LocalFolderEntry(
            id = rootId,
            treeUri = folder.treeUri,
            folderPath = rootPath,
            displayName = rootLabel,
            videoCount = sourceVideos.count { video ->
                video.folderPath == rootPath || video.folderPath.startsWith("$rootPath/")
            },
            isRoot = true,
        )

        sourceVideos.map { it.folderPath }
            .filter(String::isNotBlank)
            .distinct()
            .forEach { path ->
                val segments = path.split('/').filter(String::isNotBlank)
                for (segmentCount in 1..segments.size) {
                    val folderPath = segments.take(segmentCount).joinToString("/")
                    if (folderPath == rootPath) continue

                    val id = "${folder.treeUri}::$folderPath"
                    entries.putIfAbsent(
                        id,
                        LocalFolderEntry(
                            id = id,
                            treeUri = folder.treeUri,
                            folderPath = folderPath,
                            displayName = if (rootLabel == rootPath) {
                                folderPath
                            } else {
                                "$rootLabel/${folderPath.removePrefix("$rootPath/")}"
                            },
                            videoCount = sourceVideos.count { video ->
                                video.folderPath == folderPath ||
                                    video.folderPath.startsWith("$folderPath/")
                            },
                            isRoot = false,
                        ),
                    )
                }
            }
    }

    return entries.values.sortedWith(
        compareBy<LocalFolderEntry> { it.displayName.lowercase() }
            .thenByDescending { it.isRoot },
    )
}

fun findVisibleLocalFolders(
    entries: List<LocalFolderEntry>,
    parent: LocalFolderEntry?,
): List<LocalFolderEntry> {
    if (parent == null) {
        return entries
            .filter(LocalFolderEntry::isRoot)
            .sortedBy { it.displayName.lowercase() }
    }

    val childPrefix = "${parent.folderPath}/"
    return entries
        .asSequence()
        .filter { entry ->
            entry.treeUri == parent.treeUri &&
                !entry.isRoot &&
                entry.folderPath.startsWith(childPrefix)
        }
        .filter { entry ->
            entry.folderPath
                .removePrefix(childPrefix)
                .isNotBlank() &&
                '/' !in entry.folderPath.removePrefix(childPrefix)
        }
        .sortedBy { it.displayName.substringAfterLast('/').lowercase() }
        .toList()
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
