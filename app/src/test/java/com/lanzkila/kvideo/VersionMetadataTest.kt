package com.lanzkila.kvideo

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionMetadataTest {
    @Test
    fun generatedBuildConfigUsesTheSingleVersionSource() {
        assertEquals("0.1.0-alpha.1", BuildConfig.VERSION_NAME)
        assertEquals(1_000_110, BuildConfig.VERSION_CODE)
    }
}
