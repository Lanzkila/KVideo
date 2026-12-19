package com.lanzkila.kvideo.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lanzkila.kvideo.R
import com.lanzkila.kvideo.data.local.LocalVideoThumbnailLoader
import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_TREE_URI
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException

@Composable
internal fun LocalVideoRow(
    video: LocalVideo,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onRemove: () -> Unit,
    onDeletePermanently: () -> Unit,
    onDetails: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    thumbnailLoader: LocalVideoThumbnailLoader,
) {
    LibraryMediaCardSurface(
        isSelected = isSelected,
        isPlaying = isPlaying,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val thumbnailWidth = if (maxWidth < 600.dp) 132.dp else 220.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                LibraryVideoThumbnail(
                    video = video,
                    loader = thumbnailLoader,
                    modifier = Modifier
                        .width(thumbnailWidth)
                        .aspectRatio(16f / 9f),
                    selectionMode = selectionMode,
                    isSelected = isSelected,
                    onToggleSelection = onToggleSelection,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = video.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )

                    VideoMetadataLine(video)

                    if (video.folderPath.isNotBlank()) {
                        Text(
                            text = video.folderPath,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (video.resumePositionMs > 0L) {
                        Text(
                            text = "Sambung dari ${formatDuration(video.resumePositionMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
        }

        if (!selectionMode) {
            LocalVideoActionRow(
                isPlaying = isPlaying,
                onPlay = onPlay,
                onQueue = onQueue,
                video = video,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onShare = onShare,
                onDetails = onDetails,
                onRemove = onRemove,
                onDeletePermanently = onDeletePermanently,
            )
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
    onDeletePermanently: () -> Unit,
    onDetails: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    thumbnailLoader: LocalVideoThumbnailLoader,
) {
    LibraryMediaCardSurface(
        isSelected = isSelected,
        isPlaying = isPlaying,
    ) {
        LibraryVideoThumbnail(
            video = video,
            loader = thumbnailLoader,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            selectionMode = selectionMode,
            isSelected = isSelected,
            onToggleSelection = onToggleSelection,
        )

        Text(
            text = video.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        VideoMetadataLine(video)

        if (video.folderPath.isNotBlank()) {
            Text(
                text = video.folderPath,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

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

        if (!selectionMode) {
            LocalVideoActionRow(
                isPlaying = isPlaying,
                onPlay = onPlay,
                onQueue = onQueue,
                video = video,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onShare = onShare,
                onDetails = onDetails,
                onRemove = onRemove,
                onDeletePermanently = onDeletePermanently,
                compact = true,
            )
        }
    }
}

@Composable
internal fun LibraryMediaCardSurface(
    isSelected: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isPlaying -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                isPlaying -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        border = BorderStroke(
            width = if (isSelected || isPlaying) 1.25.dp else 0.75.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
internal fun OnlineLibraryVideoCard(
    title: String,
    creator: String,
    sourceLabel: String,
    metadata: String,
    durationLabel: String? = null,
    thumbnailPainter: Painter? = null,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LibraryMediaCardSurface(
        isSelected = false,
        isPlaying = false,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                if (thumbnailPainter != null) {
                    Image(
                        painter = thumbnailPainter,
                        contentDescription = "Pratonton $title",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_online),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp),
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                ) {
                    Text(
                        text = sourceLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                durationLabel?.takeIf(String::isNotBlank)?.let { duration ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = duration,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = creator,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metadata,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = onPlay,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            ) {
                Text("Main", maxLines = 1, softWrap = false)
            }

            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = onQueue,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            ) {
                Text("Queue", maxLines = 1, softWrap = false)
            }

            Button(
                modifier = Modifier.weight(1.25f),
                onClick = onDownload,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_download),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("Download", maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun LibraryVideoThumbnail(
    video: LocalVideo,
    loader: LocalVideoThumbnailLoader,
    modifier: Modifier = Modifier,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(12.dp)),
    ) {
        VideoThumbnail(
            video = video,
            loader = loader,
            modifier = Modifier.fillMaxSize(),
            showFavoriteBadge = false,
            showDurationBadge = false,
        )

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        ) {
            Text(
                text = when {
                    video.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI -> "PERANTI"
                    video.folderTreeUri.isNotBlank() -> "FOLDER"
                    else -> "IMPORT"
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (selectionMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = onToggleSelection,
                    modifier = Modifier
                        .size(34.dp)
                        .semantics {
                            contentDescription = "Pilih ${video.displayName}"
                            stateDescription = if (isSelected) "Dipilih" else "Tidak dipilih"
                        },
                )
            }
        } else if (video.isFavorite) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                color = Color.Black.copy(alpha = 0.72f),
                contentColor = Color(0xFFFFD166),
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = "★",
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        if (video.durationMs > 0L) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.90f),
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = formatDuration(video.durationMs),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun LocalVideoActionRow(
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    video: LocalVideo,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onRemove: () -> Unit,
    onDeletePermanently: () -> Unit,
    compact: Boolean = false,
) {
    if (compact) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onPlay,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isPlaying) "Main semula" else "Main",
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = onQueue,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text("Queue", maxLines = 1, softWrap = false)
                }

                VideoOverflowMenu(
                    video = video,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onShare = onShare,
                    onDetails = onDetails,
                    onRemove = onRemove,
                    onDeletePermanently = onDeletePermanently,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                modifier = Modifier.weight(1.2f),
                onClick = onPlay,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isPlaying) "Main semula" else "Main",
                    maxLines = 1,
                    softWrap = false,
                )
            }

            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = onQueue,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text("Queue", maxLines = 1, softWrap = false)
            }

            VideoOverflowMenu(
                video = video,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onShare = onShare,
                onDetails = onDetails,
                onRemove = onRemove,
                onDeletePermanently = onDeletePermanently,
            )
        }
    }
}

@Composable
private fun VideoOverflowMenu(
    video: LocalVideo,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onRemove: () -> Unit,
    onDeletePermanently: () -> Unit,
) {
    var expanded by remember(video.uri) { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics {
                contentDescription = "Lagi banyak tindakan untuk ${video.displayName}"
            },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        if (isFavorite) "Buang daripada kegemaran"
                        else "Simpan sebagai kegemaran",
                    )
                },
                onClick = {
                    expanded = false
                    onToggleFavorite()
                },
            )
            DropdownMenuItem(
                text = { Text("Kongsi") },
                onClick = {
                    expanded = false
                    onShare()
                },
            )
            DropdownMenuItem(
                text = { Text("Maklumat video") },
                onClick = {
                    expanded = false
                    onDetails()
                },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Keluarkan daripada Library") },
                onClick = {
                    expanded = false
                    onRemove()
                },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        "Padam permanent dari peranti",
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    expanded = false
                    onDeletePermanently()
                },
            )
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

private data class ThumbnailUiState(
    val bitmap: Bitmap? = null,
    val isLoading: Boolean = true,
)

@Composable
internal fun VideoThumbnail(
    video: LocalVideo,
    loader: LocalVideoThumbnailLoader,
    modifier: Modifier = Modifier,
    showFavoriteBadge: Boolean = true,
    showDurationBadge: Boolean = true,
) {
    val thumbnailState by produceState(
        initialValue = ThumbnailUiState(),
        key1 = video.uri,
        key2 = loader,
    ) {
        value = try {
            ThumbnailUiState(bitmap = loader.load(video.uri), isLoading = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            ThumbnailUiState(isLoading = false)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val image = thumbnailState.bitmap
        when {
            image != null -> {
                Image(
                    bitmap = image.asImageBitmap(),
                    contentDescription = buildString {
                        append("Pratonton video ${video.displayName}")
                        if (showDurationBadge && video.durationMs > 0L) {
                            append(", durasi ${formatDuration(video.durationMs)}")
                        }
                    },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            thumbnailState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_video_thumbnail_placeholder),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = "Pratonton tiada",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (showFavoriteBadge && video.isFavorite) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                color = Color.Black.copy(alpha = 0.72f),
                contentColor = Color(0xFFFFD166),
                shape = RoundedCornerShape(7.dp),
            ) {
                Text(
                    text = "★",
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        if (showDurationBadge && video.durationMs > 0L) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
                color = Color.Black.copy(alpha = 0.76f),
                contentColor = Color.White,
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = formatDuration(video.durationMs),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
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


