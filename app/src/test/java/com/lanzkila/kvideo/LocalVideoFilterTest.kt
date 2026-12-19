package com.lanzkila.kvideo

import com.lanzkila.kvideo.model.LibraryFilter
import com.lanzkila.kvideo.model.LibrarySort
import com.lanzkila.kvideo.model.LocalFolder
import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.buildLocalFolderEntries
import com.lanzkila.kvideo.model.findVisibleLocalFolders
import com.lanzkila.kvideo.model.filterLocalVideos
import com.lanzkila.kvideo.model.sortLocalVideos
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoFilterTest {
    private val videos = listOf(
        LocalVideo(
            uri = "content://video/1",
            displayName = "Movie One.mp4",
            sizeBytes = 1_000L,
            durationMs = 90_000L,
        ),
        LocalVideo(
            uri = "content://video/2",
            displayName = "Travel Clip.mkv",
            sizeBytes = 3_000L,
            durationMs = 180_000L,
            lastPlayedAtMs = 200L,
            resumePositionMs = 35_000L,
            folderPath = "Movies/Series",
            folderTreeUri = "content://tree/movies",
        ),
        LocalVideo(
            uri = "content://video/3",
            displayName = "Anime Episode.mp4",
            sizeBytes = 2_000L,
            durationMs = 1_200_000L,
            lastPlayedAtMs = 300L,
        ),
    )

    @Test
    fun emptyQueryReturnsAllVideosInOriginalOrder() {
        assertEquals(videos, filterLocalVideos(videos, ""))
        assertEquals(videos, filterLocalVideos(videos, "   "))
    }

    @Test
    fun queryMatchesDisplayNameWithoutCaseSensitivity() {
        assertEquals(
            listOf(videos[2]),
            filterLocalVideos(videos, "ANIME"),
        )
    }

    @Test
    fun queryIsTrimmedBeforeMatching() {
        assertEquals(
            listOf(videos[1]),
            filterLocalVideos(videos, "  travel  "),
        )
    }

    @Test
    fun recentFilterReturnsOnlyPlayedVideos() {
        assertEquals(
            listOf(videos[1], videos[2]),
            filterLocalVideos(videos, "", LibraryFilter.RECENT),
        )
    }

    @Test
    fun continueFilterReturnsVideosWithValidResumePosition() {
        assertEquals(
            listOf(videos[1]),
            filterLocalVideos(videos, "", LibraryFilter.CONTINUE),
        )
    }

    @Test
    fun sortBySizeAndDurationReturnsDescendingOrder() {
        assertEquals(
            listOf(videos[1], videos[2], videos[0]),
            sortLocalVideos(videos, LibrarySort.SIZE),
        )
        assertEquals(
            listOf(videos[2], videos[1], videos[0]),
            sortLocalVideos(videos, LibrarySort.DURATION),
        )
    }

    @Test
    fun foldersFilterReturnsOnlyVideosImportedFromFolderTrees() {
        assertEquals(
            listOf(videos[1]),
            filterLocalVideos(videos, "", LibraryFilter.FOLDERS),
        )
    }

    @Test
    fun folderEntriesKeepIdenticalFolderNamesFromSeparateSourcesDistinct() {
        val folders = listOf(
            LocalFolder("content://tree/one", "Movies"),
            LocalFolder("content://tree/two", "Movies"),
        )
        val sourceVideos = listOf(
            videos[1].copy(folderTreeUri = "content://tree/one"),
            videos[1].copy(
                uri = "content://video/4",
                displayName = "Another Series.mkv",
                folderTreeUri = "content://tree/two",
                folderPath = "Movies/Series",
            ),
        )

        val entries = buildLocalFolderEntries(folders, sourceVideos)

        assertEquals(2, entries.count { it.isRoot })
        assertEquals(setOf(1), entries.filter { it.isRoot }.map { it.videoCount }.toSet())
        assertEquals(
            setOf("Movies (1)/Series", "Movies (2)/Series"),
            entries.filter { !it.isRoot }.map { it.displayName }.toSet(),
        )
        assertEquals(
            setOf("content://tree/one", "content://tree/two"),
            entries.filter { it.isRoot }.map { it.treeUri }.toSet(),
        )
    }

    @Test
    fun recentSortPutsMostRecentlyPlayedFirst() {
        val entries = listOf(
            videos[0].copy(lastPlayedAtMs = 100L),
            videos[1].copy(lastPlayedAtMs = 300L),
            videos[2].copy(lastPlayedAtMs = 200L),
        )

        assertEquals(
            listOf(entries[1], entries[2], entries[0]),
            sortLocalVideos(entries, LibrarySort.RECENT),
        )
    }

    @Test
    fun nameSortUsesUriAsDeterministicTieBreaker() {
        val entries = listOf(
            LocalVideo(uri = "content://video/z", displayName = "Same title"),
            LocalVideo(uri = "content://video/a", displayName = "Same title"),
        )

        assertEquals(
            listOf(entries[1], entries[0]),
            sortLocalVideos(entries, LibrarySort.NAME),
        )
    }

    @Test
    fun sizeSortUsesNameAsDeterministicTieBreaker() {
        val entries = listOf(
            LocalVideo(uri = "video-1", displayName = "Zulu", sizeBytes = 500L),
            LocalVideo(uri = "video-2", displayName = "Alpha", sizeBytes = 500L),
        )

        assertEquals(
            listOf(entries[1], entries[0]),
            sortLocalVideos(entries, LibrarySort.SIZE),
        )
    }

    @Test
    fun folderIndexShowsOnlyRootSources() {
        val entries = listOf(
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree-a::Movies",
                treeUri = "tree-a",
                folderPath = "Movies",
                displayName = "Movies",
                videoCount = 3,
                isRoot = true,
            ),
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree-a::Movies/Series",
                treeUri = "tree-a",
                folderPath = "Movies/Series",
                displayName = "Movies/Series",
                videoCount = 2,
                isRoot = false,
            ),
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree-b::Pictures",
                treeUri = "tree-b",
                folderPath = "Pictures",
                displayName = "Pictures",
                videoCount = 0,
                isRoot = true,
            ),
        )

        assertEquals(
            listOf("Movies", "Pictures"),
            findVisibleLocalFolders(entries, null).map { it.displayName },
        )
    }

    @Test
    fun nestedFolderShowsOnlyImmediateChildrenFromSameSource() {
        val root = com.lanzkila.kvideo.model.LocalFolderEntry(
            id = "tree-a::Movies",
            treeUri = "tree-a",
            folderPath = "Movies",
            displayName = "Movies",
            videoCount = 4,
            isRoot = true,
        )
        val entries = listOf(
            root,
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree-a::Movies/Series",
                treeUri = "tree-a",
                folderPath = "Movies/Series",
                displayName = "Movies/Series",
                videoCount = 3,
                isRoot = false,
            ),
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree-a::Movies/Series/Season 1",
                treeUri = "tree-a",
                folderPath = "Movies/Series/Season 1",
                displayName = "Movies/Series/Season 1",
                videoCount = 2,
                isRoot = false,
            ),
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree-a::Movies/Trailers",
                treeUri = "tree-a",
                folderPath = "Movies/Trailers",
                displayName = "Movies/Trailers",
                videoCount = 1,
                isRoot = false,
            ),
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree-b::Movies/Series",
                treeUri = "tree-b",
                folderPath = "Movies/Series",
                displayName = "Movies/Series",
                videoCount = 9,
                isRoot = false,
            ),
        )

        assertEquals(
            setOf("Movies/Series", "Movies/Trailers"),
            findVisibleLocalFolders(entries, root).map { it.folderPath }.toSet(),
        )
    }

    @Test
    fun visibleFolderNamesUseOnlyTheirCurrentLevelName() {
        val root = com.lanzkila.kvideo.model.LocalFolderEntry(
            id = "tree::Movies",
            treeUri = "tree",
            folderPath = "Movies",
            displayName = "Movies",
            videoCount = 5,
            isRoot = true,
        )
        val children = listOf(
            root,
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree::Movies/Series",
                treeUri = "tree",
                folderPath = "Movies/Series",
                displayName = "Movies/Series",
                videoCount = 3,
                isRoot = false,
            ),
            com.lanzkila.kvideo.model.LocalFolderEntry(
                id = "tree::Movies/Series/Season 1",
                treeUri = "tree",
                folderPath = "Movies/Series/Season 1",
                displayName = "Movies/Series/Season 1",
                videoCount = 2,
                isRoot = false,
            ),
        )

        assertEquals(
            listOf("Series"),
            findVisibleLocalFolders(children, root).map { it.displayName },
        )
    }

    @Test
    fun folderEntryCountsAreAggregatedOncePerParentPath() {
        val folder = LocalFolder("tree", "Movies")
        val entries = buildLocalFolderEntries(
            folders = listOf(folder),
            videos = listOf(
                LocalVideo(
                    uri = "video-1",
                    displayName = "Episode 1",
                    folderPath = "Movies/Series/Season 1",
                    folderTreeUri = "tree",
                ),
                LocalVideo(
                    uri = "video-2",
                    displayName = "Episode 2",
                    folderPath = "Movies/Series/Season 1",
                    folderTreeUri = "tree",
                ),
                LocalVideo(
                    uri = "video-3",
                    displayName = "Trailer",
                    folderPath = "Movies/Trailers",
                    folderTreeUri = "tree",
                ),
            ),
        )

        assertEquals(3, entries.single { it.isRoot }.videoCount)
        assertEquals(2, entries.single { it.folderPath == "Movies/Series" }.videoCount)
        assertEquals(2, entries.single { it.folderPath == "Movies/Series/Season 1" }.videoCount)
        assertEquals(1, entries.single { it.folderPath == "Movies/Trailers" }.videoCount)
    }

    @Test
    fun queryMatchesFolderPathAndMimeType() {
        assertEquals(
            listOf(videos[1]),
            filterLocalVideos(videos, "Series"),
        )
        val videosWithMimeType = videos.mapIndexed { index, video ->
            if (index == 0) video.copy(mimeType = "video/mp4") else video
        }
        assertEquals(
            listOf(videos[0].copy(mimeType = "video/mp4")),
            filterLocalVideos(videosWithMimeType, "VIDEO/MP4"),
        )
    }

    @Test
    fun favoritesFilterReturnsOnlySavedVideos() {
        val saved = videos.mapIndexed { index, video ->
            if (index == 1) video.copy(isFavorite = true) else video
        }
        assertEquals(
            listOf(videos[1].copy(isFavorite = true)),
            filterLocalVideos(saved, "", LibraryFilter.FAVORITES),
        )
    }

    @Test
    fun addedDateSortReturnsNewestFirstAndStableNames() {
        val entries = listOf(
            videos[0].copy(addedAtMs = 100L),
            videos[1].copy(addedAtMs = 200L),
            videos[2].copy(addedAtMs = 200L),
        )
        assertEquals(
            listOf(entries[2], entries[1], entries[0]),
            sortLocalVideos(entries, LibrarySort.ADDED),
        )
    }

    @Test
    fun unmatchedQueryReturnsEmptyList() {
        assertEquals(emptyList<LocalVideo>(), filterLocalVideos(videos, "missing"))
    }
}
