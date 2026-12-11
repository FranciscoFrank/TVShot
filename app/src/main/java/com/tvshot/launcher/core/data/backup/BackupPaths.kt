package com.tvshot.launcher.core.data.backup

/**
 * Людський підпис папки з SAF-ідентифікатора документа (`<том>:<шлях>`):
 * `primary:Download` -> «Пам'ять приставки / Download», `1A2B-3C4D:TV-Shot` -> «USB 1A2B-3C4D / TV-Shot».
 */
fun treeLabel(documentId: String): String {
    val volume = documentId.substringBefore(':')
    val path = documentId.substringAfter(':', "").trim('/')
    val head = if (volume == "primary") "Пам'ять приставки" else "USB $volume"
    return if (path.isEmpty()) head else "$head / $path"
}
