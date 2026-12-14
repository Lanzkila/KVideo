package com.lanzkila.kvideo.data.local

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.math.min

class LocalVideoThumbnailLoader(context: Context) {
    private val applicationContext = context.applicationContext
    private val decodeSemaphore = Semaphore(permits = MAX_CONCURRENT_DECODES)

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.allocationByteCount
        }
    }

    suspend fun load(uriString: String): Bitmap? {
        cache.get(uriString)?.let { return it }

        return decodeSemaphore.withPermit {
            cache.get(uriString)?.let { return@withPermit it }

            val decoded = withContext(Dispatchers.IO) {
                decode(Uri.parse(uriString))
            } ?: return@withPermit null

            cache.put(uriString, decoded)
            decoded
        }
    }

    private fun decode(uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        var sourceBitmap: Bitmap? = null
        var resultBitmap: Bitmap? = null

        return try {
            retriever.setDataSource(applicationContext, uri)

            resultBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    THUMBNAIL_TIME_US,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    MAX_WIDTH_PX,
                    MAX_HEIGHT_PX,
                ) ?: retriever.getScaledFrameAtTime(
                    -1L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    MAX_WIDTH_PX,
                    MAX_HEIGHT_PX,
                )
            } else {
                sourceBitmap = retriever.getFrameAtTime(
                    THUMBNAIL_TIME_US,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                )
                sourceBitmap?.let(::scaleLegacyFrame)
            }

            resultBitmap
        } catch (_: Exception) {
            if (resultBitmap !== sourceBitmap) {
                resultBitmap?.recycle()
            }
            null
        } finally {
            if (sourceBitmap != null && sourceBitmap !== resultBitmap) {
                sourceBitmap?.recycle()
            }
            try {
                retriever.release()
            } catch (_: RuntimeException) {
                // Releasing an already-failed decoder must not break Library rendering.
            }
        }
    }

    private fun scaleLegacyFrame(source: Bitmap): Bitmap {
        val scale = min(
            1f,
            min(
                MAX_WIDTH_PX.toFloat() / source.width,
                MAX_HEIGHT_PX.toFloat() / source.height,
            ),
        )
        if (scale >= 1f) return source

        val targetWidth = (source.width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
    }

    private companion object {
        const val MAX_CONCURRENT_DECODES = 1
        const val MAX_WIDTH_PX = 360
        const val MAX_HEIGHT_PX = 240
        const val THUMBNAIL_TIME_US = 1_000_000L
        const val MAX_CACHE_BYTES = 16 * 1024 * 1024
    }
}
