package com.lanzkila.kvideo.data.local

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.lanzkila.kvideo.model.LocalFolder
import com.lanzkila.kvideo.model.LocalVideo
import java.util.ArrayDeque
import java.util.Locale

data class FolderScanResult(
    val folder: LocalFolder,
    val videos: List<LocalVideo>,
    val wasTruncated: Boolean,
)

class LocalFolderScanner(
    context: Context,
    private val videoInspector: LocalVideoInspector,
) {
    private val applicationContext = context.applicationContext

    fun scan(treeUri: Uri): FolderScanResult {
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
        var wasTruncated = false

        while (pendingDirectories.isNotEmpty()) {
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
                emptyArray()
            }

            for ((childIndex, child) in children.withIndex()) {
                val childName = child.name?.trim().orEmpty()
                if (childName.isEmpty() || childName.startsWith(".")) continue

                when {
                    child.isDirectory -> {
                        if (pending.depth >= MAX_DEPTH) {
                            wasTruncated = true
                            continue
                        }

                        val childUri = child.uri.toString()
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

                    child.isFile && isVideoFile(childName, child.type) -> {
                        val video = runCatching {
                            videoInspector.inspect(child.uri, pending.relativePath)
                        }.getOrElse {
                            LocalVideo(
                                uri = child.uri.toString(),
                                displayName = childName,
                                mimeType = child.type,
                                sizeBytes = child.length().coerceAtLeast(0L),
                                addedAtMs = child.lastModified().coerceAtLeast(0L),
                                folderPath = pending.relativePath,
                            )
                        }
                        discoveredVideos.putIfAbsent(video.uri, video)

                        if (discoveredVideos.size >= MAX_VIDEOS) {
                            wasTruncated = childIndex < children.lastIndex ||
                                pendingDirectories.isNotEmpty()
                            break
                        }
                    }
                }
            }
        }

        return FolderScanResult(
            folder = folder,
            videos = discoveredVideos.values.toList(),
            wasTruncated = wasTruncated,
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

        val VIDEO_EXTENSIONS = setOf(
            "3gp", "avi", "flv", "m2ts", "m4v", "mkv", "mov",
            "mp4", "mpeg", "mpg", "mts", "ogv", "ts", "webm", "wmv",
        )
    }
}
