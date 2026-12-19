package com.lanzkila.kvideo.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lanzkila.kvideo.R
import com.lanzkila.kvideo.data.local.LocalVideoThumbnailLoader
import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_TREE_URI
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun LocalVideoRow(
    video: LocalVideo,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onRemove: () -> Unit,
    onDetails: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    thumbnailLoader: LocalVideoThumbnailLoader,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                VideoThumbnail(
                    video = video,
                    loader = thumbnailLoader,
                    modifier = Modifier
                        .width(116.dp)
                        .height(76.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = video.displayName,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (selectionMode) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = onToggleSelection,
                                modifier = Modifier.semantics {
                                    contentDescription = "Pilih ${video.displayName}"
                                },
                            )
                        } else {
                            IconButton(onClick = onDetails) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_info_outline),
                                    contentDescription = "Maklumat media",
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                    VideoMetadataLine(video)
                    if (video.resumePositionMs > 0L) {
                        Text(
                            text = "Sambung dari ${formatDuration(video.resumePositionMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (isPlaying) {
                        Text(
                            text = "Sedang dimainkan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (!selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(onClick = onPlay) {
                        Text(if (isPlaying) "Main semula" else "Main")
                    }
                    OutlinedButton(onClick = onQueue) {
                        Text("Queue")
                    }
                    TextButton(onClick = onToggleFavorite) {
                        Text(if (isFavorite) "★ Disimpan" else "☆ Simpan")
                    }
                    TextButton(onClick = onShare) {
                        Text("Kongsi")
                    }
                    TextButton(onClick = onRemove) {
                        Text("Buang")
                    }
                }
            }
        }
    }
}

@Composable
internal fun LocalVideoGridCard(
    video: LocalVideo,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onRemove: () -> Unit,
    onDetails: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    thumbnailLoader: LocalVideoThumbnailLoader,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            VideoThumbnail(
                video = video,
                loader = thumbnailLoader,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = video.displayName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = onToggleSelection,
                        modifier = Modifier.semantics {
                            contentDescription = "Pilih ${video.displayName}"
                        },
                    )
                } else {
                    IconButton(onClick = onDetails) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info_outline),
                            contentDescription = "Maklumat media",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            VideoMetadataLine(video)
            if (!selectionMode) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onPlay,
                ) {
                    Text(if (isPlaying) "Main semula" else "Main")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(onClick = onQueue) { Text("Queue") }
                    TextButton(onClick = onToggleFavorite) {
                        Text(if (isFavorite) "★" else "☆")
                    }
                    TextButton(onClick = onShare) { Text("Kongsi") }
                    TextButton(onClick = onRemove) { Text("Buang") }
                }
            }
        }
    }
}

@Composable
internal fun MediaDetailsDialog(
    video: LocalVideo,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = video.displayName,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MediaDetailRow("Format", video.mimeType ?: "Tidak diketahui")
                MediaDetailRow("Saiz", formatFileSize(video.sizeBytes))
                MediaDetailRow(
                    "Durasi",
                    if (video.durationMs > 0L) formatDuration(video.durationMs) else "Tidak diketahui",
                )
                MediaDetailRow(
                    "Resolusi",
                    if (video.widthPx > 0 && video.heightPx > 0) {
                        "${video.widthPx} × ${video.heightPx}"
                    } else {
                        "Tidak diketahui"
                    },
                )
                MediaDetailRow(
                    "Sumber",
                    when {
                        video.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI -> "Fail peranti"
                        video.folderTreeUri.isNotBlank() -> "Folder pilihan"
                        else -> "Import individu"
                    },
                )
                MediaDetailRow(
                    "Folder",
                    video.folderPath.ifBlank { "Tidak diketahui" },
                )
                MediaDetailRow(
                    "Tarikh ditambah",
                    if (video.addedAtMs > 0L) {
                        formatDateTime(video.addedAtMs)
                    } else {
                        "Tidak diketahui"
                    },
                )
                MediaDetailRow(
                    "Kegemaran",
                    if (video.isFavorite) "Disimpan" else "Belum disimpan",
                )
                MediaDetailRow(
                    "Terakhir dimainkan",
                    if (video.lastPlayedAtMs > 0L) {
                        formatDateTime(video.lastPlayedAtMs)
                    } else {
                        "Belum dimainkan"
                    },
                )
                MediaDetailRow(
                    "Sambung tonton",
                    if (video.resumePositionMs > 0L) {
                        formatDuration(video.resumePositionMs)
                    } else {
                        "Dari awal"
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}

@Composable
private fun MediaDetailRow(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun formatDateTime(timestampMs: Long): String {
    return DateFormat.getDateTimeInstance(
        DateFormat.MEDIUM,
        DateFormat.SHORT,
        Locale.getDefault(),
    ).format(Date(timestampMs))
}

@Composable
internal fun VideoThumbnail(
    video: LocalVideo,
    loader: LocalVideoThumbnailLoader,
    modifier: Modifier = Modifier,
) {
    val bitmap by produceState<Bitmap?>(null, video.uri, loader) {
        value = loader.load(video.uri)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = video.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_video_thumbnail_placeholder),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

@Composable
internal fun VideoMetadataLine(video: LocalVideo) {
    val metadata = buildList {
        if (video.durationMs > 0L) add(formatDuration(video.durationMs))
        if (video.sizeBytes > 0L) add(formatFileSize(video.sizeBytes))
        if (video.widthPx > 0 && video.heightPx > 0) {
            add("${video.widthPx}×${video.heightPx}")
        }
    }.joinToString(" · ")

    Text(
        text = metadata.ifBlank { "Maklumat media belum tersedia" },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

internal fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L

    return if (hours > 0L) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}

private fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes <= 0L) return "Saiz tidak diketahui"

    val units = listOf("B", "KB", "MB", "GB", "TB")
    var size = sizeBytes.toDouble()
    var unitIndex = 0
    while (size >= 1_024.0 && unitIndex < units.lastIndex) {
        size /= 1_024.0
        unitIndex++
    }

    return if (unitIndex == 0) {
        "${size.toLong()} ${units[unitIndex]}"
    } else {
        String.format(Locale.ROOT, "%.1f %s", size, units[unitIndex])
    }
}


