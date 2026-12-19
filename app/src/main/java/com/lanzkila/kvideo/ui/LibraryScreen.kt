package com.lanzkila.kvideo.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import kotlinx.coroutines.launch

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
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.ALL.name) }
    var sortName by rememberSaveable { mutableStateOf(savedViewPreferences.sortName) }
    var layoutName by rememberSaveable { mutableStateOf(savedViewPreferences.layoutName) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var addMenuExpanded by remember { mutableStateOf(false) }
    var searchPopupExpanded by rememberSaveable { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var activeFolderId by rememberSaveable { mutableStateOf(savedViewPreferences.activeFolderId) }
    var folderToRemove by remember { mutableStateOf<LocalFolderEntry?>(null) }
    var videoToRemove by remember { mutableStateOf<LocalVideo?>(null) }
    var videoToDeletePermanently by remember { mutableStateOf<LocalVideo?>(null) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkRemoveConfirmation by remember { mutableStateOf(false) }
    var detailsVideo by remember { mutableStateOf<LocalVideo?>(null) }
    var onlineCardNotice by remember { mutableStateOf<String?>(null) }
    val localListState = rememberLazyListState()
    val localGridState = rememberLazyGridState()
    val canPullRefresh = localMediaAccess != LocalMediaAccess.DENIED &&
        !isMediaScanInProgress && !isFolderScanning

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

    LaunchedEffect(Unit) {
        filterName = LibraryFilter.ALL.name
    }

    LaunchedEffect(searchPopupExpanded) {
        if (searchPopupExpanded) {
            withFrameNanos { }
            searchFocusRequester.requestFocus()
        }
    }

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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("Library", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = if (libraryTab == LibraryTab.LOCAL_FILES) {
                        "${library.size} video dalam koleksi"
                    } else {
                        "Koleksi video daripada Network"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (libraryTab == LibraryTab.LOCAL_FILES) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(
                            onClick = { addMenuExpanded = true },
                            modifier = Modifier.semantics {
                                contentDescription = "Tambah video atau folder"
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add_media),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        DropdownMenu(
                            expanded = addMenuExpanded,
                            onDismissRequest = { addMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Tambah video") },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_add_video),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    addMenuExpanded = false
                                    onImportVideos()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Tambah folder") },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_create_new_folder),
                                        contentDescription = null,
                                    )
                                },
                                enabled = !isFolderScanning && !isMediaScanInProgress,
                                onClick = {
                                    addMenuExpanded = false
                                    onImportFolder()
                                },
                            )
                        }
                    }

                    IconButton(
                        onClick = { searchPopupExpanded = true },
                        modifier = Modifier.semantics {
                            contentDescription = "Cari video"
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = {
                            selectionMode = !selectionMode
                            selectedUris = emptySet()
                        },
                        enabled = !showFolderIndex,
                        modifier = Modifier.semantics {
                            contentDescription = if (selectionMode) {
                                "Tamatkan pemilihan video"
                            } else {
                                "Pilih video"
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(
                                if (selectionMode) R.drawable.ic_close else R.drawable.ic_select_items,
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        if (libraryTab == LibraryTab.LOCAL_FILES && searchPopupExpanded) {
            Dialog(
                onDismissRequest = {
                    searchPopupExpanded = false
                },
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Cari dalam Local Files",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IconButton(
                                onClick = {
                                    searchPopupExpanded = false
                                                },
                                modifier = Modifier.semantics {
                                    contentDescription = "Tutup carian"
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = null,
                                )
                            }
                        }
                        OutlinedTextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester),
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            label = null,
                            placeholder = { Text("Cari video atau folder") },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.semantics {
                                            contentDescription = "Kosongkan carian"
                                        },
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_close),
                                            contentDescription = null,
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                        )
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
                            addMenuExpanded = false
                            searchPopupExpanded = false
                                }
                    },
                    text = { Text(tab.label) },
                )
            }
        }

        if (libraryTab == LibraryTab.LOCAL_FILES && localMediaAccess == LocalMediaAccess.DENIED) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (localMediaAccess == LocalMediaAccess.DENIED) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.48f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info_outline),
                            contentDescription = null,
                            tint = if (localMediaAccess == LocalMediaAccess.DENIED) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(22.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = when (localMediaAccess) {
                                    LocalMediaAccess.FULL -> "Akses semua video aktif"
                                    LocalMediaAccess.SELECTED -> "Akses video terpilih"
                                    LocalMediaAccess.DENIED -> "Akses video belum diberi"
                                },
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = when (localMediaAccess) {
                                    LocalMediaAccess.FULL ->
                                        "Video peranti akan disegerakkan ke Local Files."
                                    LocalMediaAccess.SELECTED ->
                                        "Hanya video yang dibenarkan Android akan dipaparkan."
                                    LocalMediaAccess.DENIED ->
                                        "Import manual masih boleh digunakan tanpa akses MediaStore."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (isMediaScanInProgress) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Mengimbas video peranti…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                        }
                        if (hiddenMediaCount > 0) {
                            TextButton(
                                onClick = onRestoreHiddenVideos,
                                enabled = !isMediaScanInProgress,
                            ) {
                                Text("Pulihkan $hiddenMediaCount video")
                            }
                        }
                    }
                }
            }
        }

        if (libraryTab == LibraryTab.ONLINE) {
            OnlineLibraryEmptyState(
                modifier = Modifier.weight(1f),
                actionNotice = onlineCardNotice,
                onPreviewAction = { onlineCardNotice = it },
            )
        } else {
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Text(
                    text = libraryNotice.orEmpty(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.bodySmall,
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

        LocalFilesViewControls(
            sort = sort,
            layout = layout,
            sortMenuExpanded = sortMenuExpanded,
            onOpenSortMenu = { sortMenuExpanded = true },
            onDismissSortMenu = { sortMenuExpanded = false },
            onSortSelected = {
                sortName = it.name
                sortMenuExpanded = false
            },
            onLayoutSelected = { layoutName = it.name },
        )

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
                    LocalFilesListViewport(
                        state = localListState,
                        modifier = Modifier.weight(1f),
                        isRefreshing = isMediaScanInProgress,
                        refreshEnabled = canPullRefresh,
                        onRefresh = onRefreshLocalMedia,
                    ) {
                        item(key = "empty-folder-index") {
                            EmptyFoldersState(
                                modifier = Modifier.fillMaxWidth(),
                                onImportFolder = onImportFolder,
                            )
                        }
                    }
                }

                activeFolder != null &&
                    visibleFolders.isEmpty() &&
                    visibleVideos.isEmpty() -> {
                    LocalFilesListViewport(
                        state = localListState,
                        modifier = Modifier.weight(1f),
                        isRefreshing = isMediaScanInProgress,
                        refreshEnabled = canPullRefresh,
                        onRefresh = onRefreshLocalMedia,
                    ) {
                        item(key = "empty-folder-contents") {
                            EmptyFolderContentsState(
                                modifier = Modifier.fillMaxWidth(),
                                folderName = activeFolder.displayName.substringAfterLast('/'),
                            )
                        }
                    }
                }

                layout == LibraryLayout.GRID -> {
                    LocalFilesGridViewport(
                        state = localGridState,
                        modifier = Modifier.weight(1f),
                        isRefreshing = isMediaScanInProgress,
                        refreshEnabled = canPullRefresh,
                        onRefresh = onRefreshLocalMedia,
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
                                    onDeletePermanently = { videoToDeletePermanently = video },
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
                    LocalFilesListViewport(
                        state = localListState,
                        modifier = Modifier.weight(1f),
                        isRefreshing = isMediaScanInProgress,
                        refreshEnabled = canPullRefresh,
                        onRefresh = onRefreshLocalMedia,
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
                                    onDeletePermanently = { videoToDeletePermanently = video },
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
            LocalFilesListViewport(
                state = localListState,
                modifier = Modifier.weight(1f),
                isRefreshing = isMediaScanInProgress,
                refreshEnabled = canPullRefresh,
                onRefresh = onRefreshLocalMedia,
            ) {
                item(key = "library-empty-state") {
                    EmptyLibraryState(
                        modifier = Modifier.fillMaxWidth(),
                        hasVideos = library.isNotEmpty(),
                        filter = filter,
                        onOpenAddMenu = { addMenuExpanded = true },
                        onResetView = {
                            filterName = LibraryFilter.ALL.name
                            activeFolderId = null
                            onSearchChange("")
                        },
                    )
                }
            }
        } else if (layout == LibraryLayout.GRID) {
            LocalFilesGridViewport(
                state = localGridState,
                modifier = Modifier.weight(1f),
                isRefreshing = isMediaScanInProgress,
                refreshEnabled = canPullRefresh,
                onRefresh = onRefreshLocalMedia,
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
                        onDeletePermanently = { videoToDeletePermanently = video },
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
            LocalFilesListViewport(
                state = localListState,
                modifier = Modifier.weight(1f),
                isRefreshing = isMediaScanInProgress,
                refreshEnabled = canPullRefresh,
                onRefresh = onRefreshLocalMedia,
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
                        onDeletePermanently = { videoToDeletePermanently = video },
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

    videoToDeletePermanently?.let { video ->
        AlertDialog(
            onDismissRequest = { videoToDeletePermanently = null },
            title = { Text("Padam fail dari peranti?") },
            text = {
                Text(
                    "\"${video.displayName}\" akan dipadam secara kekal daripada storan peranti. Tindakan ini tidak boleh dibuat asal. Android mungkin meminta pengesahan tambahan.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePermanently(video)
                        videoToDeletePermanently = null
                    },
                ) {
                    Text("Padam permanent", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { videoToDeletePermanently = null }) {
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
    modifier: Modifier = Modifier,
    folderName: String,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_video_thumbnail_placeholder),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = folderName,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Folder ini belum mempunyai video atau subfolder yang disokong.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LocalFilesViewControls(
    sort: LibrarySort,
    layout: LibraryLayout,
    sortMenuExpanded: Boolean,
    onOpenSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSortSelected: (LibrarySort) -> Unit,
    onLayoutSelected: (LibraryLayout) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            IconButton(
                onClick = onOpenSortMenu,
                modifier = Modifier.semantics {
                    contentDescription = "Susun video mengikut ${sort.label}"
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_library_sort),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            DropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = onDismissSortMenu,
            ) {
                LibrarySort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = { onSortSelected(option) },
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (layout == LibraryLayout.GRID) {
            FilledTonalIconButton(
                onClick = { onLayoutSelected(LibraryLayout.GRID) },
                modifier = Modifier.semantics {
                    contentDescription = "Paparan grid dipilih"
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_library_grid),
                    contentDescription = null,
                )
            }
        } else {
            IconButton(
                onClick = { onLayoutSelected(LibraryLayout.GRID) },
                modifier = Modifier.semantics {
                    contentDescription = "Tukar kepada paparan grid"
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_library_grid),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (layout == LibraryLayout.LIST) {
            FilledTonalIconButton(
                onClick = { onLayoutSelected(LibraryLayout.LIST) },
                modifier = Modifier.semantics {
                    contentDescription = "Paparan senarai dipilih"
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_library_list),
                    contentDescription = null,
                )
            }
        } else {
            IconButton(
                onClick = { onLayoutSelected(LibraryLayout.LIST) },
                modifier = Modifier.semantics {
                    contentDescription = "Tukar kepada paparan senarai"
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_library_list),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LocalFilesBackToTopFab(
    visible: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    if (visible) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.semantics {
                contentDescription = "Kembali ke atas"
            },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back_to_top),
                contentDescription = null,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocalFilesListViewport(
    state: LazyListState,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    refreshEnabled: Boolean,
    onRefresh: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val showBackToTop by remember(state) {
        derivedStateOf {
            state.firstVisibleItemIndex > 0 ||
                state.firstVisibleItemScrollOffset > 240
        }
    }
    val scope = rememberCoroutineScope()

    Box(modifier = modifier) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            enabled = refreshEnabled,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }

        LocalFilesBackToTopFab(
            visible = showBackToTop,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            onClick = {
                scope.launch { state.animateScrollToItem(0) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocalFilesGridViewport(
    state: LazyGridState,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    refreshEnabled: Boolean,
    onRefresh: () -> Unit,
    content: LazyGridScope.() -> Unit,
) {
    val showBackToTop by remember(state) {
        derivedStateOf {
            state.firstVisibleItemIndex > 0 ||
                state.firstVisibleItemScrollOffset > 240
        }
    }
    val scope = rememberCoroutineScope()

    Box(modifier = modifier) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            enabled = refreshEnabled,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyVerticalGrid(
                state = state,
                modifier = Modifier.fillMaxSize(),
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }

        LocalFilesBackToTopFab(
            visible = showBackToTop,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            onClick = {
                scope.launch { state.animateScrollToItem(0) }
            },
        )
    }
}

@Composable
private fun OnlineLibraryEmptyState(
    modifier: Modifier = Modifier,
    actionNotice: String?,
    onPreviewAction: (String) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_online),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(42.dp),
                )
                Text(
                    text = "Belum ada video online",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Video yang disimpan daripada Network akan muncul di sini. Network dan enjin muat turun belum diaktifkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Pratonton kad Online",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Contoh susun atur sahaja. Data ini bukan video sebenar yang disimpan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OnlineLibraryVideoCard(
            title = "Contoh tajuk video online",
            creator = "Nama saluran · YouTube",
            sourceLabel = "YOUTUBE",
            metadata = "Pratonton reka bentuk · bukan item sebenar",
            durationLabel = "12:34",
            onPlay = {
                onPreviewAction(
                    "Pratonton sahaja: tindakan Main akan disambungkan apabila sumber Network tersedia.",
                )
            },
            onQueue = {
                onPreviewAction(
                    "Pratonton sahaja: Queue online belum disambungkan kepada sumber Network.",
                )
            },
            onDownload = {
                onPreviewAction(
                    "Butang Download sudah disediakan pada kad Online. Muat turun sebenar memerlukan enjin Network.",
                )
            },
        )

        actionNotice?.let { notice ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = notice,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
private fun EmptyFoldersState(
    modifier: Modifier = Modifier,
    onImportFolder: () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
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
                painter = painterResource(R.drawable.ic_info_outline),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
            Text("Belum ada folder", style = MaterialTheme.typography.titleLarge)
            Text(
                "Pilih folder untuk mengumpulkan video dan subfolder daripada satu lokasi.",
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
    modifier: Modifier = Modifier,
    hasVideos: Boolean,
    filter: LibraryFilter,
    onOpenAddMenu: () -> Unit,
    onResetView: () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_video_thumbnail_placeholder),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(52.dp),
            )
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
                    "Import video atau folder, atau benarkan akses MediaStore untuk mengimbas koleksi peranti."
                } else {
                    "Cuba kata carian lain atau pulihkan paparan kepada semua video."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (!hasVideos) {
                Button(onClick = onOpenAddMenu) {
                    Text("Tambah media")
                }
            } else {
                OutlinedButton(onClick = onResetView) {
                    Text("Papar semua video")
                }
            }
        }
    }
}
