package com.tvshot.launcher.feature.idle

import android.content.Context
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.design.Accent
import java.io.File
import java.util.Locale

/** Фото колекції: [path] на приставці, [author] з Unsplash (`null`, якщо `credits.tsv` немає). */
@Immutable
data class CollectionPhoto(val path: String, val author: String?)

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

    /** Фото колекції [accent] з авторами, за назвою файлу. Блокує: з IO. */
    fun photos(accent: Accent): List<CollectionPhoto> {
        val dir = folder(accent) ?: return emptyList()
        val authors = credits(dir)
        return dir.listFiles().orEmpty()
            .filter { it.isFile && isPhoto(it.name) }
            .sortedBy { it.name }
            .map { CollectionPhoto(it.path, authors[it.nameWithoutExtension]) }
    }

    companion object {
        const val DIR = "collections"

        /** `id<TAB>автор` на рядок; його пише `scripts/push-collections.sh` з `assets/manifest.tsv`. */
        const val CREDITS = "credits.tsv"

        /** Автори з `credits.tsv` у теці колекції (id фото → імʼя). Блокує: з IO. */
        fun credits(dir: File): Map<String, String> =
            runCatching { parseCredits(File(dir, CREDITS).readText()) }.getOrDefault(emptyMap())

        fun parseCredits(text: String): Map<String, String> =
            text.lineSequence()
                .mapNotNull { line ->
                    val parts = line.split('\t')
                    val id = parts.getOrNull(0)?.trim().orEmpty()
                    val author = parts.getOrNull(1)?.trim().orEmpty()
                    if (id.isEmpty() || author.isEmpty()) null else id to author
                }
                .toMap()

        fun dirName(accent: Accent): String = accent.name.lowercase(Locale.ROOT)

        fun isPhoto(name: String): Boolean =
            name.substringAfterLast('.', "").lowercase(Locale.ROOT) in PHOTO_EXTENSIONS

        private val PHOTO_EXTENSIONS = setOf("jpg", "jpeg", "webp", "png")
    }
}
