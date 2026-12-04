package com.tvshot.launcher.core.data.lock

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Збережений PIN: сіль, хеш і кількість ітерацій (щоб підняти їх пізніше без втрати старих PIN). */
class PinRecord(val salt: ByteArray, val hash: ByteArray, val iterations: Int)

/**
 * Хешування PIN через PBKDF2WithHmacSHA1 (єдиний PBKDF2, що є на API 23).
 *
 * [DEFAULT_ITERATIONS] = 10 000: на Cortex-A53 у спокої (100-250 МГц) це десятки-сотні мс, тож
 * **викликати лише поза головним потоком** (`Dispatchers.Default`). PIN із 4-6 цифр однаково
 * підбирається офлайн, якщо витягти DataStore: хеш захищає від випадкового прочитання, а не від
 * атаки з root. Основний захист — тротлінг спроб у [PinStore].
 */
object PinHasher {
    const val DEFAULT_ITERATIONS = 10_000
    const val SALT_BYTES = 16
    private const val HASH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA1"

    private val random = SecureRandom()

    fun newSalt(): ByteArray = ByteArray(SALT_BYTES).also(random::nextBytes)

    fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, HASH_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun hash(pin: String, iterations: Int = DEFAULT_ITERATIONS): PinRecord {
        val salt = newSalt()
        return PinRecord(salt, derive(pin, salt, iterations), iterations)
    }

    fun verify(pin: String, record: PinRecord): Boolean =
        constantTimeEquals(derive(pin, record.salt, record.iterations), record.hash)

    /** Порівняння за час, що не залежить від місця першої розбіжності. */
    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        var diff = a.size xor b.size
        val n = minOf(a.size, b.size)
        for (i in 0 until n) diff = diff or (a[i].toInt() xor b[i].toInt())
        return diff == 0
    }
}
