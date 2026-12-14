package com.lanzkila.kvideo.data.local

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.lanzkila.kvideo.model.LocalFolder
import com.lanzkila.kvideo.model.LocalVideo
import java.util.ArrayDeque
import java.util.Locale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

data class FolderScanProgress(
    val directoriesVisited: Int = 0,
    val videosFound: Int = 0,
    val inaccessibleDirectories: Int = 0,
)

data class FolderScanResult(
    val folder: LocalFolder,
    val videos: List<LocalVideo>,
    val wasTruncated: Boolean,
    val inaccessibleDirectories: Int,
)

class LocalFolderScanner(
    context: Context,
    private val videoInspector: LocalVideoInspector,
) {
    private val applicationContext = context.applicationContext

    suspend fun scan(
        treeUri: Uri,
        onProgress: suspend (FolderScanProgress) -> Unit = {},
    ): FolderScanResult {
        val coroutineContext = currentCoroutineContext()
        coroutineContext.ensureActive()

        val root = DocumentFile.fromTreeUri(applicationContext, treeUri)
            ?: throw IllegalArgumentException("Folder provider returned an invalid tree.")

        val rootName = root.name?.trim()?.takeIf(String::isNotEmpty) ?: "Folder"
        val folder = LocalFolder(
            treeUri = treeUri.toString(),
            displayName = rootName,
            addedAtMs = System.currentTimeMillis(),
        )

        val discoveredVideos = LinkedHashMap<String, LocalVideo>()
        val pendingDirectories = ArrayDeque<PendingDirectory>()
        val visitedDirectories = HashSet<String>()
        pendingDirectories.addLast(PendingDirectory(root, rootName, 0))
        visitedDirectories.add(root.uri.toString())

        var visitedDirectoryCount = 0
        var inaccessibleDirectoryCount = 0
        var wasTruncated = false
        var lastReportedVideoCount = 0

        onProgress(FolderScanProgress())

        while (pendingDirectories.isNotEmpty()) {
            coroutineContext.ensureActive()
            if (visitedDirectoryCount >= MAX_DIRECTORIES ||
                discoveredVideos.size >= MAX_VIDEOS
            ) {
                wasTruncated = true
                break
            }

            val pending = pendingDirectories.removeLast()
            visitedDirectoryCount++
            val childListing = runCatching { pending.directory.listFiles() }
            val children = childListing.getOrElse {
                wasTruncated = true
                inaccessibleDirectoryCount++
                emptyArray()
            }

            for ((childIndex, child) in children.withIndex()) {
                coroutineContext.ensureActive()

                val childName = runCatching { child.name?.trim().orEmpty() }
                    .getOrDefault("")
                if (childName.isEmpty() || childName.startsWith(".")) continue

                val isDirectory = runCatching { child.isDirectory }.getOrDefault(false)
                val isFile = if (isDirectory) false else {
                    runCatching { child.isFile }.getOrDefault(false)
                }

                when {
                    isDirectory -> {
                        if (pending.depth >= MAX_DEPTH) {
                            wasTruncated = true
                            continue
                        }

                        val childUri = runCatching { child.uri.toString() }
                            .getOrNull()
                            ?: continue
                        if (visitedDirectories.add(childUri)) {
                            pendingDirectories.addLast(
                                PendingDirectory(
                                    directory = child,
                                    relativePath = "${pending.relativePath}/$childName",
                                    depth = pending.depth + 1,
                                ),
                            )
                        }
                    }

                    isFile -> {
                        val mimeType = runCatching { child.type }.getOrNull()
                        if (!isVideoFile(childName, mimeType)) continue

                        val childUri = runCatching { child.uri }.getOrNull() ?: continue
                        val importedVideo = runCatching {
                            videoInspector.inspect(
                                childUri,
                                pending.relativePath,
                                treeUri.toString(),
                            )
                        }.getOrElse {
                            LocalVideo(
                                uri = childUri.toString(),
                                displayName = childName,
                                mimeType = mimeType,
                                sizeBytes = runCatching { child.length().coerceAtLeast(0L) }
                                    .getOrDefault(0L),
                                addedAtMs = runCatching { child.lastModified().coerceAtLeast(0L) }
                                    .getOrDefault(0L),
                                folderPath = pending.relativePath,
                                folderTreeUri = treeUri.toString(),
                            )
                        }
                        discoveredVideos.putIfAbsent(importedVideo.uri, importedVideo)

                        if (discoveredVideos.size >= MAX_VIDEOS) {
                            wasTruncated = childIndex < children.lastIndex ||
                                pendingDirectories.isNotEmpty()
                            break
                        }

                        if (discoveredVideos.size - lastReportedVideoCount >= PROGRESS_VIDEO_INTERVAL) {
                            lastReportedVideoCount = discoveredVideos.size
                            onProgress(
                                FolderScanProgress(
                                    directoriesVisited = visitedDirectoryCount,
                                    videosFound = discoveredVideos.size,
                                    inaccessibleDirectories = inaccessibleDirectoryCount,
                                ),
                            )
                        }
                    }
                }
            }

            onProgress(
                FolderScanProgress(
                    directoriesVisited = visitedDirectoryCount,
                    videosFound = discoveredVideos.size,
                    inaccessibleDirectories = inaccessibleDirectoryCount,
                ),
            )
        }

        coroutineContext.ensureActive()
        return FolderScanResult(
            folder = folder,
            videos = discoveredVideos.values.toList(),
            wasTruncated = wasTruncated,
            inaccessibleDirectories = inaccessibleDirectoryCount,
        )
    }

    private fun isVideoFile(fileName: String, mimeType: String?): Boolean {
        if (mimeType?.startsWith("video/", ignoreCase = true) == true) return true
        val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return extension in VIDEO_EXTENSIONS
    }

    private data class PendingDirectory(
        val directory: DocumentFile,
        val relativePath: String,
        val depth: Int,
    )

    private companion object {
        const val MAX_DEPTH = 16
        const val MAX_DIRECTORIES = 500
        const val MAX_VIDEOS = 2_000
        const val PROGRESS_VIDEO_INTERVAL = 20

        val VIDEO_EXTENSIONS = setOf(
            "3gp", "avi", "flv", "m2ts", "m4v", "mkv", "mov",
            "mp4", "mpeg", "mpg", "mts", "ogv", "ts", "webm", "wmv",
        )
    }
}
