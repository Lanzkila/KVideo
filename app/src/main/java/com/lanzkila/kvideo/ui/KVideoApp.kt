package com.lanzkila.kvideo.ui

import android.Manifest
import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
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
import com.lanzkila.kvideo.model.LocalFolder
import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_ROOT
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_TREE_URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val destinationStateHolder = rememberSaveableStateHolder()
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
    var pendingPermanentDelete by remember {
        mutableStateOf<LocalVideo?>(null)
    }
    var retryPermanentDelete by remember {
        mutableStateOf(false)
    }
    var retryAfterDeleteConsent by remember {
        mutableStateOf(false)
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

                libraryNotice = if (result.wasTruncated) {
                    "Imbasan mencapai had keselamatan; rekod lama dikekalkan."
                } else {
                    null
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

    fun completePermanentDelete(video: LocalVideo) {
        if (pendingPermanentDelete?.uri == video.uri) {
            pendingPermanentDelete = null
        }
        retryAfterDeleteConsent = false
        library.removeAll { it.uri == video.uri }
        queue.removeAll { it.uri == video.uri }
        libraryStore.save(library.toList())
        libraryStore.saveQueue(queue.toList())
        libraryStore.saveHiddenMediaStoreUris(
            libraryStore.loadHiddenMediaStoreUris() - video.uri,
        )
        if (selectedVideo?.uri == video.uri) {
            selectedVideo = null
        }
        if (video.folderTreeUri.isBlank()) {
            releasePersistedReadPermission(context, video.uri)
        }
        libraryNotice = "${video.displayName} dipadam secara kekal daripada peranti."
        if (
            video.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI &&
            localMediaAccess != LocalMediaAccess.DENIED
        ) {
            refreshLocalMedia(localMediaAccess)
        }
    }

    val permanentDeleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val video = pendingPermanentDelete
        if (result.resultCode == Activity.RESULT_OK && video != null) {
            if (retryAfterDeleteConsent) {
                retryAfterDeleteConsent = false
                retryPermanentDelete = true
            } else {
                completePermanentDelete(video)
                pendingPermanentDelete = null
            }
        } else {
            pendingPermanentDelete = null
            retryAfterDeleteConsent = false
            if (video != null) {
                libraryNotice = "Pemadaman dibatalkan. Fail asal tidak diubah."
            }
        }
    }

    val legacyWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingPermanentDelete != null) {
            retryPermanentDelete = true
        } else {
            pendingPermanentDelete = null
            libraryNotice = "Kebenaran memadam fail tidak diberikan."
        }
    }

    fun deletePermanently(video: LocalVideo) {
        val uri = runCatching { Uri.parse(video.uri) }.getOrNull()
        if (uri == null || uri.scheme != "content") {
            libraryNotice = "Lokasi fail ini tidak menyokong pemadaman terus."
            return
        }

        val isMediaStoreVideo = video.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI ||
            uri.authority == "media"

        val isLocalDocument = uri.authority in setOf(
            "com.android.externalstorage.documents",
            "com.android.providers.media.documents",
            "com.android.providers.downloads.documents",
        )
        if (!isMediaStoreVideo && !isLocalDocument) {
            libraryNotice = "Pemadaman kekal hanya disokong untuk fail storan peranti, bukan sumber awan."
            return
        }

        if (
            isMediaStoreVideo &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            pendingPermanentDelete = video
            retryAfterDeleteConsent = false
            legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }

        coroutineScope.launch {
            try {
                if (isMediaStoreVideo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intentSender = withContext(Dispatchers.IO) {
                        MediaStore.createDeleteRequest(
                            context.contentResolver,
                            listOf(uri),
                        ).intentSender
                    }
                    pendingPermanentDelete = video
                    retryAfterDeleteConsent = false
                    permanentDeleteConsentLauncher.launch(
                        IntentSenderRequest.Builder(intentSender).build(),
                    )
                    return@launch
                }

                val deleted = withContext(Dispatchers.IO) {
                    if (DocumentsContract.isDocumentUri(context, uri)) {
                        DocumentsContract.deleteDocument(context.contentResolver, uri)
                    } else {
                        context.contentResolver.delete(uri, null, null) > 0
                    }
                }

                if (deleted) {
                    completePermanentDelete(video)
                } else {
                    libraryNotice = "Penyedia fail tidak berjaya memadam video ini."
                }
            } catch (recoverable: RecoverableSecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    pendingPermanentDelete = video
                    retryAfterDeleteConsent = true
                    permanentDeleteConsentLauncher.launch(
                        IntentSenderRequest.Builder(
                            recoverable.userAction.actionIntent.intentSender,
                        ).build(),
                    )
                } else {
                    libraryNotice = "Android tidak memberi kebenaran memadam fail ini."
                }
            } catch (_: SecurityException) {
                libraryNotice = "Akses tulis untuk fail ini tiada atau telah ditarik balik."
            } catch (_: Exception) {
                libraryNotice = "Video tidak dapat dipadam. Semak sama ada sumber menyokong pemadaman."
            }
        }
    }

    LaunchedEffect(retryPermanentDelete) {
        if (retryPermanentDelete) {
            retryPermanentDelete = false
            pendingPermanentDelete?.let(::deletePermanently)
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
            libraryNotice = "Akses video diterima. Mengimbas Local Files…"
            refreshLocalMedia(updatedAccess)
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
        val accessChanged = currentAccess != localMediaAccess
        localMediaAccess = currentAccess

        if (currentAccess == LocalMediaAccess.DENIED) {
            accessibleMediaStoreUris = emptySet()
            mediaScanJob?.cancel()
            if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI) {
                selectedVideo = null
            }
        } else {
            if (accessChanged) {
                accessibleMediaStoreUris = emptySet()
                if (selectedVideo?.folderTreeUri == LOCAL_MEDIA_STORE_TREE_URI) {
                    selectedVideo = null
                }
            }
            if (
                destinationName == AppDestination.LIBRARY.name &&
                libraryTabName == LibraryTab.LOCAL_FILES.name ||
                destinationName == AppDestination.QUEUE.name
            ) {
                refreshLocalMedia(currentAccess)
            }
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
    val shareVideos: (List<LocalVideo>) -> Unit = { videos ->
        val uniqueVideos = videos.distinctBy(LocalVideo::uri)
        val shareUris = uniqueVideos.mapNotNull { video ->
            runCatching { Uri.parse(video.uri) }.getOrNull()
        }
        if (shareUris.isEmpty()) {
            libraryNotice = "Tiada video yang boleh dikongsi."
        } else {
            val mimeTypes = uniqueVideos.mapNotNull(LocalVideo::mimeType).distinct()
            val shareIntent = if (shareUris.size == 1) {
                Intent(Intent.ACTION_SEND)
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE)
            }.apply {
                type = mimeTypes.singleOrNull() ?: "video/*"
                if (shareUris.size == 1) {
                    putExtra(Intent.EXTRA_STREAM, shareUris.first())
                } else {
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(shareUris))
                }
                clipData = ClipData.newUri(
                    context.contentResolver,
                    uniqueVideos.first().displayName,
                    shareUris.first(),
                ).apply {
                    shareUris.drop(1).forEach { uri ->
                        addItem(ClipData.Item(uri))
                    }
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            runCatching {
                context.startActivity(Intent.createChooser(shareIntent, "Kongsi video"))
            }.onFailure {
                libraryNotice = "Tiada aplikasi yang tersedia untuk berkongsi video."
            }
        }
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
                    destinationStateHolder.SaveableStateProvider(destination.name) {
                        DestinationContent(
                        destination = destination,
                        libraryTabName = libraryTabName,
                        onLibraryTabChange = { libraryTabName = it },
                        localMediaAccess = localMediaAccess,
                        isMediaScanInProgress = isMediaScanInProgress,
                        onRequestLocalMediaAccess = { showLocalMediaPermissionDialog = true },
                        onRefreshLocalMedia = { refreshLocalMedia(localMediaAccess) },
                        onDeletePermanently = ::deletePermanently,
                        libraryStore = libraryStore,
                        hiddenMediaCount = libraryStore.loadHiddenMediaStoreUris().size,
                        onRestoreHiddenVideos = restoreHiddenLocalVideos,
                        onToggleFavorite = toggleFavorite,
                        onShareVideos = shareVideos,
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
                    destinationStateHolder.SaveableStateProvider(destination.name) {
                        DestinationContent(
                        destination = destination,
                        libraryTabName = libraryTabName,
                        onLibraryTabChange = { libraryTabName = it },
                        localMediaAccess = localMediaAccess,
                        isMediaScanInProgress = isMediaScanInProgress,
                        onRequestLocalMediaAccess = { showLocalMediaPermissionDialog = true },
                        onRefreshLocalMedia = { refreshLocalMedia(localMediaAccess) },
                        onDeletePermanently = ::deletePermanently,
                        libraryStore = libraryStore,
                        hiddenMediaCount = libraryStore.loadHiddenMediaStoreUris().size,
                        onRestoreHiddenVideos = restoreHiddenLocalVideos,
                        onToggleFavorite = toggleFavorite,
                        onShareVideos = shareVideos,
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
    }
    if (showLocalMediaPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showLocalMediaPermissionDialog = false },
            title = { Text("Akses video pada peranti") },
            text = {
                Text(
                    "KVideo memerlukan kebenaran membaca video supaya koleksi Local Files boleh diimbas dan dipaparkan. KVideo hanya meminta akses video, bukan foto atau dokumen lain. Imbasan dan tindakan Keluarkan daripada Library tidak mengubah fail asal. Fail hanya dipadam jika kau memilih Padam permanent dari peranti dan mengesahkan tindakan itu.",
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
    onDeletePermanently: (LocalVideo) -> Unit,
    libraryStore: LocalLibraryStore,
    hiddenMediaCount: Int,
    onRestoreHiddenVideos: () -> Unit,
    onToggleFavorite: (LocalVideo) -> Unit,
    onShareVideos: (List<LocalVideo>) -> Unit,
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
            onDeletePermanently = onDeletePermanently,
            libraryStore = libraryStore,
            hiddenMediaCount = hiddenMediaCount,
            onRestoreHiddenVideos = onRestoreHiddenVideos,
            onToggleFavorite = onToggleFavorite,
            onShareVideos = onShareVideos,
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
            thumbnailLoader = thumbnailLoader,
        )
        AppDestination.MORE -> MoreScreen()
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
    thumbnailLoader: LocalVideoThumbnailLoader,
) {
    var showClearConfirmation by remember { mutableStateOf(false) }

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
                Text("Queue", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${queue.size} video menunggu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (queue.isNotEmpty()) {
                TextButton(onClick = { showClearConfirmation = true }) {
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
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                items(queue, key = LocalVideo::uri) { video ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VideoThumbnail(
                                video = video,
                                loader = thumbnailLoader,
                                modifier = Modifier
                                    .size(width = 104.dp, height = 70.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = video.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                VideoMetadataLine(video)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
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
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Kosongkan Queue?") },
            text = {
                Text("Semua ${queue.size} item akan dikeluarkan daripada Queue. Fail dalam Library tidak akan dipadam.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearQueue()
                        showClearConfirmation = false
                    },
                ) {
                    Text("Kosongkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun EmptyQueueState() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_nav_queue),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
            Text("Queue masih kosong", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Tambah video daripada Local Files menggunakan tindakan Queue.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
internal fun VideoPlayerSurface(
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

internal fun hasPersistedReadPermission(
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
        val uri = Uri.parse(uriString)
        val permission = context.contentResolver.persistedUriPermissions.firstOrNull {
            it.uri == uri
        } ?: return@runCatching
        var flags = 0
        if (permission.isReadPermission) {
            flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        if (permission.isWritePermission) {
            flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        }
        if (flags != 0) {
            context.contentResolver.releasePersistableUriPermission(uri, flags)
        }
    }
}

private fun retainReadPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    } catch (_: SecurityException) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    } catch (_: IllegalArgumentException) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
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
