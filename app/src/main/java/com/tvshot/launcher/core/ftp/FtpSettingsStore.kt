package com.tvshot.launcher.core.ftp

import androidx.compose.runtime.Immutable
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.feature.settings.FtpAutoOff
import com.tvshot.launcher.feature.settings.FtpPassword
import com.tvshot.launcher.feature.settings.FtpRoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Immutable
data class FtpSettings(
    /** Порожній, доки пароль не згенеровано ([FtpSettingsStore.ensurePassword]). */
    val password: String = "",
    val root: FtpRoot = FtpRoot.Media,
    val readOnly: Boolean = false,
    val autoOff: FtpAutoOff = FtpAutoOff.ThreeHours,
    /** FTPS (LN-18.5): вхід і дані лише через TLS. Вмикається лише разом із [cert]. */
    val tls: Boolean = false,
    val cert: FtpCertificate? = null,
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

    /** Вмикає FTPS; сертифікат генерується один раз (секунди на слабкому SoC, тому поза головним потоком). */
    suspend fun setTls(on: Boolean) {
        if (on && read().cert == null) {
            val c = withContext(Dispatchers.Default) { FtpCertificate.generate() }
            dataStore.edit {
                it[CertKeyKey] = Base64.encodeToString(c.privateKeyPkcs8, Base64.NO_WRAP)
                it[CertDerKey] = Base64.encodeToString(c.certDer, Base64.NO_WRAP)
            }
        }
        dataStore.edit { it[TlsKey] = on }
    }

    suspend fun setAutoOff(autoOff: FtpAutoOff) {
        dataStore.edit { it[AutoOffKey] = autoOff.name }
    }

    private fun decode(p: Preferences) = FtpSettings(
        password = p[PasswordKey].orEmpty(),
        root = FtpRoot.entries.firstOrNull { it.name == p[RootKey] } ?: FtpRoot.Media,
        readOnly = p[ReadOnlyKey] ?: false,
        autoOff = FtpAutoOff.entries.firstOrNull { it.name == p[AutoOffKey] } ?: FtpAutoOff.ThreeHours,
        tls = p[TlsKey] ?: false,
        cert = decodeCert(p),
    )

    private fun decodeCert(p: Preferences): FtpCertificate? = runCatching {
        FtpCertificate(Base64.decode(p[CertKeyKey]!!, Base64.NO_WRAP), Base64.decode(p[CertDerKey]!!, Base64.NO_WRAP))
    }.getOrNull()

    private companion object {
        val TlsKey = booleanPreferencesKey("ftp_tls")
        val CertKeyKey = stringPreferencesKey("ftp_cert_key")
        val CertDerKey = stringPreferencesKey("ftp_cert_der")
        val PasswordKey = stringPreferencesKey("ftp_password")
        val RootKey = stringPreferencesKey("ftp_root")
        val ReadOnlyKey = booleanPreferencesKey("ftp_read_only")
        val AutoOffKey = stringPreferencesKey("ftp_auto_off")
    }
}
