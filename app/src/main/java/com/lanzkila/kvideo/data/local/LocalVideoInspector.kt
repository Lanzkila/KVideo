package com.lanzkila.kvideo.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.lanzkila.kvideo.model.LocalVideo

class LocalVideoInspector(context: Context) {
    private val applicationContext = context.applicationContext

    fun inspect(
        uri: Uri,
        folderPath: String = "",
        folderTreeUri: String = "",
    ): LocalVideo {
        val resolver = applicationContext.contentResolver
        var displayName = uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.takeIf(String::isNotBlank)
            ?: "Video tempatan"
        var sizeBytes = 0L

        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        cursor.getString(nameIndex)
                            ?.takeIf(String::isNotBlank)
                            ?.let { displayName = it }
                    }

                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        sizeBytes = cursor.getLong(sizeIndex).coerceAtLeast(0L)
                    }
                }
            }
        }

        val metadata = readMediaMetadata(uri)
        return LocalVideo(
            uri = uri.toString(),
            displayName = displayName,
            mimeType = runCatching { resolver.getType(uri) }.getOrNull(),
            sizeBytes = sizeBytes,
            durationMs = metadata.durationMs,
            widthPx = metadata.widthPx,
            heightPx = metadata.heightPx,
            addedAtMs = System.currentTimeMillis(),
            folderPath = folderPath,
            folderTreeUri = folderTreeUri,
        )
    }

    private fun readMediaMetadata(uri: Uri): MediaMetadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(applicationContext, uri)
            MediaMetadata(
                durationMs = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION,
                )?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                widthPx = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH,
                )?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                heightPx = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT,
                )?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            )
        } catch (_: RuntimeException) {
            MediaMetadata()
        } finally {
            runCatching { retriever.release() }
        }
    }

    private data class MediaMetadata(
        val durationMs: Long = 0L,
        val widthPx: Int = 0,
        val heightPx: Int = 0,
    )
}
