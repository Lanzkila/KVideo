package com.lanzkila.kvideo

import com.lanzkila.kvideo.data.local.buildLocalMediaFolderPath
import com.lanzkila.kvideo.model.LOCAL_MEDIA_STORE_ROOT
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaStoreScannerTest {
    @Test
    fun emptyRelativePathMapsToDeviceRoot() {
        assertEquals(
            LOCAL_MEDIA_STORE_ROOT,
            buildLocalMediaFolderPath(""),
        )
    }

    @Test
    fun relativePathIsNormalizedAndKeptUnderDeviceRoot() {
        assertEquals(
            "$LOCAL_MEDIA_STORE_ROOT/Movies/Series/Season 1",
            buildLocalMediaFolderPath("/Movies/Series/Season 1/"),
        )
    }

    @Test
    fun windowsSeparatorsAreNormalized() {
        assertEquals(
            "$LOCAL_MEDIA_STORE_ROOT/DCIM/Camera",
            buildLocalMediaFolderPath("DCIM\\\\Camera\\\\"),
        )
    }
}
