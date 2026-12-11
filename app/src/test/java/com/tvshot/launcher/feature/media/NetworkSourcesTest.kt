package com.tvshot.launcher.feature.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSourcesTest {
    @Test
    fun `media center appears only when installed`() {
        assertTrue(NetworkSources.list(setOf("x")).isEmpty())
        val list = NetworkSources.list(setOf(NetworkSources.MEDIA_CENTER))
        assertEquals(listOf("Медіацентр"), list.map { it.name })
        assertEquals(NetworkSources.MEDIA_CENTER, NetworkSources.packageOf(list[0].id))
    }

    @Test
    fun `non app ids have no package`() {
        assertNull(NetworkSources.packageOf("smb1"))
    }

    @Test
    fun `protocols are distinct and joined`() {
        val s = listOf(NetworkSource("a", "A", "DLNA"), NetworkSource("b", "B", "DLNA"), NetworkSource("c", "C", "SMB"))
        assertEquals("DLNA · SMB", NetworkSources.protocols(s))
    }
}
