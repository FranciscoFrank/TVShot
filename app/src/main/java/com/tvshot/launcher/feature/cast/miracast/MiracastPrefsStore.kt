package com.tvshot.launcher.feature.cast.miracast

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Окремий файл: DataStore не можна ділити між процесами, а приймач живе в `:miracast`.
 * Головний процес цього файлу не відкриває.
 */
private val Context.miracastDataStore by preferencesDataStore(name = "miracast")

/** Налаштування власного приймача (LN-11.7). Лише в процесі `:miracast`. */
internal class MiracastPrefsStore(private val context: Context) {
    val prefs: Flow<MiracastPrefs> = context.miracastDataStore.data.map(::read)

    suspend fun update(transform: (MiracastPrefs) -> MiracastPrefs) {
        context.miracastDataStore.edit { p ->
            val next = transform(read(p))
            p[CONFIRM] = next.confirm.name
            p[AFTER] = next.after.name
            p[KEEP_SCREEN] = next.keepScreenOn
            p[TRUSTED] = MiracastTrust.encode(next.trusted)
            p[RECEIVE] = next.receive
        }
    }

    private fun read(p: Preferences) = MiracastPrefs(
        confirm = enumOr(p[CONFIRM], MiracastConfirm.Ask),
        trusted = MiracastTrust.decode(p[TRUSTED].orEmpty()),
        after = enumOr(p[AFTER], MiracastAfter.Here),
        keepScreenOn = p[KEEP_SCREEN] ?: true,
        receive = p[RECEIVE] ?: false,
    )

    private inline fun <reified E : Enum<E>> enumOr(raw: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == raw } ?: default

    private companion object {
        val CONFIRM = stringPreferencesKey("confirm")
        val AFTER = stringPreferencesKey("after")
        val KEEP_SCREEN = booleanPreferencesKey("keep_screen_on")
        val TRUSTED = stringPreferencesKey("trusted")
        val RECEIVE = booleanPreferencesKey("receive")
    }
}

/** Список довірених пристроїв: рядок «адреса\tназва» на пристрій. */
internal object MiracastTrust {
    fun encode(list: List<TrustedDevice>): String =
        list.joinToString("\n") { "${it.address}\t${it.name.replace('\t', ' ').replace('\n', ' ')}" }

    fun decode(raw: String): List<TrustedDevice> = raw.lineSequence()
        .mapNotNull { line ->
            val tab = line.indexOf('\t')
            if (tab <= 0) null else TrustedDevice(line.substring(0, tab), line.substring(tab + 1))
        }
        .distinctBy { it.address.lowercase() }
        .toList()

    /** Додати чи оновити назву (ключ — MAC без урахування регістру). */
    fun add(list: List<TrustedDevice>, device: TrustedDevice): List<TrustedDevice> =
        list.filterNot { it.address.equals(device.address, ignoreCase = true) } + device

    fun remove(list: List<TrustedDevice>, device: TrustedDevice): List<TrustedDevice> =
        list.filterNot { it.address.equals(device.address, ignoreCase = true) }

    fun isTrusted(list: List<TrustedDevice>, address: String): Boolean =
        address.isNotBlank() && list.any { it.address.equals(address, ignoreCase = true) }
}
