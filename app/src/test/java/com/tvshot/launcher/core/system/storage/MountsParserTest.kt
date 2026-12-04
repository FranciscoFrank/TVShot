package com.tvshot.launcher.core.system.storage

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MountsParserTest {
    private val sample = """
        rootfs / rootfs ro,seclabel,relatime 0 0
        /dev/block/mmcblk0p20 /data ext4 rw,seclabel,nosuid,nodev,noatime 0 0
        /data/media /mnt/shell/emulated sdcardfs rw,nosuid,nodev,relatime 0 0
        /data/media /storage/emulated/0 sdcardfs rw,nosuid,nodev 0 0
        /dev/block/vold/public:8,1 /mnt/media_rw/1A2B-3C4D vfat rw,dirsync,nosuid,nodev,noexec,noatime,uid=1023,gid=1023 0 0
        /mnt/media_rw/1A2B-3C4D /storage/1A2B-3C4D sdcardfs rw,nosuid,nodev,relatime 0 0
        /dev/block/vold/public:179,1 /mnt/media_rw/5E6F-7A8B exfat rw,nosuid 0 0
        /dev/fuse /storage/5E6F-7A8B fuse rw,nosuid,nodev,relatime,user_id=1023 0 0
        /mnt/media_rw/1A2B-3C4D /storage/1A2B-3C4D/Android/obb sdcardfs rw 0 0
    """.trimIndent()

    @Test fun picksRemovableVolumesOnly() {
        val ids = MountsParser.parse(sample).map { it.volumeId }
        assertEquals(listOf("1A2B-3C4D", "5E6F-7A8B"), ids)
    }

    @Test fun prefersStoragePathOverMediaRw() {
        val e = MountsParser.parse(sample).first()
        assertEquals("/storage/1A2B-3C4D", e.mountPoint)
    }

    @Test fun onlyMediaRwStillListed() {
        val r = MountsParser.parse("/dev/block/vold/public:8,1 /mnt/media_rw/AAAA-0000 ntfs rw 0 0")
        assertEquals("/mnt/media_rw/AAAA-0000", r.single().mountPoint)
    }

    @Test fun ignoresGarbage() {
        assertTrue(MountsParser.parse("").isEmpty())
        assertTrue(MountsParser.parse("short line").isEmpty())
    }

    @Test fun guessesKindFromBlockMajor() {
        assertEquals(VolumeKind.Usb, MountsParser.guessKind("/dev/block/vold/public:8,1"))
        assertEquals(VolumeKind.Sd, MountsParser.guessKind("/dev/block/vold/public:179,1"))
        assertEquals(VolumeKind.Sd, MountsParser.guessKind("/dev/block/mmcblk1p1"))
        assertEquals(VolumeKind.Usb, MountsParser.guessKind("/dev/fuse"))
    }

    @Test fun stripsFilesDirSuffix() {
        val root = MountsParser.rootOfFilesDir(File("/storage/1A2B-3C4D/Android/data/com.tvshot.launcher/files"), "com.tvshot.launcher")
        assertEquals("/storage/1A2B-3C4D", root?.path?.replace(java.io.File.separatorChar, '/'))
        assertNull(MountsParser.rootOfFilesDir(File("/data/x"), "com.tvshot.launcher"))
    }

    @Test fun mergeDedupesAndAddsFilesDirOnly() {
        val mounts = MountsParser.parse(sample)
        val merged = mergeRoots(mounts, listOf(File("/storage/1A2B-3C4D"), File("/storage/ZZZZ-1111")))
        assertEquals(listOf("1A2B-3C4D", "5E6F-7A8B", "ZZZZ-1111"), merged.map { it.first.name })
        assertEquals(VolumeKind.Sd, merged[1].second)
    }

    @Test fun permissionDecision() {
        assertEquals(StoragePermissionState.Granted, decideStoragePermission(true, true, false))
        assertEquals(StoragePermissionState.NotAsked, decideStoragePermission(false, false, false))
        assertEquals(StoragePermissionState.DeniedCanAsk, decideStoragePermission(false, true, true))
        assertEquals(StoragePermissionState.DeniedPermanently, decideStoragePermission(false, true, false))
    }

    @Test fun lowSpace() {
        assertTrue(isLowSpace(499L * 1024 * 1024))
        assertTrue(!isLowSpace(LOW_SPACE_BYTES))
        assertTrue(!isLowSpace(-1))
    }
}
