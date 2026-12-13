package com.tvshot.launcher.core.data.ecoflow

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Що потрібно для з'єднання: акаунт і серійний номер станції. Пароль — окремо, в [EcoFlowSecrets]. */
data class EcoFlowAccount(val email: String, val serialNumber: String)

/**
 * Налаштування EcoFlow у спільному DataStore (LN-25.3.1): e-mail і серійний номер. `null` = станцію
 * не під'єднано. Пароль і сесія сюди не потрапляють (і в резервну копію теж): див. [EcoFlowSecrets].
 */
class EcoFlowStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        val EmailKey = stringPreferencesKey("ecoflow_email")
        val SerialKey = stringPreferencesKey("ecoflow_sn")

        fun accountOf(p: Preferences): EcoFlowAccount? {
            val email = p[EmailKey]?.takeIf(String::isNotBlank) ?: return null
            val sn = p[SerialKey]?.takeIf(String::isNotBlank) ?: return null
            return EcoFlowAccount(email, sn)
        }
    }

    val account: Flow<EcoFlowAccount?> = dataStore.data.map(::accountOf).distinctUntilChanged()

    suspend fun save(account: EcoFlowAccount?) {
        dataStore.edit {
            if (account == null) {
                it.remove(EmailKey)
                it.remove(SerialKey)
            } else {
                it[EmailKey] = account.email.trim()
                it[SerialKey] = account.serialNumber.trim().uppercase()
            }
        }
    }
}

/**
 * Пароль EcoFlow і сесія застосунку, зашифровані AES-GCM ключем з Android Keystore (є з API 23).
 * Ключ не залишає Keystore; без нього (інша приставка, скидання) значення просто не читаються,
 * і треба ввійти знову. Лише з фонового потоку.
 */
class EcoFlowSecrets(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ecoflow_secrets", Context.MODE_PRIVATE)

    var password: String?
        get() = read(K_PASSWORD)
        set(value) = write(K_PASSWORD, value)

    var session: EcoFlowSession?
        get() = read(K_SESSION)?.let(EcoFlowApi::decodeSession)
        set(value) = write(K_SESSION, value?.let(EcoFlowApi::encodeSession))

    /** Стала частина clientId MQTT: інакше кожен перезапуск виглядав би новим пристроєм. */
    val installId: String
        get() = prefs.getString(K_INSTALL, null) ?: UUID.randomUUID().toString().replace("-", "").take(16).also {
            prefs.edit().putString(K_INSTALL, it).apply()
        }

    fun clear() {
        prefs.edit().remove(K_PASSWORD).remove(K_SESSION).apply()
    }

    private fun read(key: String): String? {
        val stored = prefs.getString(key, null) ?: return null
        return runCatching {
            val raw = Base64.decode(stored, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw, 0, IV_SIZE))
            String(cipher.doFinal(raw, IV_SIZE, raw.size - IV_SIZE), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun write(key: String, value: String?) {
        if (value == null) {
            prefs.edit().remove(key).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val sealed = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(key, Base64.encodeToString(sealed, Base64.NO_WRAP)).apply()
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "tvshot_ecoflow"
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val K_PASSWORD = "password"
        const val K_SESSION = "session"
        const val K_INSTALL = "install_id"
    }
}
