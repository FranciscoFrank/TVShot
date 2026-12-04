package com.tvshot.launcher.core.system.storage

import java.io.File

/** Змонтований знімний том. [label] = `null`, якщо назву отримати не вдалося. */
data class StorageVolume(
    val id: String,
    val root: File,
    val kind: VolumeKind,
    val label: String?,
    val totalBytes: Long,
    val freeBytes: Long,
)

/** Внутрішня пам'ять показується попередженням, коли вільно менше 500 МБ (LN-9.6). */
const val LOW_SPACE_BYTES: Long = 500L * 1024 * 1024

fun isLowSpace(freeBytes: Long, thresholdBytes: Long = LOW_SPACE_BYTES): Boolean =
    freeBytes in 0 until thresholdBytes

/** Об'єднує змонтовані томи й корені з `getExternalFilesDirs`; перші мають пріоритет, без дублікатів за id. */
internal fun mergeRoots(mounts: List<MountEntry>, filesDirRoots: List<File>): List<Pair<File, VolumeKind>> {
    val out = LinkedHashMap<String, Pair<File, VolumeKind>>()
    for (m in mounts) out[m.volumeId] = File(m.mountPoint) to MountsParser.guessKind(m.device)
    for (r in filesDirRoots) {
        val id = r.name
        if (id !in out) out[id] = r to if (id.startsWith("sdcard") || id.contains("mmc")) VolumeKind.Sd else VolumeKind.Usb
    }
    return out.values.toList()
}
