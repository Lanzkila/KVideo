package com.lanzkila.kvideo.ui

import android.content.Context
import android.graphics.Bitmap
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.lanzkila.kvideo.BuildConfig
import com.lanzkila.kvideo.R
import com.lanzkila.kvideo.data.local.LocalLibraryStore
import com.lanzkila.kvideo.data.local.LocalMediaAccess
import com.lanzkila.kvideo.data.local.LocalMediaStoreScanner
import com.lanzkila.kvideo.data.local.getLocalMediaAccess
import com.lanzkila.kvideo.data.local.localMediaPermissionRequest
import com.lanzkila.kvideo.data.local.FolderScanProgress
import com.lanzkila.kvideo.data.local.LocalFolderScanner
import com.lanzkila.kvideo.data.local.LocalVideoInspector
import com.lanzkila.kvideo.data.local.LocalVideoThumbnailLoader
import com.lanzkila.kvideo.model.LibraryFilter
import com.lanzkila.kvideo.model.LibraryLayout
import com.lanzkila.kvideo.model.LibrarySort
import com.lanzkila.kvideo.model.LocalFolder
import com.lanzkila.kvideo.model.LocalFolderEntry
import com.lanzkila.kvideo.model.buildLocalFolderEntries
import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_ROOT
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_TREE_URI
import com.lanzkila.kvideo.model.filterLocalVideos
import com.lanzkila.kvideo.model.findVisibleLocalFolders
import com.lanzkila.kvideo.model.sortLocalVideos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private enum class LibraryTab(val label: String) {
    LOCAL_FILES("Local Files"),
    ONLINE("Online"),
}

private enum class AppDestination(
    val label: String,
    val iconRes: Int,
) {
    LIBRARY("Library", R.drawable.ic_nav_library),
    NETWORK("Network", R.drawable.ic_nav_online),
    QUEUE("Queue", R.drawable.ic_nav_queue),
    MORE("More", R.drawable.ic_nav_more),
}

@UnstableApi
@Composable
fun KVideoApp(
    player: ExoPlayer,
    permissionRefreshKey: Int,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val libraryStore = remember(context.applicationContext) {
        LocalLibraryStore(context.applicationContext)
    }
    val savedLibraryPreferences = remember(libraryStore) {
        libraryStore.loadPreferences()
    }
    val videoInspector = remember(context.applicationContext) {
        LocalVideoInspector(context.applicationContext)
    }
    val thumbnailLoader = remember(context.applicationContext) {
        LocalVideoThumbnailLoader(context.applicationContext)
    }
    val folderScanner = remember(context.applicationContext, videoInspector) {
        LocalFolderScanner(context.applicationContext, videoInspector)
    }
    val localMediaScanner = remember(context.applicationContext) {
        LocalMediaStoreScanner(context.applicationContext)
    }
    val folders = remember(libraryStore) {
        mutableStateListOf<LocalFolder>().apply {
            addAll(libraryStore.loadFolders())
        }
    }
    val library = remember(libraryStore) {
        mutableStateListOf<LocalVideo>().apply {
            addAll(libraryStore.load())
        }
    }
    val queue = remember(libraryStore) {
        mutableStateListOf<LocalVideo>().apply {
            addAll(libraryStore.loadQueue())
        }
    }

    var destinationName by rememberSaveable {
        mutableStateOf(AppDestination.LIBRARY.name)
    }
    var libraryTabName by rememberSaveable {
        mutableStateOf(savedLibraryPreferences.tabName)
    }
    var searchQuery by rememberSaveable {
        mutableStateOf(savedLibraryPreferences.searchQuery)
    }
    var selectedVideo by remember {
        mutableStateOf<LocalVideo?>(null)
    }
    var playbackError by remember {
        mutableStateOf<String?>(null)
    }
    var libraryNotice by remember {
        mutableStateOf<String?>(null)
    }
    var folderScanJob by remember {
        mutableStateOf<Job?>(null)
    }
    var folderScanProgress by remember {
        mutableStateOf<FolderScanProgress?>(null)
    }
    var folderScanGeneration by remember {
        mutableStateOf(0L)
    }
    var pendingFolderRescanSource by remember {
        mutableStateOf<String?>(null)
    }
    var localMediaAccess by remember {
        mutableStateOf(getLocalMediaAccess(context))
    }
    var showLocalMediaPermissionDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var isMediaScanInProgress by remember {
        mutableStateOf(false)
    }
    var accessibleMediaStoreUris by remember {
        mutableStateOf<Set<String>>(emptySet())
    }
    var mediaScanJob by remember {
        mutableStateOf<Job?>(null)
    }

    val destination = AppDestination.entries.firstOrNull {
        it.name == destinationName
    } ?: AppDestination.LIBRARY

    fun refreshLocalMedia(access: LocalMediaAccess) {
        if (access == LocalMediaAccess.DENIED) {
            libraryNotice = "Benarkan akses video untuk mengimbas video pada peranti."
            return
        }
        if (mediaScanJob?.isActive == true) return

        mediaScanJob = coroutineScope.launch {
            isMediaScanInProgress = true
            accessibleMediaStoreUris = emptySet()
            try {
                val result = localMediaScanner.scan()
                val effectiveAccess = getLocalMediaAccess(context)
                localMediaAccess = effectiveAccess
                if (effectiveAccess == LocalMediaAccess.DENIED) {
                    accessibleMediaStoreUris = emptySet()
                    if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI) {
                        selectedVideo = null
                    }
                    return@launch
                }

                val hiddenUris = libraryStore.loadHiddenMediaStoreUris()
                val visibleVideos = result.videos.filterNot { it.uri in hiddenUris }
                val currentSourceVideos = library
                    .filter { it.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI }
                    .associateBy(LocalVideo::uri)
                val incomingUris = visibleVideos.mapTo(HashSet(), LocalVideo::uri)
                accessibleMediaStoreUris = incomingUris

                if (effectiveAccess == LocalMediaAccess.FULL && !result.wasTruncated) {
                    libraryStore.removeHiddenMediaStoreUrisNotIn(
                        result.videos.mapTo(HashSet(), LocalVideo::uri),
                    )
                    val staleUris = currentSourceVideos.keys - incomingUris
                    if (staleUris.isNotEmpty()) {
                        library.removeAll { it.uri in staleUris }
                        queue.removeAll { it.uri in staleUris }
                        if (selectedVideo?.uri?.let { it in staleUris } == true) {
                            selectedVideo = null
                        }
                        libraryStore.saveQueue(queue.toList())
                    }
                }

                visibleVideos.forEach { importedVideo ->
                    val existingIndex = library.indexOfFirst {
                        it.uri == importedVideo.uri
                    }
                    val previous = library.getOrNull(existingIndex)
                        ?: currentSourceVideos[importedVideo.uri]
                    val mergedVideo = importedVideo.copy(
                        lastPlayedAtMs = previous?.lastPlayedAtMs
                            ?: importedVideo.lastPlayedAtMs,
                        resumePositionMs = previous?.resumePositionMs
                            ?: importedVideo.resumePositionMs,
                        isFavorite = previous?.isFavorite ?: importedVideo.isFavorite,
                    )

                    if (existingIndex >= 0) {
                        library[existingIndex] = mergedVideo
                    } else {
                        library.add(mergedVideo)
                    }
                }

                val deviceRoot = LocalFolder(
                    treeUri = LOCAL_MEDIA_STORE_TREE_URI,
                    displayName = LOCAL_MEDIA_STORE_ROOT,
                    addedAtMs = folders.firstOrNull {
                        it.treeUri == LOCAL_MEDIA_STORE_TREE_URI
                    }?.addedAtMs ?: System.currentTimeMillis(),
                )
                val rootIndex = folders.indexOfFirst {
                    it.treeUri == LOCAL_MEDIA_STORE_TREE_URI
                }
                if (rootIndex >= 0) {
                    folders[rootIndex] = deviceRoot
                } else {
                    folders.add(deviceRoot)
                }

                libraryStore.saveFolders(folders.toList())
                libraryStore.save(library.toList())

                if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI &&
                    selectedVideo?.uri?.let { it !in incomingUris } == true
                ) {
                    selectedVideo = null
                }

                libraryNotice = buildString {
                    append("${visibleVideos.size} video boleh diakses.")
                    if (effectiveAccess == LocalMediaAccess.SELECTED) {
                        append(" Android hanya memberi akses kepada video yang dipilih.")
                    }
                    if (result.wasTruncated) {
                        append(" Imbasan mencapai had keselamatan; rekod lama dikekalkan.")
                    }
                }
            } catch (cancelled: CancellationException) {
                libraryNotice = "Imbasan video peranti dibatalkan."
                throw cancelled
            } catch (_: SecurityException) {
                localMediaAccess = getLocalMediaAccess(context)
                accessibleMediaStoreUris = emptySet()
                if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI) {
                    selectedVideo = null
                }
                libraryNotice = "Akses video telah berubah. Semak kebenaran Local Files."
            } catch (_: Exception) {
                accessibleMediaStoreUris = emptySet()
                if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI) {
                    selectedVideo = null
                }
                libraryNotice = "Video peranti tidak dapat diimbas. Cuba semula selepas menyemak kebenaran."
            } finally {
                isMediaScanInProgress = false
                mediaScanJob = null
            }
        }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val updatedAccess = getLocalMediaAccess(context)
        localMediaAccess = updatedAccess
        if (updatedAccess == LocalMediaAccess.DENIED) {
            libraryNotice = "Akses video belum diberi. Import video atau folder secara manual masih boleh digunakan."
        } else {
            libraryNotice = "Akses video diterima. Mengemas kini Local Files…"
        }
    }

    LaunchedEffect(libraryTabName, searchQuery) {
        val preferences = libraryStore.loadPreferences()
        libraryStore.savePreferences(
            preferences.copy(
                tabName = libraryTabName,
                searchQuery = searchQuery,
            ),
        )
    }

    LaunchedEffect(permissionRefreshKey) {
        val currentAccess = getLocalMediaAccess(context)
        localMediaAccess = currentAccess

        if (currentAccess == LocalMediaAccess.DENIED) {
            accessibleMediaStoreUris = emptySet()
            mediaScanJob?.cancel()
            if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI) {
                selectedVideo = null
            }
        } else if (
            destinationName == AppDestination.LIBRARY.name &&
            libraryTabName == LibraryTab.LOCAL_FILES.name ||
            destinationName == AppDestination.QUEUE.name
        ) {
            refreshLocalMedia(currentAccess)
        }
    }

    LaunchedEffect(destinationName, libraryTabName, localMediaAccess) {
        when {
            destinationName == AppDestination.LIBRARY.name &&
                libraryTabName == LibraryTab.LOCAL_FILES.name -> {
                if (localMediaAccess == LocalMediaAccess.DENIED) {
                    accessibleMediaStoreUris = emptySet()
                    if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI) {
                        selectedVideo = null
                    }
                    if (!libraryStore.hasShownLocalMediaAccessIntro()) {
                        showLocalMediaPermissionDialog = true
                        libraryStore.markLocalMediaAccessIntroShown()
                    }
                } else {
                    refreshLocalMedia(localMediaAccess)
                }
            }

            destinationName == AppDestination.QUEUE.name &&
                localMediaAccess != LocalMediaAccess.DENIED -> {
                refreshLocalMedia(localMediaAccess)
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { selectedUris ->
        if (selectedUris.isEmpty()) {
            return@rememberLauncherForActivityResult
        }

        coroutineScope.launch {
            val inspectionResults = withContext(Dispatchers.IO) {
                selectedUris.map { uri ->
                    retainReadPermission(context, uri)
                    runCatching { videoInspector.inspect(uri) }
                }
            }
            var failedCount = 0
            inspectionResults.forEachIndexed { index, result ->
                val importedVideo = result.getOrElse {
                    failedCount++
                    LocalVideo(
                        uri = selectedUris[index].toString(),
                        displayName = resolveDisplayName(context, selectedUris[index]),
                        addedAtMs = System.currentTimeMillis(),
                    )
                }
                val existingIndex = library.indexOfFirst { it.uri == importedVideo.uri }
                if (existingIndex >= 0) {
                    val existing = library[existingIndex]
                    library[existingIndex] = importedVideo.copy(
                        lastPlayedAtMs = existing.lastPlayedAtMs,
                        resumePositionMs = existing.resumePositionMs,
                        isFavorite = existing.isFavorite,
                        folderPath = importedVideo.folderPath.ifBlank { existing.folderPath },
                        folderTreeUri = importedVideo.folderTreeUri.ifBlank {
                            existing.folderTreeUri
                        },
                    )
                } else {
                    library.add(importedVideo)
                }
            }
            libraryStore.save(library.toList())
            libraryNotice = buildString {
                append("${inspectionResults.size} video ditambah ke Library.")
                if (failedCount > 0) {
                    append(" Maklumat lengkap gagal dibaca untuk $failedCount fail; item masih disimpan.")
                }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri == null) {
            pendingFolderRescanSource = null
            return@rememberLauncherForActivityResult
        }

        if (folderScanJob?.isActive == true) {
            libraryNotice = "Imbasan folder sedang berjalan."
            return@rememberLauncherForActivityResult
        }

        val sourceToReplace = pendingFolderRescanSource
        pendingFolderRescanSource = null

        retainReadPermission(context, treeUri)
        folderScanGeneration += 1L
        val scanGeneration = folderScanGeneration
        folderScanJob = coroutineScope.launch {
            folderScanProgress = FolderScanProgress()
            try {
                val result = withContext(Dispatchers.IO) {
                    folderScanner.scan(treeUri) { progress ->
                        withContext(Dispatchers.Main.immediate) {
                            if (folderScanGeneration == scanGeneration) {
                                folderScanProgress = progress
                            }
                        }
                    }
                }

                val scanIsComplete =
                    !result.wasTruncated && result.inaccessibleDirectories == 0
                val importedUris = result.videos.mapTo(HashSet(), LocalVideo::uri)
                val sourceVideoState = library
                    .filter { it.folderTreeUri == result.folder.treeUri }
                    .associateBy(LocalVideo::uri)

                if (scanIsComplete) {
                    val staleSourceUris = library
                        .filter {
                            it.folderTreeUri == result.folder.treeUri &&
                                it.uri !in importedUris
                        }
                        .mapTo(HashSet(), LocalVideo::uri)

                    if (staleSourceUris.isNotEmpty()) {
                        library.removeAll { it.uri in staleSourceUris }
                        queue.removeAll { it.uri in staleSourceUris }
                        if (selectedVideo?.uri?.let { it in staleSourceUris } == true) {
                            selectedVideo = null
                        }
                        libraryStore.saveQueue(queue.toList())
                        staleSourceUris.forEach { uri ->
                            releasePersistedReadPermission(context, uri)
                        }
                    }
                }

                val folderIndex = folders.indexOfFirst { it.treeUri == result.folder.treeUri }
                if (folderIndex >= 0) {
                    folders[folderIndex] = result.folder
                } else {
                    folders.add(result.folder)
                }

                result.videos.forEach { importedVideo ->
                    val existingIndex = library.indexOfFirst { it.uri == importedVideo.uri }
                    val previous = library.getOrNull(existingIndex)
                        ?: sourceVideoState[importedVideo.uri]
                    val mergedVideo = importedVideo.copy(
                        lastPlayedAtMs = previous?.lastPlayedAtMs ?: importedVideo.lastPlayedAtMs,
                        resumePositionMs = previous?.resumePositionMs ?: importedVideo.resumePositionMs,
                        isFavorite = previous?.isFavorite ?: importedVideo.isFavorite,
                        folderPath = importedVideo.folderPath.ifBlank {
                            previous?.folderPath.orEmpty()
                        },
                        folderTreeUri = importedVideo.folderTreeUri.ifBlank {
                            previous?.folderTreeUri.orEmpty()
                        },
                    )

                    if (existingIndex >= 0) {
                        library[existingIndex] = mergedVideo
                    } else {
                        library.add(mergedVideo)
                    }
                }

                libraryStore.saveFolders(folders.toList())
                libraryStore.save(library.toList())

                libraryNotice = buildString {
                    append("${result.videos.size} video ditemui dalam ${result.folder.displayName}.")
                    if (result.wasTruncated) {
                        append(" Imbasan mencapai had keselamatan atau ada folder yang tidak boleh dibaca.")
                    }
                    if (result.inaccessibleDirectories > 0) {
                        append(" ${result.inaccessibleDirectories} folder tidak dapat diakses.")
                    }
                    if (sourceToReplace != null &&
                        sourceToReplace != result.folder.treeUri
                    ) {
                        append(" URI berbeza; sumber lama dikekalkan. Keluarkan secara manual jika tidak lagi diperlukan.")
                    }
                    if (!hasPersistedReadPermission(context, result.folder.treeUri)) {
                        append(" Akses folder ini mungkin perlu diberi semula selepas aplikasi ditutup.")
                    }
                }
            } catch (_: CancellationException) {
                if (folderScanGeneration == scanGeneration) {
                    libraryNotice = "Imbasan folder dibatalkan."
                }
            } catch (_: Exception) {
                if (folderScanGeneration == scanGeneration) {
                    libraryNotice = "Folder tidak dapat diimbas. Semak akses folder dan cuba lagi."
                }
            } finally {
                if (folderScanGeneration == scanGeneration) {
                    folderScanProgress = null
                    folderScanJob = null
                }
            }
        }
    }

    fun savePlaybackProgress(
        video: LocalVideo,
        positionMs: Long,
        playbackEnded: Boolean = false,
    ) {
        val index = library.indexOfFirst { it.uri == video.uri }
        if (index < 0) return

        val updatedVideo = library[index].copy(
            resumePositionMs = if (playbackEnded) 0L else positionMs.coerceAtLeast(0L),
        )
        library[index] = updatedVideo
        libraryStore.save(library.toList())

        if (selectedVideo?.uri == video.uri) {
            selectedVideo = updatedVideo
        }
    }

    DisposableEffect(player, selectedVideo?.uri) {
        val activeVideo = selectedVideo
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError =
                    "Video tidak dapat dimainkan. Format atau codec mungkin tidak disokong."
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                } else if (playbackState == Player.STATE_ENDED && activeVideo != null) {
                    savePlaybackProgress(activeVideo, player.duration.coerceAtLeast(0L), true)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying && activeVideo != null) {
                    savePlaybackProgress(activeVideo, player.currentPosition)
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK && activeVideo != null) {
                    savePlaybackProgress(activeVideo, newPosition.positionMs)
                }
            }
        }

        player.addListener(listener)
        onDispose {
            if (activeVideo != null) {
                savePlaybackProgress(activeVideo, player.currentPosition)
            }
            player.removeListener(listener)
        }
    }

    LaunchedEffect(selectedVideo?.uri) {
        val video = selectedVideo
        if (video == null) {
            player.stop()
            player.clearMediaItems()
            playbackError = null
            return@LaunchedEffect
        }

        playbackError = null
        player.setMediaItem(
            MediaItem.fromUri(Uri.parse(video.uri)),
            video.resumePositionMs.coerceAtLeast(0L),
        )
        player.prepare()
        player.playWhenReady = true
    }

    BackHandler(enabled = destination != AppDestination.LIBRARY) {
        destinationName = AppDestination.LIBRARY.name
    }

    val playVideo: (LocalVideo) -> Unit = { requestedVideo ->
        val index = library.indexOfFirst { it.uri == requestedVideo.uri }
        val currentVideo = if (index >= 0) library[index] else requestedVideo
        val videoToPlay = currentVideo.copy(lastPlayedAtMs = System.currentTimeMillis())

        if (index >= 0) {
            library[index] = videoToPlay
            libraryStore.save(library.toList())
        }

        selectedVideo = videoToPlay
        destinationName = AppDestination.LIBRARY.name
    }

    val addVideosToQueue: (List<LocalVideo>) -> Unit = { videos ->
        val existingUris = queue.mapTo(HashSet(), LocalVideo::uri)
        val newVideos = videos.distinctBy(LocalVideo::uri)
            .filter { existingUris.add(it.uri) }

        if (newVideos.isNotEmpty()) {
            queue.addAll(newVideos)
            libraryStore.saveQueue(queue.toList())
        }
    }
    val addToQueue: (LocalVideo) -> Unit = { video ->
        addVideosToQueue(listOf(video))
    }
    val toggleFavorite: (LocalVideo) -> Unit = { video ->
        val updatedIndex = library.indexOfFirst { it.uri == video.uri }
        if (updatedIndex >= 0) {
            val updated = library[updatedIndex].copy(
                isFavorite = !library[updatedIndex].isFavorite,
            )
            library[updatedIndex] = updated
            val queueIndex = queue.indexOfFirst { it.uri == video.uri }
            if (queueIndex >= 0) queue[queueIndex] = updated
            libraryStore.save(library.toList())
            libraryStore.saveQueue(queue.toList())
        }
    }
    val restoreHiddenLocalVideos: () -> Unit = {
        libraryStore.saveHiddenMediaStoreUris(emptySet())
        libraryNotice = "Video tersembunyi dipulihkan. Mengimbas semula…"
        if (localMediaAccess != LocalMediaAccess.DENIED) {
            refreshLocalMedia(localMediaAccess)
        }
    }

    val removeVideosFromLibrary: (List<LocalVideo>) -> Unit = { videos ->
        val removedUris = videos.mapTo(HashSet(), LocalVideo::uri)
        if (removedUris.isNotEmpty()) {
            val standaloneUris = library
                .filter { it.uri in removedUris && it.folderTreeUri.isBlank() }
                .map(LocalVideo::uri)
            val hiddenDeviceUris = library
                .filter {
                    it.uri in removedUris &&
                        it.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI
                }
                .mapTo(libraryStore.loadHiddenMediaStoreUris().toMutableSet(), LocalVideo::uri)
            libraryStore.saveHiddenMediaStoreUris(hiddenDeviceUris)

            library.removeAll { it.uri in removedUris }
            queue.removeAll { it.uri in removedUris }
            libraryStore.save(library.toList())
            libraryStore.saveQueue(queue.toList())

            if (selectedVideo?.uri?.let { it in removedUris } == true) {
                selectedVideo = null
            }

            standaloneUris.forEach { uri ->
                releasePersistedReadPermission(context, uri)
            }
        }
    }
    val removeFromLibrary: (LocalVideo) -> Unit = { video ->
        removeVideosFromLibrary(listOf(video))
    }

    val removeFolderSource: (String) -> Unit = removeFolderSource@{ treeUri ->
        if (treeUri == LOCAL_MEDIA_STORE_TREE_URI) return@removeFolderSource
        val removedUris = library
            .filter { it.folderTreeUri == treeUri }
            .mapTo(HashSet(), LocalVideo::uri)

        folders.removeAll { it.treeUri == treeUri }
        library.removeAll { it.uri in removedUris }
        queue.removeAll { it.uri in removedUris }
        removedUris.forEach { uri ->
            releasePersistedReadPermission(context, uri)
        }

        libraryStore.saveFolders(folders.toList())
        libraryStore.save(library.toList())
        libraryStore.saveQueue(queue.toList())

        if (selectedVideo?.uri?.let { it in removedUris } == true) {
            selectedVideo = null
        }

        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(treeUri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    val rescanFolderSource: (String) -> Unit = { treeUri ->
        if (treeUri == LOCAL_MEDIA_STORE_TREE_URI) {
            val currentAccess = getLocalMediaAccess(context)
            localMediaAccess = currentAccess
            if (currentAccess == LocalMediaAccess.DENIED) {
                showLocalMediaPermissionDialog = true
            } else {
                refreshLocalMedia(currentAccess)
            }
        } else if (folderScanJob?.isActive == true) {
            libraryNotice = "Imbasan folder sedang berjalan."
        } else {
            val hasGrant = hasPersistedReadPermission(context, treeUri)
            val initialUri = if (hasGrant) {
                runCatching { Uri.parse(treeUri) }.getOrNull()
            } else {
                null
            }
            if (!hasGrant) {
                pendingFolderRescanSource = treeUri
                libraryNotice = "Akses folder perlu diberi semula. Pilih folder asal dalam pemilih Android."
            } else {
                pendingFolderRescanSource = null
            }

            runCatching {
                folderPicker.launch(initialUri)
            }.onFailure {
                pendingFolderRescanSource = null
                libraryNotice = "Pemilih folder tidak dapat dibuka. Cuba pilih folder semula."
            }
        }
    }

    val removeFromQueue: (LocalVideo) -> Unit = { video ->
        queue.removeAll { it.uri == video.uri }
        libraryStore.saveQueue(queue.toList())
    }

    val clearQueue: () -> Unit = {
        queue.clear()
        libraryStore.saveQueue(emptyList())
    }

    val visibleLibraryForUi = library.filter { video ->
        video.folderTreeUri != LOCAL_MEDIA_STORE_TREE_URI ||
            video.uri in accessibleMediaStoreUris
    }
    val visibleQueueForUi = queue.filter { video ->
        video.folderTreeUri != LOCAL_MEDIA_STORE_TREE_URI ||
            video.uri in accessibleMediaStoreUris
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    AppDestination.entries.forEach { item ->
                        NavigationRailItem(
                            selected = destination == item,
                            onClick = { destinationName = item.name },
                            icon = {
                                Icon(
                                    painter = painterResource(item.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp),
                                )
                            },
                            label = { Text(item.label) },
                            alwaysShowLabel = true,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    DestinationContent(
                        destination = destination,
                        libraryTabName = libraryTabName,
                        onLibraryTabChange = { libraryTabName = it },
                        localMediaAccess = localMediaAccess,
                        isMediaScanInProgress = isMediaScanInProgress,
                        onRequestLocalMediaAccess = { showLocalMediaPermissionDialog = true },
                        onRefreshLocalMedia = { refreshLocalMedia(localMediaAccess) },
                        libraryStore = libraryStore,
                        hiddenMediaCount = libraryStore.loadHiddenMediaStoreUris().size,
                        onRestoreHiddenVideos = restoreHiddenLocalVideos,
                        onToggleFavorite = toggleFavorite,
                        library = visibleLibraryForUi,
                        folders = folders,
                        libraryNotice = libraryNotice,
                        folderScanProgress = folderScanProgress,
                        isFolderScanning = folderScanJob?.isActive == true,
                        queue = visibleQueueForUi,
                        selectedVideo = selectedVideo,
                        playbackError = playbackError,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onImportVideos = { videoPicker.launch(arrayOf("video/*")) },
                        onImportFolder = {
                            if (folderScanJob?.isActive != true) folderPicker.launch(null)
                        },
                        onCancelFolderScan = { folderScanJob?.cancel() },
                        onRemoveFolderSource = removeFolderSource,
                        onRescanFolder = rescanFolderSource,
                        onPlayVideo = playVideo,
                        onAddToQueue = addToQueue,
                        onAddVideosToQueue = addVideosToQueue,
                        onRemoveFromLibrary = removeFromLibrary,
                        onRemoveVideosFromLibrary = removeVideosFromLibrary,
                        onRemoveFromQueue = removeFromQueue,
                        onClearQueue = clearQueue,
                        player = player,
                        thumbnailLoader = thumbnailLoader,
                    )
                }
            }
        } else {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        AppDestination.entries.forEach { item ->
                            NavigationBarItem(
                                selected = destination == item,
                                onClick = { destinationName = item.name },
                                icon = {
                                    Icon(
                                        painter = painterResource(item.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp),
                                    )
                                },
                                label = { Text(item.label) },
                                alwaysShowLabel = true,
                            )
                        }
                    }
                },
            ) { contentPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                ) {
                    DestinationContent(
                        destination = destination,
                        libraryTabName = libraryTabName,
                        onLibraryTabChange = { libraryTabName = it },
                        localMediaAccess = localMediaAccess,
                        isMediaScanInProgress = isMediaScanInProgress,
                        onRequestLocalMediaAccess = { showLocalMediaPermissionDialog = true },
                        onRefreshLocalMedia = { refreshLocalMedia(localMediaAccess) },
                        libraryStore = libraryStore,
                        hiddenMediaCount = libraryStore.loadHiddenMediaStoreUris().size,
                        onRestoreHiddenVideos = restoreHiddenLocalVideos,
                        onToggleFavorite = toggleFavorite,
                        library = visibleLibraryForUi,
                        folders = folders,
                        libraryNotice = libraryNotice,
                        folderScanProgress = folderScanProgress,
                        isFolderScanning = folderScanJob?.isActive == true,
                        queue = visibleQueueForUi,
                        selectedVideo = selectedVideo,
                        playbackError = playbackError,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onImportVideos = { videoPicker.launch(arrayOf("video/*")) },
                        onImportFolder = {
                            if (folderScanJob?.isActive != true) folderPicker.launch(null)
                        },
                        onCancelFolderScan = { folderScanJob?.cancel() },
                        onRemoveFolderSource = removeFolderSource,
                        onRescanFolder = rescanFolderSource,
                        onPlayVideo = playVideo,
                        onAddToQueue = addToQueue,
                        onAddVideosToQueue = addVideosToQueue,
                        onRemoveFromLibrary = removeFromLibrary,
                        onRemoveVideosFromLibrary = removeVideosFromLibrary,
                        onRemoveFromQueue = removeFromQueue,
                        onClearQueue = clearQueue,
                        player = player,
                        thumbnailLoader = thumbnailLoader,
                    )
                }
            }
        }
    }
    if (showLocalMediaPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showLocalMediaPermissionDialog = false },
            title = { Text("Akses video pada peranti") },
            text = {
                Text(
                    "KVideo memerlukan kebenaran membaca video supaya koleksi Local Files boleh diimbas dan dipaparkan. KVideo hanya meminta akses video, bukan foto atau dokumen lain, dan tidak akan memadam atau mengubah fail asal. Android mungkin menawarkan akses kepada semua video atau video yang kau pilih sahaja.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocalMediaPermissionDialog = false
                        mediaPermissionLauncher.launch(localMediaPermissionRequest())
                    },
                ) {
                    Text("Teruskan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocalMediaPermissionDialog = false }) {
                    Text("Nanti")
                }
            },
        )
    }

}

@UnstableApi
@Composable
private fun DestinationContent(
    destination: AppDestination,
    libraryTabName: String,
    onLibraryTabChange: (String) -> Unit,
    localMediaAccess: LocalMediaAccess,
    isMediaScanInProgress: Boolean,
    onRequestLocalMediaAccess: () -> Unit,
    onRefreshLocalMedia: () -> Unit,
    libraryStore: LocalLibraryStore,
    hiddenMediaCount: Int,
    onRestoreHiddenVideos: () -> Unit,
    onToggleFavorite: (LocalVideo) -> Unit,
    library: List<LocalVideo>,
    folders: List<LocalFolder>,
    libraryNotice: String?,
    folderScanProgress: FolderScanProgress?,
    isFolderScanning: Boolean,
    thumbnailLoader: LocalVideoThumbnailLoader,
    queue: List<LocalVideo>,
    selectedVideo: LocalVideo?,
    playbackError: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onImportVideos: () -> Unit,
    onImportFolder: () -> Unit,
    onCancelFolderScan: () -> Unit,
    onRemoveFolderSource: (String) -> Unit,
    onRescanFolder: (String) -> Unit,
    onPlayVideo: (LocalVideo) -> Unit,
    onAddToQueue: (LocalVideo) -> Unit,
    onAddVideosToQueue: (List<LocalVideo>) -> Unit,
    onRemoveFromLibrary: (LocalVideo) -> Unit,
    onRemoveVideosFromLibrary: (List<LocalVideo>) -> Unit,
    onRemoveFromQueue: (LocalVideo) -> Unit,
    onClearQueue: () -> Unit,
    player: ExoPlayer,
) {
    when (destination) {
        AppDestination.LIBRARY -> LibraryScreen(
            libraryTabName = libraryTabName,
            onLibraryTabChange = onLibraryTabChange,
            localMediaAccess = localMediaAccess,
            isMediaScanInProgress = isMediaScanInProgress,
            onRequestLocalMediaAccess = onRequestLocalMediaAccess,
            onRefreshLocalMedia = onRefreshLocalMedia,
            libraryStore = libraryStore,
            hiddenMediaCount = hiddenMediaCount,
            onRestoreHiddenVideos = onRestoreHiddenVideos,
            onToggleFavorite = onToggleFavorite,
            library = library,
            folders = folders,
            libraryNotice = libraryNotice,
            folderScanProgress = folderScanProgress,
            isFolderScanning = isFolderScanning,
            selectedVideo = selectedVideo,
            playbackError = playbackError,
            searchQuery = searchQuery,
            onSearchChange = onSearchChange,
            onImportVideos = onImportVideos,
            onImportFolder = onImportFolder,
            onCancelFolderScan = onCancelFolderScan,
            onRemoveFolderSource = onRemoveFolderSource,
            onRescanFolder = onRescanFolder,
            onPlayVideo = onPlayVideo,
            onAddToQueue = onAddToQueue,
            onAddVideosToQueue = onAddVideosToQueue,
            onRemoveFromLibrary = onRemoveFromLibrary,
            onRemoveVideosFromLibrary = onRemoveVideosFromLibrary,
            player = player,
            thumbnailLoader = thumbnailLoader,
        )
        AppDestination.NETWORK -> NetworkScreen()
        AppDestination.QUEUE -> QueueScreen(
            queue = queue,
            onPlayVideo = onPlayVideo,
            onRemoveFromQueue = onRemoveFromQueue,
            onClearQueue = onClearQueue,
        )
        AppDestination.MORE -> MoreScreen()
    }
}

@UnstableApi
@Composable
private fun LibraryScreen(
    libraryTabName: String,
    onLibraryTabChange: (String) -> Unit,
    localMediaAccess: LocalMediaAccess,
    isMediaScanInProgress: Boolean,
    onRequestLocalMediaAccess: () -> Unit,
    onRefreshLocalMedia: () -> Unit,
    libraryStore: LocalLibraryStore,
    hiddenMediaCount: Int,
    onRestoreHiddenVideos: () -> Unit,
    onToggleFavorite: (LocalVideo) -> Unit,
    library: List<LocalVideo>,
    folders: List<LocalFolder>,
    libraryNotice: String?,
    folderScanProgress: FolderScanProgress?,
    isFolderScanning: Boolean,
    selectedVideo: LocalVideo?,
    playbackError: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onImportVideos: () -> Unit,
    onImportFolder: () -> Unit,
    onCancelFolderScan: () -> Unit,
    onRemoveFolderSource: (String) -> Unit,
    onRescanFolder: (String) -> Unit,
    onPlayVideo: (LocalVideo) -> Unit,
    onAddToQueue: (LocalVideo) -> Unit,
    onAddVideosToQueue: (List<LocalVideo>) -> Unit,
    onRemoveFromLibrary: (LocalVideo) -> Unit,
    onRemoveVideosFromLibrary: (List<LocalVideo>) -> Unit,
    player: ExoPlayer,
    thumbnailLoader: LocalVideoThumbnailLoader,
) {
    val context = LocalContext.current
    val savedViewPreferences = remember(libraryStore) { libraryStore.loadPreferences() }
    var filterName by rememberSaveable { mutableStateOf(savedViewPreferences.filterName) }
    var sortName by rememberSaveable { mutableStateOf(savedViewPreferences.sortName) }
    var layoutName by rememberSaveable { mutableStateOf(savedViewPreferences.layoutName) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var activeFolderId by rememberSaveable { mutableStateOf(savedViewPreferences.activeFolderId) }
    var folderToRemove by remember { mutableStateOf<LocalFolderEntry?>(null) }
    var videoToRemove by remember { mutableStateOf<LocalVideo?>(null) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkRemoveConfirmation by remember { mutableStateOf(false) }
    var detailsVideo by remember { mutableStateOf<LocalVideo?>(null) }

    val libraryTab = LibraryTab.entries.firstOrNull { it.name == libraryTabName }
        ?: LibraryTab.LOCAL_FILES
    val filter = LibraryFilter.entries.firstOrNull { it.name == filterName }
        ?: LibraryFilter.ALL
    val sort = LibrarySort.entries.firstOrNull { it.name == sortName }
        ?: LibrarySort.NAME
    val layout = LibraryLayout.entries.firstOrNull { it.name == layoutName }
        ?: LibraryLayout.LIST
    val folderEntries by remember(folders, library) {
        derivedStateOf {
            buildLocalFolderEntries(folders.toList(), library.toList())
        }
    }
    val activeFolder = folderEntries.firstOrNull { it.id == activeFolderId }
    val visibleFolders = if (filter == LibraryFilter.FOLDERS) {
        findVisibleLocalFolders(folderEntries, activeFolder).filter { folder ->
            searchQuery.isBlank() ||
                folder.displayName.contains(searchQuery.trim(), ignoreCase = true) ||
                folder.folderPath.contains(searchQuery.trim(), ignoreCase = true)
        }
    } else {
        emptyList()
    }
    val filteredVideos = if (filter == LibraryFilter.FOLDERS) {
        if (activeFolder == null) {
            emptyList()
        } else {
            filterLocalVideos(
                library.filter { video ->
                    video.folderTreeUri == activeFolder.treeUri &&
                        video.folderPath == activeFolder.folderPath
                },
                searchQuery,
            )
        }
    } else {
        filterLocalVideos(library, searchQuery, filter)
    }
    val effectiveSort = if (
        (filter == LibraryFilter.RECENT || filter == LibraryFilter.CONTINUE) &&
        sort == LibrarySort.NAME
    ) LibrarySort.RECENT else sort
    val visibleVideos = sortLocalVideos(filteredVideos, effectiveSort)
    val selectedVideos = visibleVideos.filter { it.uri in selectedUris }
    val showFolderIndex = filter == LibraryFilter.FOLDERS && activeFolder == null

    LaunchedEffect(searchQuery, filterName, activeFolderId) {
        selectedUris = emptySet()
        selectionMode = false
    }

    LaunchedEffect(activeFolderId, folderEntries) {
        if (activeFolderId != null && activeFolder == null) {
            activeFolderId = null
        }
    }

    LaunchedEffect(filterName, sortName, layoutName, activeFolderId) {
        val preferences = libraryStore.loadPreferences()
        libraryStore.savePreferences(
            preferences.copy(
                filterName = filterName,
                sortName = sortName,
                layoutName = layoutName,
                activeFolderId = activeFolderId,
            ),
        )
    }

    fun setSelection(uri: String, selected: Boolean) {
        selectedUris = if (selected) {
            selectedUris + uri
        } else {
            selectedUris - uri
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Library", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (libraryTab == LibraryTab.LOCAL_FILES) {
                        "${library.size} video tempatan"
                    } else {
                        "Koleksi video daripada Network"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (libraryTab == LibraryTab.LOCAL_FILES) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onImportVideos) {
                        Text("Video")
                    }
                    OutlinedButton(
                        onClick = onImportFolder,
                        enabled = !isFolderScanning,
                    ) {
                        Text("Folder")
                    }
                    TextButton(
                        enabled = !showFolderIndex,
                        onClick = {
                            selectionMode = !selectionMode
                            selectedUris = emptySet()
                        },
                    ) {
                        Text(if (selectionMode) "Batal" else "Pilih")
                    }
                }
            }
        }

        TabRow(
            selectedTabIndex = LibraryTab.entries.indexOf(libraryTab),
        ) {
            LibraryTab.entries.forEach { tab ->
                Tab(
                    selected = libraryTab == tab,
                    onClick = {
                        onLibraryTabChange(tab.name)
                        if (tab == LibraryTab.ONLINE) {
                            selectionMode = false
                            selectedUris = emptySet()
                            sortMenuExpanded = false
                        }
                    },
                    text = { Text(tab.label) },
                )
            }
        }

        if (libraryTab == LibraryTab.LOCAL_FILES) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = when (localMediaAccess) {
                            LocalMediaAccess.FULL -> "Akses semua video diaktifkan"
                            LocalMediaAccess.SELECTED -> "Akses video terpilih"
                            LocalMediaAccess.DENIED -> "Akses video belum diberi"
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = when (localMediaAccess) {
                            LocalMediaAccess.FULL ->
                                "KVideo boleh memaparkan video yang dikesan pada peranti."
                            LocalMediaAccess.SELECTED ->
                                "Hanya video yang dipilih melalui dialog Android akan dipaparkan. Kau boleh pilih semula akses bila-bila masa."
                            LocalMediaAccess.DENIED ->
                                "Benarkan akses video untuk mengimbas koleksi peranti. Import manual melalui pemilih Android masih tersedia."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isMediaScanInProgress) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Mengimbas video pada peranti…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (localMediaAccess == LocalMediaAccess.DENIED) {
                            Button(onClick = onRequestLocalMediaAccess) {
                                Text("Benarkan akses")
                            }
                            TextButton(
                                onClick = {
                                    val settingsIntent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    ).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    runCatching { context.startActivity(settingsIntent) }
                                },
                            ) {
                                Text("Tetapan")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRequestLocalMediaAccess,
                                enabled = !isMediaScanInProgress,
                            ) {
                                Text(
                                    if (localMediaAccess == LocalMediaAccess.SELECTED) {
                                        "Urus video terpilih"
                                    } else {
                                        "Urus akses"
                                    },
                                )
                            }
                            TextButton(
                                onClick = onRefreshLocalMedia,
                                enabled = !isMediaScanInProgress,
                            ) {
                                Text("Imbas semula")
                            }
                        }
                    }
                    if (hiddenMediaCount > 0) {
                        TextButton(
                            onClick = onRestoreHiddenVideos,
                            enabled = !isMediaScanInProgress,
                        ) {
                            Text("Pulihkan $hiddenMediaCount video tersembunyi")
                        }
                    }
                }
            }
        }

        if (libraryTab == LibraryTab.ONLINE) {
            OnlineLibraryEmptyState(
                modifier = Modifier.weight(1f),
            )
        } else {
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Cari video") },
            singleLine = true,
        )

        if (isFolderScanning) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = folderScanProgress?.let { progress ->
                        "Mengimbas: ${progress.directoriesVisited} folder, " +
                            "${progress.videosFound} video ditemui"
                    } ?: "Memulakan imbasan folder…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onCancelFolderScan) {
                    Text("Batal imbasan")
                }
            }
        }

        if (!libraryNotice.isNullOrBlank()) {
            Text(
                text = libraryNotice.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LibraryFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = {
                        filterName = option.name
                        activeFolderId = null
                        if (option == LibraryFilter.RECENT || option == LibraryFilter.CONTINUE) {
                            sortName = LibrarySort.RECENT.name
                        }
                    },
                    label = { Text(option.label) },
                )
            }
        }

        if (selectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${selectedVideos.size} dipilih",
                    style = MaterialTheme.typography.labelLarge,
                )
                TextButton(
                    onClick = { selectedUris = visibleVideos.mapTo(LinkedHashSet(), LocalVideo::uri) },
                ) {
                    Text("Pilih semua")
                }
                TextButton(
                    enabled = selectedVideos.isNotEmpty(),
                    onClick = {
                        onAddVideosToQueue(selectedVideos)
                        selectedUris = emptySet()
                        selectionMode = false
                    },
                ) {
                    Text("Queue")
                }
                TextButton(
                    enabled = selectedVideos.isNotEmpty(),
                    onClick = { showBulkRemoveConfirmation = true },
                ) {
                    Text("Buang")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box {
                TextButton(onClick = { sortMenuExpanded = true }) {
                    Text("Susun: ${sort.label}")
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                ) {
                    LibrarySort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                sortName = option.name
                                sortMenuExpanded = false
                            },
                        )
                    }
                }
            }
            TextButton(
                onClick = {
                    layoutName = if (layout == LibraryLayout.LIST) {
                        LibraryLayout.GRID.name
                    } else {
                        LibraryLayout.LIST.name
                    }
                },
            ) {
                Text(if (layout == LibraryLayout.LIST) "Grid" else "Senarai")
            }
        }

        if (selectedVideo != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Now playing", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = selectedVideo.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    VideoPlayerSurface(
                        player = player,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    )
                    if (playbackError != null) {
                        Text(
                            text = playbackError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        if (filter == LibraryFilter.FOLDERS && activeFolder != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { activeFolderId = null }) {
                    Text("All folders")
                }
                val pathSegments = activeFolder.folderPath
                    .split('/')
                    .filter(String::isNotBlank)
                pathSegments.forEachIndexed { index, segment ->
                    Text(
                        text = "›",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val breadcrumbPath = pathSegments
                        .take(index + 1)
                        .joinToString("/")
                    val breadcrumbFolder = folderEntries.firstOrNull { entry ->
                        entry.treeUri == activeFolder.treeUri &&
                            entry.folderPath == breadcrumbPath
                    }
                    TextButton(
                        onClick = { activeFolderId = breadcrumbFolder?.id },
                    ) {
                        Text(segment)
                    }
                }
            }
        }

        if (filter == LibraryFilter.FOLDERS) {
            when {
                showFolderIndex && visibleFolders.isEmpty() -> {
                    EmptyFoldersState(onImportFolder = onImportFolder)
                }

                activeFolder != null &&
                    visibleFolders.isEmpty() &&
                    visibleVideos.isEmpty() -> {
                    EmptyFolderContentsState(
                        folderName = activeFolder.displayName.substringAfterLast('/'),
                    )
                }

                layout == LibraryLayout.GRID -> {
                    LazyVerticalGrid(
                        modifier = Modifier.weight(1f),
                        columns = GridCells.Adaptive(minSize = 164.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (visibleFolders.isNotEmpty()) {
                            item(
                                key = "library-folder-heading",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                Text(
                                    text = if (activeFolder == null) "Folder sumber" else "Subfolder",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            items(
                                items = visibleFolders,
                                key = LocalFolderEntry::id,
                                span = { GridItemSpan(maxLineSpan) },
                            ) { folderEntry ->
                                FolderRow(
                                    folderPath = folderEntry,
                                    onOpen = { activeFolderId = folderEntry.id },
                                    onRescan = { onRescanFolder(folderEntry.treeUri) },
                                    onRemove = { folderToRemove = folderEntry },
                                    isScanning = isFolderScanning || isMediaScanInProgress,
                                )
                            }
                        }
                        if (visibleVideos.isNotEmpty()) {
                            item(
                                key = "library-folder-videos-heading",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                Text(
                                    text = "Video",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            items(
                                items = visibleVideos,
                                key = LocalVideo::uri,
                            ) { video ->
                                LocalVideoGridCard(
                                    video = video,
                                    isPlaying = selectedVideo?.uri == video.uri,
                                    onPlay = { onPlayVideo(video) },
                                    onQueue = { onAddToQueue(video) },
                                    onRemove = { videoToRemove = video },
                                    onDetails = { detailsVideo = video },
                                    isFavorite = video.isFavorite,
                                    onToggleFavorite = { onToggleFavorite(video) },
                                    selectionMode = selectionMode,
                                    isSelected = video.uri in selectedUris,
                                    onToggleSelection = { selected ->
                                        setSelection(video.uri, selected)
                                    },
                                    thumbnailLoader = thumbnailLoader,
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (visibleFolders.isNotEmpty()) {
                            item(key = "library-folder-heading") {
                                Text(
                                    text = if (activeFolder == null) "Folder sumber" else "Subfolder",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            items(
                                items = visibleFolders,
                                key = LocalFolderEntry::id,
                            ) { folderEntry ->
                                FolderRow(
                                    folderPath = folderEntry,
                                    onOpen = { activeFolderId = folderEntry.id },
                                    onRescan = { onRescanFolder(folderEntry.treeUri) },
                                    onRemove = { folderToRemove = folderEntry },
                                    isScanning = isFolderScanning || isMediaScanInProgress,
                                )
                            }
                        }
                        if (visibleVideos.isNotEmpty()) {
                            item(key = "library-folder-videos-heading") {
                                Text(
                                    text = "Video",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            items(
                                items = visibleVideos,
                                key = LocalVideo::uri,
                            ) { video ->
                                LocalVideoRow(
                                    video = video,
                                    isPlaying = selectedVideo?.uri == video.uri,
                                    onPlay = { onPlayVideo(video) },
                                    onQueue = { onAddToQueue(video) },
                                    onRemove = { videoToRemove = video },
                                    onDetails = { detailsVideo = video },
                                    isFavorite = video.isFavorite,
                                    onToggleFavorite = { onToggleFavorite(video) },
                                    selectionMode = selectionMode,
                                    isSelected = video.uri in selectedUris,
                                    onToggleSelection = { selected ->
                                        setSelection(video.uri, selected)
                                    },
                                    thumbnailLoader = thumbnailLoader,
                                )
                            }
                        }
                    }
                }
            }
        } else if (visibleVideos.isEmpty()) {
            EmptyLibraryState(
                hasVideos = library.isNotEmpty(),
                filter = filter,
                onImportVideos = onImportVideos,
                onImportFolder = onImportFolder,
            )
        } else if (layout == LibraryLayout.GRID) {
            LazyVerticalGrid(
                modifier = Modifier.weight(1f),
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = visibleVideos,
                    key = LocalVideo::uri,
                ) { video ->
                    LocalVideoGridCard(
                        video = video,
                        isPlaying = selectedVideo?.uri == video.uri,
                        onPlay = { onPlayVideo(video) },
                        onQueue = { onAddToQueue(video) },
                        onRemove = { videoToRemove = video },
                        onDetails = { detailsVideo = video },
                        isFavorite = video.isFavorite,
                        onToggleFavorite = { onToggleFavorite(video) },
                        selectionMode = selectionMode,
                        isSelected = video.uri in selectedUris,
                        onToggleSelection = { selected -> setSelection(video.uri, selected) },
                        thumbnailLoader = thumbnailLoader,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = visibleVideos,
                    key = LocalVideo::uri,
                ) { video ->
                    LocalVideoRow(
                        video = video,
                        isPlaying = selectedVideo?.uri == video.uri,
                        onPlay = { onPlayVideo(video) },
                        onQueue = { onAddToQueue(video) },
                        onRemove = { videoToRemove = video },
                        onDetails = { detailsVideo = video },
                        isFavorite = video.isFavorite,
                        onToggleFavorite = { onToggleFavorite(video) },
                        selectionMode = selectionMode,
                        isSelected = video.uri in selectedUris,
                        onToggleSelection = { selected -> setSelection(video.uri, selected) },
                        thumbnailLoader = thumbnailLoader,
                    )
                }
            }
        }
        }
    }

    detailsVideo?.let { video ->
        MediaDetailsDialog(
            video = video,
            onDismiss = { detailsVideo = null },
        )
    }

    videoToRemove?.let { video ->
        AlertDialog(
            onDismissRequest = { videoToRemove = null },
            title = { Text("Keluarkan video?") },
            text = {
                Text(
                    "${video.displayName} akan dikeluarkan daripada Library dan Queue sahaja. Fail asal dalam telefon tidak akan dipadam.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveFromLibrary(video)
                        videoToRemove = null
                    },
                ) {
                    Text("Keluarkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { videoToRemove = null }) {
                    Text("Batal")
                }
            },
        )
    }

    folderToRemove?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderToRemove = null },
            title = { Text("Keluarkan sumber folder?") },
            text = {
                Text(
                    "${folder.displayName} dan rekod video yang diimport daripada sumber ini akan dikeluarkan daripada KVideo. Fail asal dalam telefon tidak akan dipadam.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveFolderSource(folder.treeUri)
                        if (activeFolderId?.startsWith("${folder.treeUri}::") == true) {
                            activeFolderId = null
                        }
                        folderToRemove = null
                    },
                ) {
                    Text("Keluarkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToRemove = null }) {
                    Text("Batal")
                }
            },
        )
    }

    if (showBulkRemoveConfirmation) {
        AlertDialog(
            onDismissRequest = { showBulkRemoveConfirmation = false },
            title = { Text("Buang daripada Library?") },
            text = {
                Text(
                    "Sebanyak ${selectedVideos.size} rekod akan dikeluarkan daripada Library dan Queue. Fail asal dalam telefon tidak akan dipadam.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveVideosFromLibrary(selectedVideos)
                        selectedUris = emptySet()
                        selectionMode = false
                        showBulkRemoveConfirmation = false
                    },
                ) {
                    Text("Buang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkRemoveConfirmation = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun EmptyFolderContentsState(
    folderName: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = folderName,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Folder ini tiada video atau subfolder yang disokong.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OnlineLibraryEmptyState(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_nav_online),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = "Belum ada video online",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Video yang disimpan daripada tab Network akan dikumpulkan di sini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FolderRow(
    folderPath: LocalFolderEntry,
    onOpen: () -> Unit,
    onRescan: () -> Unit,
    onRemove: () -> Unit,
    isScanning: Boolean,
) {
    val context = LocalContext.current
    val isDeviceMediaSource = folderPath.treeUri == LOCAL_MEDIA_STORE_TREE_URI
    val hasPersistedAccess = if (isDeviceMediaSource) {
        getLocalMediaAccess(context) != LocalMediaAccess.DENIED
    } else {
        hasPersistedReadPermission(context, folderPath.treeUri)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(folderPath.displayName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${folderPath.videoCount} video",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (folderPath.isRoot && !hasPersistedAccess) {
                    Text(
                        text = if (isDeviceMediaSource) {
                            "Akses video perlu diberi semula"
                        } else {
                            "Akses perlu diberi semula"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpen) {
                    Text("Buka")
                }
                if (folderPath.isRoot) {
                    TextButton(
                        onClick = onRescan,
                        enabled = !isScanning,
                    ) {
                        Text(
                            when {
                                isDeviceMediaSource -> "Refresh"
                                hasPersistedAccess -> "Imbas"
                                else -> "Pilih semula"
                            },
                        )
                    }
                    if (!isDeviceMediaSource) {
                        TextButton(
                            onClick = onRemove,
                            enabled = !isScanning,
                        ) {
                            Text("Keluarkan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFoldersState(onImportFolder: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Belum ada folder", style = MaterialTheme.typography.titleLarge)
            Text(
                "Pilih satu folder untuk menambah video secara berkumpulan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onImportFolder) {
                Text("Pilih folder")
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    hasVideos: Boolean,
    filter: LibraryFilter,
    onImportVideos: () -> Unit,
    onImportFolder: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = when {
                    !hasVideos -> "Library masih kosong"
                    filter == LibraryFilter.RECENT -> "Belum ada video dimainkan"
                    filter == LibraryFilter.CONTINUE -> "Tiada video untuk disambung"
                    filter == LibraryFilter.FOLDERS -> "Folder ini tiada video"
                    else -> "Tiada video ditemui"
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (!hasVideos) {
                    "Benarkan akses untuk mengimbas video pada peranti, atau import video dan folder tertentu secara manual."
                } else {
                    "Cuba tukar kategori atau kata carian."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasVideos) {
                Button(
                    onClick = if (filter == LibraryFilter.FOLDERS) onImportFolder else onImportVideos,
                ) {
                    Text(if (filter == LibraryFilter.FOLDERS) "Pilih folder" else "Pilih video")
                }
            }
        }
    }
}

@Composable
private fun LocalVideoRow(
    video: LocalVideo,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onRemove: () -> Unit,
    onDetails: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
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
                    TextButton(onClick = onRemove) {
                        Text("Buang")
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalVideoGridCard(
    video: LocalVideo,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onRemove: () -> Unit,
    onDetails: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onQueue) { Text("Queue") }
                    TextButton(onClick = onToggleFavorite) {
                        Text(if (isFavorite) "★" else "☆")
                    }
                    TextButton(onClick = onRemove) { Text("Buang") }
                }
            }
        }
    }
}

@Composable
private fun MediaDetailsDialog(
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
                    "Folder",
                    video.folderPath.ifBlank { "Import secara berasingan" },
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
private fun VideoThumbnail(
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
private fun VideoMetadataLine(video: LocalVideo) {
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

private fun formatDuration(durationMs: Long): String {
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

@Composable
private fun NetworkScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Network", style = MaterialTheme.typography.headlineMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Network belum diaktifkan", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Tempat mencari dan membuka sumber video online akan dibina dalam fasa Network. Video yang disimpan daripada sini akan muncul dalam Library > Online.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QueueScreen(
    queue: List<LocalVideo>,
    onPlayVideo: (LocalVideo) -> Unit,
    onRemoveFromQueue: (LocalVideo) -> Unit,
    onClearQueue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Queue", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "${queue.size} item",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (queue.isNotEmpty()) {
                TextButton(onClick = onClearQueue) {
                    Text("Kosongkan")
                }
            }
        }

        if (queue.isEmpty()) {
            EmptyQueueState()
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(queue, key = LocalVideo::uri) { video ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                VideoMetadataLine(video)
                            }
                            TextButton(onClick = { onPlayVideo(video) }) {
                                Text("Main")
                            }
                            TextButton(onClick = { onRemoveFromQueue(video) }) {
                                Text("Buang")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyQueueState() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Text(
            text = "Queue kosong. Tambah video daripada Library menggunakan butang Queue.",
            modifier = Modifier.padding(20.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MoreScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("More", style = MaterialTheme.typography.headlineMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("KVideo", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Versi ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Player: AndroidX Media3 ExoPlayer",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Minimum Android: 7.0 (API 24)",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Text(
            text = "History, downloads dan settings akan ditambah selepas fungsi asas Library, playback dan sumber online stabil.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@UnstableApi
@Composable
private fun VideoPlayerSurface(
    player: ExoPlayer,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                this.player = player
                useController = true
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                keepScreenOn = true
            }
        },
        update = { playerView ->
            playerView.player = player
        },
    )
}

private fun hasPersistedReadPermission(
    context: Context,
    uriString: String,
): Boolean {
    return runCatching {
        context.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri.toString() == uriString && permission.isReadPermission
        }
    }.getOrDefault(false)
}

private fun releasePersistedReadPermission(context: Context, uriString: String) {
    runCatching {
        context.contentResolver.releasePersistableUriPermission(
            Uri.parse(uriString),
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }
}

private fun retainReadPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: SecurityException) {
        // Some document providers grant access only for the current session.
    } catch (_: IllegalArgumentException) {
        // The provider may not expose a persistable document permission.
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    val documentName = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameColumn >= 0 && cursor.moveToFirst()) {
                cursor.getString(nameColumn)
            } else {
                null
            }
        }
    }.getOrNull()

    return documentName
        ?.takeIf(String::isNotBlank)
        ?: uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.takeIf(String::isNotBlank)
        ?: "Video tempatan"
}
