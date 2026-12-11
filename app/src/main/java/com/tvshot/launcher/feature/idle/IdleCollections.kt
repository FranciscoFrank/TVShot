package com.tvshot.launcher.feature.idle

import android.content.Context
import com.tvshot.launcher.core.design.Accent
import java.io.File
import java.util.Locale

/**
 * Колекції фото під акцент (LN-12.5). В APK їх немає: `scripts/push-collections.sh` заливає їх у
 * `Android/data/<pkg>/files/collections/<акцент>/`. Показ бере лише колекцію поточного акценту,
 * тож фото, що не пасують до нього, у заставку не потрапляють.
 */
class IdleCollections(context: Context) {
    private val appContext = context.applicationContext

    /** Тека колекції [accent]; `null`, якщо зовнішнє сховище недоступне. Блокує (mkdirs): з IO. */
    fun folder(accent: Accent): File? =
        appContext.getExternalFilesDir(DIR)?.let { File(it, dirName(accent)) }

    /** Скільки фото в колекції [accent]. Блокує: з IO. */
    fun count(accent: Accent): Int =
        folder(accent)?.listFiles()?.count { it.isFile && isPhoto(it.name) } ?: 0

    companion object {
        const val DIR = "collections"

        fun dirName(accent: Accent): String = accent.name.lowercase(Locale.ROOT)

        fun isPhoto(name: String): Boolean =
            name.substringAfterLast('.', "").lowercase(Locale.ROOT) in PHOTO_EXTENSIONS

        private val PHOTO_EXTENSIONS = setOf("jpg", "jpeg", "webp", "png")
    }
}
