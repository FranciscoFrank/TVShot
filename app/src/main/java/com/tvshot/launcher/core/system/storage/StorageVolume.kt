package com.tvshot.launcher.core.system.storage

import java.io.File
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R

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

/**
 * Людські назви томів: «USB-накопичувач» чи «SD-картка», а кілька однакових — із номером
 * («USB-накопичувач 2»). Ім'я кореня тому — UUID (`E830D36D30D3416C`), його не показуємо.
 */
fun volumeDisplayNames(volumes: List<StorageVolume>): List<UiText> {
    val byKind = volumes.groupBy { it.kind }
    return volumes.map { v ->
        val base = UiText.res(if (v.kind == VolumeKind.Sd) R.string.core_volume_sd else R.string.core_volume_usb)
        val peers = byKind.getValue(v.kind)
        if (peers.size > 1) UiText.res(R.string.core_volume_numbered, base, peers.indexOf(v) + 1) else base
    }
}

/**
 * Шлях для людини: корінь тому замінюється його назвою з [rootNames] (шлях кореня → назва),
 * сегменти через « / ». `/storage/E830…/Фото/Літо` → «USB-накопичувач / Фото / Літо».
 * Шлях поза відомими томами повертається як є.
 */
fun volumePathLabel(path: String, rootNames: Map<String, UiText>): UiText {
    val norm = path.replace('\\', '/').trimEnd('/')
    for ((root, name) in rootNames) {
        val r = root.replace('\\', '/').trimEnd('/')
        if (norm == r) return name
        if (norm.startsWith("$r/")) {
            val rest = norm.removePrefix("$r/").split('/').filter { it.isNotEmpty() }
            return if (rest.isEmpty()) name else UiText.res(R.string.core_volume_path, name, rest.joinToString(" / "))
        }
    }
    return UiText.Raw(norm)
}
