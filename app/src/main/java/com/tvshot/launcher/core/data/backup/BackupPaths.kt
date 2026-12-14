package com.tvshot.launcher.core.data.backup

/**
 * Людський підпис папки з SAF-ідентифікатора документа (`<том>:<шлях>`):
 * `primary:Download` -> «Пам'ять приставки / Download», `1A2B-3C4D:TV-Shot` -> «USB-накопичувач / TV-Shot» (UUID тому користувачу нічого не каже).
 */
fun treeLabel(documentId: String): String {
    val volume = documentId.substringBefore(':')
    val path = documentId.substringAfter(':', "").trim('/')
    val head = if (volume == "primary") "Пам'ять приставки" else "USB-накопичувач"
    return if (path.isEmpty()) head else "$head / $path"
}

/**
 * Список копій без повторів. Той самий файл на флешці видно і через SAF ([fromTree]), і як шлях
 * тому ([fromFiles]); імена містять час до хвилини, тож повтор визначається за іменем, а запис
 * із SAF має перевагу (він дозволяє запис). Нові спочатку, не більше [limit].
 */
internal fun mergeBackupRefs(fromTree: List<BackupFileRef>, fromFiles: List<BackupFileRef>, limit: Int): List<BackupFileRef> {
    val out = LinkedHashMap<String, BackupFileRef>()
    for (ref in fromTree + fromFiles) out.putIfAbsent(ref.name, ref)
    return out.values.sortedByDescending { it.modifiedMillis }.take(limit)
}
