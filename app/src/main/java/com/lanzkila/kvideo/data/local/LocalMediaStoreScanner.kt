package com.lanzkila.kvideo.data.local

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_ROOT
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_TREE_URI
import com.lanzkila.kvideo.model.LocalVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class LocalMediaScanResult(
    val videos: List<LocalVideo>,
    val wasTruncated: Boolean,
)


internal fun buildLocalMediaFolderPath(relativePath: String): String {
    val normalized = relativePath
        .replace('\\\\', '/')
        .trim('/')
        .split('/')
        .filter(String::isNotBlank)
        .joinToString("/")

    return if (normalized.isBlank()) {
        LOCAL_MEDIA_STORE_ROOT
    } else {
        "$LOCAL_MEDIA_STORE_ROOT/$normalized"
    }
}

class LocalMediaStoreScanner(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun scan(): LocalMediaScanResult = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.DATE_ADDED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selectionParts = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add("${MediaStore.MediaColumns.IS_PENDING} = 0")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add("${MediaStore.MediaColumns.IS_TRASHED} = 0")
            }
        }
        val selection = selectionParts.takeIf { it.isNotEmpty() }
            ?.joinToString(" AND ")
        val cursor = resolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        ) ?: throw IllegalStateException("MediaStore returned no video cursor.")

        cursor.use { result ->
            val idColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val mimeColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val sizeColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val durationColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val widthColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val addedColumn = result.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val relativePathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                result.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            } else {
                -1
            }

            val wasTruncated = result.count > MAX_ITEMS
            val videos = ArrayList<LocalVideo>(result.count.coerceIn(0, MAX_ITEMS))
            val coroutineContext = currentCoroutineContext()
            var scannedRows = 0

            while (result.moveToNext() && scannedRows < MAX_ITEMS) {
                if (scannedRows % CANCELLATION_CHECK_INTERVAL == 0) {
                    coroutineContext.ensureActive()
                }
                scannedRows++

                val mediaId = result.getLong(idColumn)
                if (mediaId <= 0L) continue

                val displayName = result.getString(nameColumn)
                    ?.trim()
                    ?.takeIf(String::isNotEmpty)
                    ?: "Video tempatan"

                val relativePath = if (relativePathColumn >= 0) {
                    result.getString(relativePathColumn).orEmpty()
                } else {
                    ""
                }
                val folderPath = buildLocalMediaFolderPath(relativePath)

                videos += LocalVideo(
                    uri = ContentUris.withAppendedId(collection, mediaId).toString(),
                    displayName = displayName,
                    mimeType = result.getString(mimeColumn)
                        ?.takeIf(String::isNotBlank),
                    sizeBytes = result.getLong(sizeColumn).coerceAtLeast(0L),
                    durationMs = result.getLong(durationColumn).coerceAtLeast(0L),
                    widthPx = result.getInt(widthColumn).coerceAtLeast(0),
                    heightPx = result.getInt(heightColumn).coerceAtLeast(0),
                    addedAtMs = result.getLong(addedColumn)
                        .coerceAtLeast(0L) * MILLIS_PER_SECOND,
                    folderPath = folderPath,
                    folderTreeUri = LOCAL_MEDIA_STORE_TREE_URI,
                )
            }

            LocalMediaScanResult(
                videos = videos,
                wasTruncated = wasTruncated,
            )
        }
    }

    private fun buildDeviceFolderPath(relativePath: String): String {
        val normalized = relativePath
            .replace('\\', '/')
            .trim('/')
            .split('/')
            .filter(String::isNotBlank)
            .joinToString("/")

        return if (normalized.isBlank()) {
            LOCAL_MEDIA_STORE_ROOT
        } else {
            "$LOCAL_MEDIA_STORE_ROOT/$normalized"
        }
    }

    private companion object {
        const val MAX_ITEMS = 25_000
        const val CANCELLATION_CHECK_INTERVAL = 32
        const val MILLIS_PER_SECOND = 1_000L
    }
}
