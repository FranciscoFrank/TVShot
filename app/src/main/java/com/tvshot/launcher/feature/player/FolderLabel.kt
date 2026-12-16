package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import java.io.File

/**
 * Підпис папки [dirPath] для плеєрів (LN-8.5). Корінь знімного тому (`/storage/E830D36D30D3416C`)
 * має ім'я-UUID, яке людині нічого не каже, тож замість нього «USB-накопичувач»; корінь
 * внутрішньої пам'яті (`/storage/emulated/0`) — «Внутрішня пам'ять». Інші папки
 * показуються своїм іменем.
 */
internal fun folderLabel(dirPath: String?): UiText {
    if (dirPath.isNullOrEmpty()) return UiText.Empty
    val path = dirPath.replace('\\', '/').trimEnd('/')
    val parent = path.substringBeforeLast('/', "")
    return when {
        InternalRoot.matches(path) -> UiText.res(R.string.player_folder_internal)
        parent == "/storage" || parent == "/mnt/media_rw" -> UiText.res(R.string.player_folder_usb)
        else -> UiText.Raw(path.substringAfterLast('/'))
    }
}

/**
 * Той самий підпис готовим українським рядком, для екранів налаштувань, які ще не на ресурсах
 * (LN-37.4). Нове використання: [folderLabel].
 */
internal fun legacyFolderLabel(dirPath: String?): String = when (val label = folderLabel(dirPath)) {
    is UiText.Raw -> label.value
    is UiText.Res -> if (label.id == R.string.player_folder_internal) "Внутрішня пам'ять" else "USB-накопичувач"
    is UiText.Plural -> ""
}

internal fun folderLabel(dir: File?): UiText = folderLabel(dir?.path)

/** Підпис папки, у якій лежить файл [filePath]. */
internal fun folderLabelOf(filePath: String): UiText =
    folderLabel(filePath.replace('\\', '/').substringBeforeLast('/', ""))

private val InternalRoot = Regex("/storage/emulated/\\d+")
