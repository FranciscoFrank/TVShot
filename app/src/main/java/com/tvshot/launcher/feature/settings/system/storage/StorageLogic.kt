package com.tvshot.launcher.feature.settings.system.storage

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.PackageSize
import com.tvshot.launcher.core.system.storage.LargeFile
import com.tvshot.launcher.feature.media.sizeNumberText
import com.tvshot.launcher.feature.media.sizeText
import com.tvshot.launcher.feature.media.sizeUnitIndex

/** Категорії внутрішньої пам'яті з макета SysStorage. */
enum class StorageCategory(@StringRes val label: Int) {
    Apps(R.string.system_storage_category_apps),
    Cache(R.string.system_storage_category_cache),
    Media(R.string.system_storage_category_media),
    System(R.string.system_storage_category_system),
    Free(R.string.system_storage_category_free),
}

/** Розбивка розділу `/data` за категоріями, байти. [system] — залишок. */
@Immutable
data class StorageBreakdown(
    val totalBytes: Long,
    val freeBytes: Long,
    val appsBytes: Long,
    val cacheBytes: Long,
    val mediaBytes: Long,
    val systemBytes: Long,
) {
    fun bytes(category: StorageCategory): Long = when (category) {
        StorageCategory.Apps -> appsBytes
        StorageCategory.Cache -> cacheBytes
        StorageCategory.Media -> mediaBytes
        StorageCategory.System -> systemBytes
        StorageCategory.Free -> freeBytes
    }
}

/** Пакет, що лежить на розділі даних: на `/system` код не займає місця в `/data`. */
@Immutable
data class StoragePackage(val packageName: String, val label: String, val codeOnData: Boolean)

/** Що саме в рядку «Найбільше місця». */
enum class LargestKind { Cache, Data, File }

@Immutable
data class LargestItem(
    val kind: LargestKind,
    val title: UiText,
    val bytes: Long,
    /** Для [LargestKind.Cache] і [LargestKind.Data]. */
    val packageName: String? = null,
)

/** Чиста логіка сторінки «Сховище» (тестується на JVM). */
object StorageLogic {
    /**
     * Розбивка за категоріями. Це ОЦІНКА: Android 6 не дає точної статистики за категоріями.
     *  - застосунки = дані (з зовнішніми) + код лише тих APK, що лежать на `/data`
     *    (код системних застосунків живе на `/system` і місця в `/data` не займає);
     *  - кеш = кеш усіх пакетів;
     *  - медіа = файли у вільній пам'яті користувача (без `Android/`, щоб не рахувати дані двічі);
     *  - система = решта зайнятого (dalvik-cache, служби, журнали, залишки).
     * Якщо сума відомих категорій більша за зайняте (перекриття, зайві зовнішні папки), їх
     * пропорційно стискаємо, а «Система» стає 0: смужка не виходить за 100 %.
     */
    fun breakdown(totalBytes: Long, freeBytes: Long, apps: Long, cache: Long, media: Long): StorageBreakdown {
        val total = totalBytes.coerceAtLeast(0L)
        val free = freeBytes.coerceIn(0L, total)
        val used = total - free
        val known = apps.coerceAtLeast(0L) + cache.coerceAtLeast(0L) + media.coerceAtLeast(0L)
        if (known <= used) {
            return StorageBreakdown(total, free, apps.coerceAtLeast(0L), cache.coerceAtLeast(0L), media.coerceAtLeast(0L), used - known)
        }
        val k = used.toDouble() / known
        val a = (apps * k).toLong()
        val c = (cache * k).toLong()
        val m = (media * k).toLong()
        return StorageBreakdown(total, free, a, c, m, (used - a - c - m).coerceAtLeast(0L))
    }

    /** Частки смужки (0..1) за порядком макета; сума не більша за 1. */
    fun fractions(b: StorageBreakdown): List<Pair<StorageCategory, Float>> {
        if (b.totalBytes <= 0L) return StorageCategory.entries.map { it to 0f }
        return StorageCategory.entries.map { it to (b.bytes(it).toDouble() / b.totalBytes).toFloat().coerceIn(0f, 1f) }
    }

    /** «2,3 з 4,6 ГБ вільно»; одиниця вільного місця опускається, якщо збігається із загальною (макет). */
    fun freeSummary(totalBytes: Long, freeBytes: Long): UiText {
        val total = sizeText(totalBytes)
        val free = if (sizeUnitIndex(freeBytes) == sizeUnitIndex(totalBytes)) sizeNumberText(freeBytes) else sizeText(freeBytes)
        return UiText.res(R.string.system_storage_free_summary, free, total)
    }

    /** Байти, які пакети займають на розділі даних: дані + код (лише якщо APK у `/data`). */
    fun appsBytes(packages: List<StoragePackage>, sizes: Map<String, PackageSize>): Long =
        packages.sumOf { p -> sizes[p.packageName]?.let { it.dataBytes + if (p.codeOnData) it.codeBytes else 0L } ?: 0L }

    fun cacheBytes(packages: List<StoragePackage>, sizes: Map<String, PackageSize>): Long =
        packages.sumOf { p -> sizes[p.packageName]?.cacheBytes ?: 0L }

    /**
     * «Найбільше місця»: кеші й дані застосунків та великі файли в одному списку за розміром.
     * Кеш і дані менші за [minAppBytes] не показуємо (шум); кожен пакет дає не більше одного рядка
     * кожного виду.
     */
    fun largest(
        packages: List<StoragePackage>,
        sizes: Map<String, PackageSize>,
        files: List<LargeFile>,
        limit: Int = 5,
        minAppBytes: Long = 20L * 1024 * 1024,
        excludePackages: Set<String> = emptySet(),
    ): List<LargestItem> {
        val items = ArrayList<LargestItem>()
        for (p in packages) {
            if (p.packageName in excludePackages) continue
            val s = sizes[p.packageName] ?: continue
            if (s.cacheBytes >= minAppBytes) items += LargestItem(LargestKind.Cache, UiText.res(R.string.system_storage_largest_cache, p.label), s.cacheBytes, p.packageName)
            if (s.dataBytes >= minAppBytes) items += LargestItem(LargestKind.Data, UiText.res(R.string.system_storage_largest_data, p.label), s.dataBytes, p.packageName)
        }
        files.forEach { items += LargestItem(LargestKind.File, UiText.Raw(it.name), it.bytes) }
        return items.sortedByDescending { it.bytes }.take(limit)
    }

    /** Підпис кнопки в рядку; `null` = рядок лише інформація (файл). */
    fun actionLabel(item: LargestItem): UiText? = when (item.kind) {
        LargestKind.Cache -> UiText.res(R.string.system_storage_action_clear)
        LargestKind.Data -> UiText.res(R.string.system_storage_action_open)
        LargestKind.File -> null
    }

    /** «Менше 500 МБ — гальма» стає застереженням, лише коли місця справді мало. */
    fun hintTitle(freeBytes: Long, lowThresholdBytes: Long): UiText =
        if (freeBytes in 0 until lowThresholdBytes) {
            UiText.res(R.string.system_storage_hint_low, sizeText(freeBytes))
        } else {
            UiText.res(R.string.system_storage_hint_title)
        }
}
