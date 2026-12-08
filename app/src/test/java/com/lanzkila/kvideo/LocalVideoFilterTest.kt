package com.lanzkila.kvideo

import com.lanzkila.kvideo.model.LocalVideo
import com.lanzkila.kvideo.model.filterLocalVideos
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoFilterTest {
    private val videos = listOf(
        LocalVideo("content://video/1", "Movie One.mp4"),
        LocalVideo("content://video/2", "Travel Clip.mkv"),
        LocalVideo("content://video/3", "Anime Episode.mp4"),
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
    fun unmatchedQueryReturnsEmptyList() {
        assertEquals(emptyList<LocalVideo>(), filterLocalVideos(videos, "missing"))
    }
}
