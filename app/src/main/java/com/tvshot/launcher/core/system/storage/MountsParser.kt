package com.tvshot.launcher.core.system.storage

import java.io.File

/** Рядок `/proc/mounts`, який стосується знімного носія. */
data class MountEntry(val device: String, val mountPoint: String, val fsType: String) {
    /** Ідентифікатор тому: остання частина шляху (`XXXX-XXXX`). */
    val volumeId: String get() = mountPoint.substringAfterLast('/')
}

enum class VolumeKind { Usb, Sd }

/** Чисте розбирання `/proc/mounts` без доступу до системи (тестується на JVM). */
object MountsParser {
    private val fsTypes = setOf("vfat", "exfat", "ntfs", "fuseblk", "fuse", "sdcardfs", "ext4", "texfat")
    private val roots = listOf("/storage/", "/mnt/media_rw/")
    private val ignoredIds = setOf("emulated", "self", "sdcard0", "sdcard1_internal")

    /** Усі змонтовані знімні томи, без дублікатів: шлях `/storage/..` має пріоритет над `/mnt/media_rw/..`. */
    fun parse(text: String): List<MountEntry> {
        val byId = LinkedHashMap<String, MountEntry>()
        for (line in text.lineSequence()) {
            val parts = line.trim().split(' ', '\t').filter { it.isNotEmpty() }
            if (parts.size < 3) continue
            val (device, mountPoint, fs) = parts
            if (fs !in fsTypes) continue
            if (roots.none { mountPoint.startsWith(it) }) continue
            val id = mountPoint.substringAfterLast('/')
            if (id.isEmpty() || id in ignoredIds || mountPoint.contains("/emulated")) continue
            // Вкладені точки на кшталт /storage/XXXX/Android/obb не беремо.
            if (mountPoint.removePrefix(roots.first { mountPoint.startsWith(it) }).contains('/')) continue
            val old = byId[id]
            // fuse/sdcardfs-запис не має блочного пристрою: беремо його з сирого запису.
            val dev = if (device.startsWith("/dev/block/")) device else old?.device ?: device
            val entry = MountEntry(dev, mountPoint, fs)
            if (old == null || (!old.mountPoint.startsWith("/storage/") && mountPoint.startsWith("/storage/"))) {
                byId[id] = entry
            }
        }
        return byId.values.toList()
    }

    /** Мажор блочного пристрою `public:8,1` → 8 (sd*, USB) чи 179 (mmcblk, SD-картка). */
    fun guessKind(device: String): VolumeKind {
        if (device.contains("mmcblk")) return VolumeKind.Sd
        val major = Regex("""public:(\d+),""").find(device)?.groupValues?.get(1)?.toIntOrNull()
        return if (major == 179) VolumeKind.Sd else VolumeKind.Usb
    }

    /** `/storage/ABCD-1234/Android/data/pkg/files` → `/storage/ABCD-1234`; `null`, якщо шлях не такий. */
    fun rootOfFilesDir(dir: File, packageName: String): File? {
        val marker = "/Android/data/$packageName"
        val p = dir.path.replace('\\', '/')
        val i = p.indexOf(marker)
        return if (i > 0) File(p.substring(0, i)) else null
    }
}
