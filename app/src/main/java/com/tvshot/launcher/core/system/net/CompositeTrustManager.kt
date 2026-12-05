package com.tvshot.launcher.core.system.net

import android.annotation.SuppressLint
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.X509TrustManager

/**
 * Довіряє ланцюгу, якщо йому довіряє **хоч один** з [managers] (системне сховище + вбудовані корені).
 * Помилка останнього менеджера пробрасується, якщо ніхто не довірив.
 *
 * Lint `CustomX509TrustManager` вимкнено свідомо: сам клас нічого не перевіряє й не послаблює,
 * лише делегує стандартним менеджерам; перевірку імені хоста `HttpsURLConnection` не змінено.
 */
@SuppressLint("CustomX509TrustManager")
class CompositeTrustManager(private val managers: List<X509TrustManager>) : X509TrustManager {
    init {
        require(managers.isNotEmpty()) { "Потрібен хоча б один TrustManager" }
    }

    override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) {
        firstTrusting { it.checkClientTrusted(chain, authType) }
    }

    override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) {
        firstTrusting { it.checkServerTrusted(chain, authType) }
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> =
        managers.flatMap { it.acceptedIssuers.asList() }.toTypedArray()

    private inline fun firstTrusting(check: (X509TrustManager) -> Unit) {
        var failure: CertificateException? = null
        for (manager in managers) {
            try {
                check(manager)
                return
            } catch (e: CertificateException) {
                failure?.let(e::addSuppressed)
                failure = e
            }
        }
        throw failure!!
    }
}
