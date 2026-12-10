package com.lanzkila.kvideo.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.VideoLibrary

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.lanzkila.kvideo.data.local.LocalLibraryStore
import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.filterLocalVideos

private enum class AppDestination(
    val label: String,
    val icon: ImageVector,
) {
    LIBRARY("Library", Icons.Filled.VideoLibrary),
    ONLINE("Online", Icons.Filled.Explore),
    QUEUE("Queue", Icons.Filled.QueueMusic),
    MORE("More", Icons.Filled.MoreHoriz),
}

@UnstableApi
@Composable
fun KVideoApp(player: ExoPlayer) {
    val context = LocalContext.current
    val libraryStore = remember(context.applicationContext) {
        LocalLibraryStore(context.applicationContext)
    }
    val library = remember(libraryStore) {
        mutableStateListOf<LocalVideo>().apply {
            addAll(libraryStore.load())
        }
    }
    val queue = remember {
        mutableStateListOf<LocalVideo>()
    }

    var destinationName by rememberSaveable {
        mutableStateOf(AppDestination.LIBRARY.name)
    }
    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }
    var selectedVideo by remember {
        mutableStateOf<LocalVideo?>(null)
    }
    var playbackError by remember {
        mutableStateOf<String?>(null)
    }

    val destination = AppDestination.entries.firstOrNull {
        it.name == destinationName
    } ?: AppDestination.LIBRARY

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { selectedUris ->
        if (selectedUris.isEmpty()) {
            return@rememberLauncherForActivityResult
        }

        selectedUris.forEach { uri ->
            retainReadPermission(context, uri)
            val localVideo = LocalVideo(
                uri = uri.toString(),
                displayName = resolveDisplayName(context, uri),
            )
            if (library.none { it.uri == localVideo.uri }) {
                library.add(localVideo)
            }
        }

        libraryStore.save(library.toList())
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError =
                    "Video tidak dapat dimainkan. Format atau codec mungkin tidak disokong."
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }
        }

        player.addListener(listener)
        onDispose {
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
        player.setMediaItem(MediaItem.fromUri(Uri.parse(video.uri)))
        player.prepare()
        player.playWhenReady = true
    }

    BackHandler(enabled = destination != AppDestination.LIBRARY) {
        destinationName = AppDestination.LIBRARY.name
    }

    val playVideo: (LocalVideo) -> Unit = { video ->
        selectedVideo = video
        destinationName = AppDestination.LIBRARY.name
    }
    val addToQueue: (LocalVideo) -> Unit = { video ->
        if (queue.none { it.uri == video.uri }) {
            queue.add(video)
        }
    }
    val removeFromLibrary: (LocalVideo) -> Unit = { video ->
        library.removeAll { it.uri == video.uri }
        queue.removeAll { it.uri == video.uri }
        libraryStore.save(library.toList())
        if (selectedVideo?.uri == video.uri) {
            selectedVideo = null
        }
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
                                    imageVector = item.icon,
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
                        library = library,
                        queue = queue,
                        selectedVideo = selectedVideo,
                        playbackError = playbackError,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onImportVideos = { videoPicker.launch(arrayOf("video/*")) },
                        onPlayVideo = playVideo,
                        onAddToQueue = addToQueue,
                        onRemoveFromLibrary = removeFromLibrary,
                        onRemoveFromQueue = { video -> queue.removeAll { it.uri == video.uri } },
                        onClearQueue = { queue.clear() },
                        player = player,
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
                                        imageVector = item.icon,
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
                        library = library,
                        queue = queue,
                        selectedVideo = selectedVideo,
                        playbackError = playbackError,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onImportVideos = { videoPicker.launch(arrayOf("video/*")) },
                        onPlayVideo = playVideo,
                        onAddToQueue = addToQueue,
                        onRemoveFromLibrary = removeFromLibrary,
                        onRemoveFromQueue = { video -> queue.removeAll { it.uri == video.uri } },
                        onClearQueue = { queue.clear() },
                        player = player,
                    )
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun DestinationContent(
    destination: AppDestination,
    library: List<LocalVideo>,
    queue: List<LocalVideo>,
    selectedVideo: LocalVideo?,
    playbackError: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onImportVideos: () -> Unit,
    onPlayVideo: (LocalVideo) -> Unit,
    onAddToQueue: (LocalVideo) -> Unit,
    onRemoveFromLibrary: (LocalVideo) -> Unit,
    onRemoveFromQueue: (LocalVideo) -> Unit,
    onClearQueue: () -> Unit,
    player: ExoPlayer,
) {
    when (destination) {
        AppDestination.LIBRARY -> LibraryScreen(
            library = library,
            selectedVideo = selectedVideo,
            playbackError = playbackError,
            searchQuery = searchQuery,
            onSearchChange = onSearchChange,
            onImportVideos = onImportVideos,
            onPlayVideo = onPlayVideo,
            onAddToQueue = onAddToQueue,
            onRemoveFromLibrary = onRemoveFromLibrary,
            player = player,
        )
        AppDestination.ONLINE -> OnlineScreen()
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
    library: List<LocalVideo>,
    selectedVideo: LocalVideo?,
    playbackError: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onImportVideos: () -> Unit,
    onPlayVideo: (LocalVideo) -> Unit,
    onAddToQueue: (LocalVideo) -> Unit,
    onRemoveFromLibrary: (LocalVideo) -> Unit,
    player: ExoPlayer,
) {
    val filteredVideos = filterLocalVideos(library, searchQuery)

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
                    text = "${library.size} video tempatan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onImportVideos) {
                Text("Import")
            }
        }

        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Cari video") },
            singleLine = true,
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
                    TextButton(onClick = onImportVideos) {
                        Text("Tambah video lain")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (filteredVideos.isEmpty()) {
                item(key = "library-empty") {
                    EmptyLibraryState(
                        hasVideos = library.isNotEmpty(),
                        onImportVideos = onImportVideos,
                    )
                }
            } else {
                items(
                    items = filteredVideos,
                    key = LocalVideo::uri,
                ) { video ->
                    LocalVideoRow(
                        video = video,
                        isPlaying = selectedVideo?.uri == video.uri,
                        onPlay = { onPlayVideo(video) },
                        onQueue = { onAddToQueue(video) },
                        onRemove = { onRemoveFromLibrary(video) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    hasVideos: Boolean,
    onImportVideos: () -> Unit,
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
                text = if (hasVideos) "Tiada video ditemui" else "Library masih kosong",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (hasVideos) {
                    "Cuba kata carian yang lain."
                } else {
                    "Import video daripada telefon. KVideo hanya membaca fail yang kau pilih."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasVideos) {
                Button(onClick = onImportVideos) {
                    Text("Pilih video")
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
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = video.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (isPlaying) {
                Text(
                    text = "Sedang dimainkan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onPlay) {
                    Text(if (isPlaying) "Main semula" else "Main")
                }
                OutlinedButton(onClick = onQueue) {
                    Text("Queue")
                }
                TextButton(onClick = onRemove) {
                    Text("Buang")
                }
            }
        }
    }
}

@Composable
private fun OnlineScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Online", style = MaterialTheme.typography.headlineMedium)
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
                Text("Sumber online belum diaktifkan", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Bahagian ini disediakan untuk URL video langsung, HLS/DASH dan sumber yang disokong. Resolver online akan dibina dalam fasa G4. Buat masa ini, Library menyokong video tempatan secara offline.",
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
                            Text(
                                text = video.displayName,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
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
