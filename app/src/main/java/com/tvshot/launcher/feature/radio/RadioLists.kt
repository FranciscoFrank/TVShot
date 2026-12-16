package com.tvshot.launcher.feature.radio

import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Вкладки сторінки радіо (макет Radio): усі станції, обране, нещодавні. */
enum class RadioTab(@StringRes val label: Int) {
    All(R.string.radio_tab_all),
    Favorites(R.string.radio_tab_favorites),
    Recent(R.string.radio_tab_recent),
}

/** Чиста логіка обраного й історії (LN-27.3): порядок, дублікати, ліміт, вибір станцій для вкладки. */
object RadioLists {
    /** Скільки останніх станцій пам'ятаємо. */
    const val MAX_RECENT = 10

    /** Зберігається слагами через `\n`; порожнє й дублікати відкидаються при читанні. */
    fun encode(slugs: List<String>): String = slugs.joinToString("\n")

    fun decode(raw: String?): List<String> =
        raw.orEmpty().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

    /** Додає [slug] в обране (в кінець) або прибирає, якщо вже там. */
    fun toggleFavorite(list: List<String>, slug: String): List<String> =
        if (slug in list) list - slug else list + slug

    /** Ставить [slug] першим, прибираючи попередній запис; зберігає не більше [max]. */
    fun pushRecent(list: List<String>, slug: String, max: Int = MAX_RECENT): List<String> =
        (listOf(slug) + list.filterNot { it == slug }).take(max)

    /** Станції за слагами в тому ж порядку; невідомі (прибрані власні) пропускаються. */
    fun resolve(slugs: List<String>, stations: List<RadioStation>): List<RadioStation> {
        val bySlug = stations.associateBy { it.slug }
        return slugs.mapNotNull { bySlug[it] }
    }

    /** Що показує смуга на [tab]: усі станції, обране чи історія (найновіша перша). */
    fun forTab(
        tab: RadioTab,
        stations: List<RadioStation>,
        favorites: List<String>,
        recent: List<String>,
    ): List<RadioStation> = when (tab) {
        RadioTab.All -> stations
        RadioTab.Favorites -> resolve(favorites, stations)
        RadioTab.Recent -> resolve(recent, stations)
    }

    /** Порожній стан вкладки: заголовок і підказка, що робити. */
    fun emptyTitle(tab: RadioTab): UiText = UiText.res(
        when (tab) {
            RadioTab.All -> R.string.radio_empty_all_title
            RadioTab.Favorites -> R.string.radio_empty_favorites_title
            RadioTab.Recent -> R.string.radio_empty_recent_title
        },
    )

    fun emptyHint(tab: RadioTab): UiText = UiText.res(
        when (tab) {
            RadioTab.All -> R.string.radio_empty_all_hint
            RadioTab.Favorites -> R.string.radio_empty_favorites_hint
            RadioTab.Recent -> R.string.radio_empty_recent_hint
        },
    )

    /** Підпис лічильника над смугою: «3 / 9», а коли поточної станції у вкладці немає, лише кількість. */
    fun counter(list: List<RadioStation>, currentSlug: String?): String {
        val i = list.indexOfFirst { it.slug == currentSlug }
        return if (i >= 0) "${i + 1} / ${list.size}" else "${list.size}"
    }
}

/** Обране й історія в DataStore (спільне сховище налаштувань), за зразком [CustomStationsStore]. */
class RadioListsStore(private val dataStore: DataStore<Preferences>) {
    val favorites: Flow<List<String>> = dataStore.data.map { RadioLists.decode(it[FavoritesKey]) }
    val recent: Flow<List<String>> = dataStore.data.map { RadioLists.decode(it[RecentKey]) }

    suspend fun toggleFavorite(slug: String) = dataStore.edit { prefs ->
        prefs[FavoritesKey] = RadioLists.encode(RadioLists.toggleFavorite(RadioLists.decode(prefs[FavoritesKey]), slug))
    }

    suspend fun recordPlayed(slug: String) = dataStore.edit { prefs ->
        prefs[RecentKey] = RadioLists.encode(RadioLists.pushRecent(RadioLists.decode(prefs[RecentKey]), slug))
    }

    /** Прибирає станцію з обраного й історії (після видалення власної станції). */
    suspend fun forget(slug: String) = dataStore.edit { prefs ->
        prefs[FavoritesKey] = RadioLists.encode(RadioLists.decode(prefs[FavoritesKey]) - slug)
        prefs[RecentKey] = RadioLists.encode(RadioLists.decode(prefs[RecentKey]) - slug)
    }

    companion object {
        val FavoritesKey = stringPreferencesKey("radio_favorites")
        val RecentKey = stringPreferencesKey("radio_recent")
    }
}
