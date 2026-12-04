package com.tvshot.launcher.core.system.net

import java.io.InputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

/** Читання PEM-сертифікатів і відбиток SHA-256 (для перевірки вбудованих коренів). */
object PemCertificates {
    fun parse(input: InputStream): List<X509Certificate> =
        input.use { stream ->
            CertificateFactory.getInstance("X.509").generateCertificates(stream).filterIsInstance<X509Certificate>()
        }

    /** `96:BC:EC:...` — верхній регістр, двокрапки. */
    fun sha256Fingerprint(cert: X509Certificate): String =
        MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            .joinToString(":") { java.lang.String.format(java.util.Locale.ROOT, "%02X", it) }
}
