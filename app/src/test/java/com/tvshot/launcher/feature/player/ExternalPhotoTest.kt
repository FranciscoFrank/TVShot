package com.tvshot.launcher.feature.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalPhotoTest {
    @Test fun filePathKeepsSiblings() {
        assertEquals(
            ExternalPhoto.File("/mnt/usb/a/b.jpg"),
            ExternalPhotos.resolve("file", "/mnt/usb/a/b.jpg", "file:///mnt/usb/a/b.jpg", "image/jpeg"),
        )
    }

    @Test fun contentUriStaysString() {
        assertEquals(
            ExternalPhoto.Content("content://x/1"),
            ExternalPhotos.resolve("content", null, "content://x/1", "image/png"),
        )
    }

    @Test fun heicIsUnsupportedByMimeOrExtension() {
        assertEquals(ExternalPhoto.Unsupported, ExternalPhotos.resolve("file", "/a/b.HEIC", null, "image/*"))
        assertEquals(ExternalPhoto.Unsupported, ExternalPhotos.resolve("content", null, "content://x/1", "image/heif"))
    }

    @Test fun extensionFallbackWhenMimeIsGeneric() {
        assertEquals(ExternalPhoto.File("/a/b.webp"), ExternalPhotos.resolve("file", "/a/b.webp", null, "application/octet-stream"))
        assertEquals(ExternalPhoto.File("/a/b.bmp"), ExternalPhotos.resolve("file", "/a/b.bmp", null, null))
    }

    @Test fun nonImagesAndOtherSchemesAreRejected() {
        assertNull(ExternalPhotos.resolve("file", "/a/b.mp4", null, "video/mp4"))
        assertNull(ExternalPhotos.resolve("http", null, "http://x/a.jpg", "image/jpeg"))
        assertNull(ExternalPhotos.resolve("file", "", null, "image/jpeg"))
        assertNull(ExternalPhotos.resolve("file", "/a/b.txt", null, null))
    }
}
