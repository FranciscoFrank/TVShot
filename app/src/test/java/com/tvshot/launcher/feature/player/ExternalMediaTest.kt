package com.tvshot.launcher.feature.player

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class ExternalMediaTest {
    @Test
    fun fileVideoBecomesPath() {
        assertEquals(
            ExternalTarget.Video("/storage/usb/a b.mp4"),
            ExternalMedia.resolve("file", "/storage/usb/a b.mp4", "file:///storage/usb/a%20b.mp4", "video/mp4"),
        )
    }

    @Test
    fun contentAudioKeepsUri() {
        assertEquals(
            ExternalTarget.Audio("content://media/external/audio/media/7"),
            ExternalMedia.resolve("content", null, "content://media/external/audio/media/7", "audio/mpeg"),
        )
    }

    @Test
    fun httpStreamIsVideo() {
        assertEquals(
            ExternalTarget.Video("http://192.168.0.5:8200/MediaItems/12.mkv"),
            ExternalMedia.resolve("http", null, "http://192.168.0.5:8200/MediaItems/12.mkv", "video/x-matroska"),
        )
    }

    @Test
    fun mimeWithParametersAndCase() {
        assertEquals(
            ExternalTarget.Audio("/a/b.flac"),
            ExternalMedia.resolve("file", "/a/b.flac", null, "Audio/FLAC; charset=x"),
        )
    }

    @Test
    fun genericMimeFallsBackToExtension() {
        assertEquals(
            ExternalTarget.Video("/a/b.mkv"),
            ExternalMedia.resolve("file", "/a/b.mkv", null, "application/octet-stream"),
        )
        assertEquals(
            ExternalTarget.Audio("http://h/x/song.mp3?token=1"),
            ExternalMedia.resolve("http", null, "http://h/x/song.mp3?token=1", null),
        )
    }

    @Test
    fun unsupportedInputsGiveNull() {
        assertNull(ExternalMedia.resolve("ftp", null, "ftp://h/a.mp4", "video/mp4"))
        assertNull(ExternalMedia.resolve(null, null, null, "video/mp4"))
        assertNull(ExternalMedia.resolve("file", "", null, "video/mp4"))
        assertNull(ExternalMedia.resolve("file", "/a/b.txt", null, "text/plain"))
        assertNull(ExternalMedia.resolve("content", null, "content://x/1", "image/jpeg"))
    }

    @Test
    fun sourceNames() {
        assertEquals("b c.mp4", sourceName("/a/b c.mp4"))
        assertEquals("b c.mp4", sourceName("http://h/a/b%20c.mp4?x=1"))
        assertEquals("7", sourceName("content://media/external/audio/media/7"))
        assertEquals("a+b.mp4", sourceName("http://h/a+b.mp4"))
    }

    @Test
    fun sourceFolderLabels() {
        assertEquals(com.tvshot.launcher.core.i18n.UiText.Raw("192.168.0.5:8200"), sourceFolderLabel("http://192.168.0.5:8200/x/y.mkv"))
        assertEquals(com.tvshot.launcher.core.i18n.UiText.Empty, sourceFolderLabel("content://media/external/video/1"))
    }
}
