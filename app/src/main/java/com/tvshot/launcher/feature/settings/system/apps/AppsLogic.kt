package com.tvshot.launcher.feature.settings.system.apps

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.PackageSize
import com.tvshot.launcher.core.system.StockApps
import com.tvshot.launcher.feature.media.sizeText
import com.tvshot.launcher.feature.settings.system.dotJoin
import java.text.Collator
import java.util.Locale

/** Фільтр списку застосунків (чипи над списком). */
enum class AppFilter(@StringRes val label: Int) {
    All(R.string.system_apps_filter_all),
    Installed(R.string.system_apps_filter_installed),
    System(R.string.system_apps_filter_system),
    Disabled(R.string.system_apps_filter_disabled),
}

/** Пакет для сторінки «Застосунки». Стабільна модель без Drawable (іконки йдуть через `AppImageLoader`). */
@Immutable
data class AppRow(
    val packageName: String,
    val label: String,
    val versionName: String?,
    /** `FLAG_SYSTEM`: його не можна видалити (оновлену системну теж). */
    val isSystem: Boolean,
    val enabled: Boolean,
    /** Є активність для запуску (LAUNCHER чи LEANBACK_LAUNCHER). */
    val hasLauncher: Boolean,
    /** `FLAG_STOPPED`: застосунок зупинено й не запускався відтоді. */
    val stopped: Boolean,
    /** Розмір APK з файлової системи (`sourceDir`): запасне значення, коли `getPackageSizeInfo` недоступний. */
    val apkBytes: Long,
)

/** Дія над застосунком у правій колонці. */
enum class AppAction(@StringRes val label: Int) {
    Open(R.string.system_apps_action_open),
    Stop(R.string.system_apps_action_stop),
    ClearCache(R.string.system_apps_action_clear_cache),
    ClearData(R.string.system_apps_action_clear_data),
    Permissions(R.string.system_apps_action_permissions),
    Disable(R.string.system_apps_action_disable),
    Enable(R.string.system_apps_action_enable),
    Uninstall(R.string.system_apps_action_uninstall),
}

/**
 * Які привілейовані дозволи надано (збірка `system`). Без дозволу кнопка не діє сама, а веде на
 * системний екран «Про застосунок».
 */
@Immutable
data class AppPermissions(
    val forceStop: Boolean = false,
    val clearCache: Boolean = false,
    val clearData: Boolean = false,
    val toggleEnabled: Boolean = false,
)

/** Кнопка дії: [direct] = `true`, якщо діє сама; `false` = відкриває системний екран; `null` = завжди окремий екран/діалог. */
@Immutable
data class AppActionSpec(val action: AppAction, val direct: Boolean?)

/** Чиста логіка сторінки «Застосунки» (тестується на JVM). */
object AppsLogic {
    private val collator: Collator = Collator.getInstance(Locale("uk")).apply { strength = Collator.PRIMARY }

    /**
     * Чи показувати пакет у списку. У «Простому» режимі системні службові пакети без значка
     * запуску (провайдери, сервіси) ховаються: вони нічого не дають і лише засмічують список.
     */
    fun isListed(row: AppRow, advanced: Boolean): Boolean =
        advanced || row.hasLauncher || !row.isSystem || !row.enabled

    fun matches(filter: AppFilter, row: AppRow): Boolean = when (filter) {
        AppFilter.All -> true
        AppFilter.Installed -> !row.isSystem
        AppFilter.System -> row.isSystem
        AppFilter.Disabled -> !row.enabled
    }

    /** Лічильники для чипів (усі фільтри) з уже відібраних за [isListed] рядків. */
    fun counts(listed: List<AppRow>): Map<AppFilter, Int> =
        AppFilter.entries.associateWith { f -> listed.count { matches(f, it) } }

    /** Рядки під фільтр у порядку назв (без урахування регістру й діакритики). */
    fun visible(rows: List<AppRow>, filter: AppFilter, advanced: Boolean): List<AppRow> =
        rows.filter { isListed(it, advanced) && matches(filter, it) }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }

    /** Два символи для значка-заглушки: за двома словами («Google Play» → «GP»), інакше перші дві літери. */
    fun initials(label: String): String {
        val words = label.trim().split(' ', '.', '-', '_').filter { it.isNotEmpty() }
        return when {
            words.isEmpty() -> "?"
            words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().lowercaseChar()}"
            else -> words[0].take(2).let { "${it.first().uppercaseChar()}${it.drop(1).lowercase()}" }
        }
    }

    fun isOwn(pkg: String, ownPackage: String): Boolean = pkg == ownPackage

    /** Видаляти можна лише встановлене користувачем, не захищене й не наш пакет. */
    fun canUninstall(row: AppRow, ownPackage: String): Boolean =
        !row.isSystem && !StockApps.isProtected(row.packageName) && row.packageName != ownPackage

    /** Вимикати не можна захищені пакети (запасний лаунчер, налаштування, наш) і наш власний. */
    fun canToggleEnabled(row: AppRow, ownPackage: String): Boolean =
        !StockApps.isProtected(row.packageName) && row.packageName != ownPackage

    /** Зупиняти не можна наш процес і `android` (system_server). */
    fun canForceStop(row: AppRow, ownPackage: String): Boolean =
        row.packageName != ownPackage && row.packageName != "android" && row.enabled

    /** Очищати дані не можна захищені пакети й наш (його дані стирає «Скинути лаунчер»). */
    fun canClearData(row: AppRow, ownPackage: String): Boolean =
        !StockApps.isProtected(row.packageName) && row.packageName != ownPackage

    /**
     * Кнопки сітки 2×N (без «Видалити», вона окремо внизу) за порядком макета.
     * «Простий» режим лишає лише безпечне: відкрити, кеш, дозволи; зупинка, дані й вимкнення
     * (технічні й руйнівні) — у «Розширеному».
     */
    fun gridActions(
        row: AppRow,
        perms: AppPermissions,
        advanced: Boolean,
        ownPackage: String,
        launchBlocked: Boolean = false,
    ): List<AppActionSpec> = buildList {
        if (row.hasLauncher && row.enabled && !launchBlocked) add(AppActionSpec(AppAction.Open, null))
        if (advanced && canForceStop(row, ownPackage)) add(AppActionSpec(AppAction.Stop, perms.forceStop))
        if (row.enabled) add(AppActionSpec(AppAction.ClearCache, perms.clearCache))
        if (advanced && canClearData(row, ownPackage)) add(AppActionSpec(AppAction.ClearData, perms.clearData))
        add(AppActionSpec(AppAction.Permissions, null))
        if (advanced && canToggleEnabled(row, ownPackage)) {
            add(AppActionSpec(if (row.enabled) AppAction.Disable else AppAction.Enable, perms.toggleEnabled))
        }
    }

    /** Чи є хоч одна кнопка, що без дозволу веде на системний екран (для примітки «системний підпис»). */
    fun hasRoutedActions(actions: List<AppActionSpec>): Boolean = actions.any { it.direct == false }

    /** Стан для підзаголовка: «працює», «зупинено», «не працює» або `null`, якщо без `REAL_GET_TASKS` це невідомо. */
    fun runState(row: AppRow, running: Boolean, canSeeAllProcesses: Boolean): UiText? = when {
        !row.enabled -> UiText.res(R.string.system_apps_state_disabled)
        running -> UiText.res(R.string.system_apps_state_running)
        row.stopped -> UiText.res(R.string.system_apps_state_stopped)
        canSeeAllProcesses -> UiText.res(R.string.system_apps_state_not_running)
        else -> null
    }

    /** «версія 8.12 · працює». */
    fun subtitle(row: AppRow, state: UiText?): UiText {
        val version = row.versionName?.takeIf { it.isNotBlank() }?.let { UiText.res(R.string.system_apps_version, it) }
        val parts = listOfNotNull(version, state)
        return if (parts.isEmpty()) UiText.res(R.string.system_apps_version_unknown) else dotJoin(parts)
    }

    /** Мітка біля розміру в рядку списку: «системний» чи «вимкнено» (вимкнено важливіше). */
    fun tag(row: AppRow): UiText? = when {
        !row.enabled -> UiText.res(R.string.system_apps_state_disabled)
        row.isSystem -> UiText.res(R.string.system_apps_tag_system)
        else -> null
    }

    /** Підпис чипа: «Усі · 13» (лічильник на кожному, щоб було видно, де що лежить). */
    fun chipLabel(filter: AppFilter, counts: Map<AppFilter, Int>): UiText =
        UiText.res(R.string.system_apps_chip_label, UiText.res(filter.label), counts[filter] ?: 0)

    private const val PENDING = "…"
    private const val UNKNOWN = "—"

    /**
     * Розмір у рядку списку: сума код + дані + кеш; поки не пораховано «…»; якщо система розмір
     * не віддала (немає `GET_PACKAGE_SIZE`), то лише APK з префіксом «≈»; інакше «—».
     */
    fun rowSize(size: PackageSize?, failed: Boolean, apkBytes: Long): UiText = when {
        size != null -> sizeText(size.totalBytes)
        failed && apkBytes > 0 -> approx(apkBytes)
        failed -> UiText.Raw(UNKNOWN)
        else -> UiText.Raw(PENDING)
    }

    private fun approx(bytes: Long) = UiText.res(R.string.system_apps_size_approx, sizeText(bytes))

    /** Рядки правої колонки «Застосунок / Дані / Кеш» (ключ — значення). */
    fun sizeLines(size: PackageSize?, failed: Boolean, apkBytes: Long): List<Pair<UiText, UiText>> {
        val missing = UiText.Raw(if (failed) UNKNOWN else PENDING)
        val code = size?.let { sizeText(it.codeBytes) } ?: if (failed && apkBytes > 0) approx(apkBytes) else missing
        return listOf(
            UiText.res(R.string.system_apps_size_app) to code,
            UiText.res(R.string.system_apps_size_data) to (size?.let { sizeText(it.dataBytes) } ?: missing),
            UiText.res(R.string.system_apps_size_cache) to (size?.let { sizeText(it.cacheBytes) } ?: missing),
        )
    }
}
