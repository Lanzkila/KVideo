package com.lanzkila.kvideo.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.lanzkila.kvideo.R
import com.lanzkila.kvideo.data.local.FolderScanProgress
import com.lanzkila.kvideo.data.local.LocalLibraryStore
import com.lanzkila.kvideo.data.local.LocalMediaAccess
import com.lanzkila.kvideo.data.local.LocalVideoThumbnailLoader
import com.lanzkila.kvideo.data.local.getLocalMediaAccess
import com.lanzkila.kvideo.model.LibraryFilter
import com.lanzkila.kvideo.model.LibraryLayout
import com.lanzkila.kvideo.model.LibrarySort
import com.lanzkila.kvideo.model.LocalFolder
import com.lanzkila.kvideo.model.LocalFolderEntry
import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_TREE_URI
import com.lanzkila.kvideo.model.buildLocalFolderEntries
import com.lanzkila.kvideo.model.filterLocalVideos
import com.lanzkila.kvideo.model.findVisibleLocalFolders
import com.lanzkila.kvideo.model.sortLocalVideos

internal enum class LibraryTab(val label: String) {
    LOCAL_FILES("Local Files"),
    ONLINE("Online"),
}

@UnstableApi
@Composable
internal fun LibraryScreen(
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
    onShareVideos: (List<LocalVideo>) -> Unit,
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
    val localListState = rememberLazyListState()
    val localGridState = rememberLazyGridState()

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
    val displayedVideoCount = if (filter == LibraryFilter.FOLDERS) {
        if (activeFolder == null) {
            visibleFolders.sumOf(LocalFolderEntry::videoCount)
        } else {
            visibleVideos.size + visibleFolders.sumOf(LocalFolderEntry::videoCount)
        }
    } else {
        visibleVideos.size
    }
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

    LaunchedEffect(filterName, activeFolderId, layoutName) {
        localListState.scrollToItem(0)
        localGridState.scrollToItem(0)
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
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column {
                Text("Library", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (libraryTab == LibraryTab.LOCAL_FILES) {
                        "${displayedVideoCount} video dipaparkan"
                    } else {
                        "Koleksi video daripada Network"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (libraryTab == LibraryTab.LOCAL_FILES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = onImportVideos,
                    ) {
                        Text("Tambah video")
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = onImportFolder,
                        enabled = !isFolderScanning && !isMediaScanInProgress,
                    ) {
                        Text("Tambah folder")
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
            label = { Text("Cari nama, folder atau format") },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    TextButton(onClick = { onSearchChange("") }) {
                        Text("Padam")
                    }
                }
            },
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
                    onClick = {
                        onShareVideos(selectedVideos)
                        selectedUris = emptySet()
                        selectionMode = false
                    },
                ) {
                    Text("Kongsi")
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
                        state = localGridState,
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
                                    onShare = { onShareVideos(listOf(video)) },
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
                        state = localListState,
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
                                    onShare = { onShareVideos(listOf(video)) },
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
                state = localGridState,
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
                        onShare = { onShareVideos(listOf(video)) },
                        selectionMode = selectionMode,
                        isSelected = video.uri in selectedUris,
                        onToggleSelection = { selected -> setSelection(video.uri, selected) },
                        thumbnailLoader = thumbnailLoader,
                    )
                }
            }
        } else {
            LazyColumn(
                state = localListState,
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
                        onShare = { onShareVideos(listOf(video)) },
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
                    filter == LibraryFilter.FAVORITES -> "Belum ada video disimpan"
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


