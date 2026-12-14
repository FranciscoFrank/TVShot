package com.tvshot.launcher.feature.idle

import android.os.Environment
import java.io.File

/**
 * «Моя заставка» (LN-12.17): одна папка `TVShot/Заставка` у внутрішній пам'яті. Інших папок
 * це джерело не читає. Файли туди кладуть через FTP-сервер лаунчера або з флешки.
 */
object OwnScreensaver {
    const val RELATIVE_PATH = "TVShot/Заставка"

    fun folder(): File = File(Environment.getExternalStorageDirectory(), RELATIVE_PATH)

    /** Створює папку, якщо її ще немає. Блокуюча (IO). `null` = створити не вдалося (немає дозволу на запис). */
    fun ensure(): File? {
        val dir = folder()
        return dir.takeIf { it.isDirectory || it.mkdirs() }
    }
}
