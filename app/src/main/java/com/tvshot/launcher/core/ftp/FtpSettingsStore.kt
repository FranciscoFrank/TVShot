package com.tvshot.launcher.core.ftp

import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.feature.settings.FtpAutoOff
import com.tvshot.launcher.feature.settings.FtpPassword
import com.tvshot.launcher.feature.settings.FtpRoot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Immutable
data class FtpSettings(
    /** Порожній, доки пароль не згенеровано ([FtpSettingsStore.ensurePassword]). */
    val password: String = "",
    val root: FtpRoot = FtpRoot.Media,
    val readOnly: Boolean = false,
    val autoOff: FtpAutoOff = FtpAutoOff.ThreeHours,
)

/** Налаштування FTP у DataStore (LN-18.4). Увімкненість не зберігається: вона = сервіс працює. */
class FtpSettingsStore(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<FtpSettings> = dataStore.data.map(::decode).distinctUntilChanged()

    suspend fun read(): FtpSettings = settings.first()

    /** Генерує пароль під час першого використання. */
    suspend fun ensurePassword() {
        dataStore.edit { if (it[PasswordKey].isNullOrEmpty()) it[PasswordKey] = FtpPassword.generate() }
    }

    suspend fun newPassword() {
        dataStore.edit { it[PasswordKey] = FtpPassword.generate() }
    }

    suspend fun setRoot(root: FtpRoot) {
        dataStore.edit { it[RootKey] = root.name }
    }

    suspend fun setReadOnly(on: Boolean) {
        dataStore.edit { it[ReadOnlyKey] = on }
    }

    suspend fun setAutoOff(autoOff: FtpAutoOff) {
        dataStore.edit { it[AutoOffKey] = autoOff.name }
    }

    private fun decode(p: Preferences) = FtpSettings(
        password = p[PasswordKey].orEmpty(),
        root = FtpRoot.entries.firstOrNull { it.name == p[RootKey] } ?: FtpRoot.Media,
        readOnly = p[ReadOnlyKey] ?: false,
        autoOff = FtpAutoOff.entries.firstOrNull { it.name == p[AutoOffKey] } ?: FtpAutoOff.ThreeHours,
    )

    private companion object {
        val PasswordKey = stringPreferencesKey("ftp_password")
        val RootKey = stringPreferencesKey("ftp_root")
        val ReadOnlyKey = booleanPreferencesKey("ftp_read_only")
        val AutoOffKey = stringPreferencesKey("ftp_auto_off")
    }
}
