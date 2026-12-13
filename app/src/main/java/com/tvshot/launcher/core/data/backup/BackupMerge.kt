package com.tvshot.launcher.core.data.backup

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.tvshot.launcher.core.data.alerts.AlertSelection
import com.tvshot.launcher.core.data.alerts.AlertsStore
import com.tvshot.launcher.core.data.apps.HiddenAppsStore
import com.tvshot.launcher.core.data.apps.HiddenCodec
import com.tvshot.launcher.core.data.pins.PinCodec
import com.tvshot.launcher.core.data.pins.PinRef
import com.tvshot.launcher.core.data.pins.PinnedStore
import com.tvshot.launcher.core.data.settings.LauncherSettingsCodec
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.ThemePreference
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.data.weather.DataStoreWeatherStorage.K as W

/** Чиста логіка: Preferences → документ (експорт) і документ → Preferences (імпорт). */
object BackupMerge {
    /**
     * Знімок поточних налаштувань. Читає лише ключі з документа: PIN і службові значення
     * (останній дозвіл, кеш погоди) сюди не потрапляють.
     */
    fun fromPreferences(prefs: Preferences, appVersion: String, createdAt: String): BackupDocument {
        val s = LauncherSettingsCodec.decode(prefs)
        val city = run {
            val name = prefs[W.name] ?: return@run null
            CitySection(name, prefs[W.region].orEmpty(), prefs[W.lat] ?: return@run null, prefs[W.lon] ?: return@run null)
        }
        return BackupDocument(
            schemaVersion = BACKUP_SCHEMA_MAJOR,
            schemaMinor = BACKUP_SCHEMA_MINOR,
            appVersion = appVersion,
            createdAt = createdAt,
            appearance = AppearanceSection(
                theme = s.theme.name,
                accent = s.accent.name,
                animation = s.animationMode.name,
                backgroundPattern = s.backgroundPattern,
                uiMode = s.uiMode.name,
            ),
            pinned = prefs[PinnedStore.Key]?.let { PinCodec.decode(it).map(::pinToken) },
            hiddenApps = HiddenCodec.decode(prefs[HiddenAppsStore.Key].orEmpty()).sorted(),
            weather = WeatherSection(city, prefs[W.enabled] ?: true, prefs[W.fahrenheit] ?: false),
            alerts = AlertsStore.selectionOf(prefs).let { sel ->
                AlertsSection(sel != null, sel?.stateId, sel?.districtId, prefs[AlertsStore.CalmDotKey] ?: true)
            },
        )
    }

    /**
     * Прибирає з імпортованого те, що не можна чи не треба застосовувати: закріплені застосунки,
     * яких немає на приставці ([installed], `null` = не фільтрувати), невідомі токени.
     */
    fun sanitize(doc: BackupDocument, installed: Set<String>?): BackupDocument = doc.copy(
        pinned = doc.pinned?.let { tokens ->
            PinCodec.decode(tokens.joinToString(","))
                .filter { it !is PinRef.Package || installed == null || it.packageName in installed }
                .map(::pinToken)
        },
        hiddenApps = doc.hiddenApps?.let { HiddenCodec.decode(it.joinToString(",")).sorted() },
    )

    /**
     * Застосовує документ у межах одного `DataStore.edit`. Відсутні або невпізнані поля
     * лишають поточне значення. Режим «Розширений» з файлу ніколи не вмикається (це обійшло
     * б PIN); «Простий» застосовується.
     */
    fun apply(prefs: MutablePreferences, doc: BackupDocument) {
        doc.appearance?.let { a ->
            val cur = LauncherSettingsCodec.decode(prefs)
            val next = cur.copy(
                theme = enumOrNull<ThemePreference>(a.theme) ?: cur.theme,
                accent = enumOrNull<Accent>(a.accent) ?: cur.accent,
                animationMode = enumOrNull<AnimationMode>(a.animation) ?: cur.animationMode,
                backgroundPattern = a.backgroundPattern ?: cur.backgroundPattern,
                uiMode = if (a.uiMode == UiMode.Simple.name) UiMode.Simple else cur.uiMode,
            )
            LauncherSettingsCodec.encode(next, prefs)
        }
        doc.pinned?.let { prefs[PinnedStore.Key] = PinCodec.encode(PinCodec.decode(it.joinToString(","))) }
        doc.hiddenApps?.let { prefs[HiddenAppsStore.Key] = HiddenCodec.encode(HiddenCodec.decode(it.joinToString(","))) }
        doc.weather?.let { w ->
            w.city?.let { c ->
                prefs[W.name] = c.name
                prefs[W.region] = c.region
                prefs[W.lat] = c.latitude
                prefs[W.lon] = c.longitude
            }
            w.enabled?.let { prefs[W.enabled] = it }
            w.fahrenheit?.let { prefs[W.fahrenheit] = it }
        }
        doc.alerts?.let { a ->
            when {
                a.enabled == false -> setAlerts(prefs, null)
                a.enabled == true && !a.stateId.isNullOrBlank() ->
                    setAlerts(prefs, AlertSelection(a.stateId, a.districtId?.takeIf(String::isNotBlank)))
            }
            a.calmDot?.let { prefs[AlertsStore.CalmDotKey] = it }
        }
    }

    /** Те саме, що [AlertsStore.setSelection], але всередині вже відкритого `edit`. */
    private fun setAlerts(prefs: MutablePreferences, selection: AlertSelection?) {
        prefs.remove(AlertsStore.LegacyRegionKey)
        if (selection == null) {
            prefs.remove(AlertsStore.StateKey)
            prefs.remove(AlertsStore.DistrictKey)
        } else {
            prefs[AlertsStore.StateKey] = selection.stateId
            val d = selection.districtId
            if (d == null) prefs.remove(AlertsStore.DistrictKey) else prefs[AlertsStore.DistrictKey] = d
        }
    }

    private fun pinToken(ref: PinRef): String = PinCodec.encode(listOf(ref))

    private inline fun <reified E : Enum<E>> enumOrNull(raw: String?): E? =
        raw?.let { r -> enumValues<E>().firstOrNull { it.name == r } }
}
