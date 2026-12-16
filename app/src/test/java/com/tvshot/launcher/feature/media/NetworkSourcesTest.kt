package com.tvshot.launcher.feature.media

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSourcesTest {
    @Test
    fun `media center appears only when installed`() {
        assertTrue(NetworkSources.list(setOf("x")).isEmpty())
        val list = NetworkSources.list(setOf(NetworkSources.MEDIA_CENTER))
        assertEquals(listOf(UiText.res(R.string.media_network_media_center)), list.map { it.name })
        assertEquals(NetworkSources.MEDIA_CENTER, NetworkSources.packageOf(list[0].id))
    }

    @Test
    fun `non app ids have no package`() {
        assertNull(NetworkSources.packageOf("smb1"))
    }

    @Test
    fun `protocols are distinct and joined`() {
        val s = listOf(NetworkSource("a", UiText.Raw("A"), "DLNA"), NetworkSource("b", UiText.Raw("B"), "DLNA"), NetworkSource("c", UiText.Raw("C"), "SMB"))
        assertEquals("DLNA · SMB", NetworkSources.protocols(s))
    }
}
