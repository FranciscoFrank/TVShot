package com.tvshot.launcher.core.ftp

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory

/**
 * Самопідписаний сертифікат для FTPS (LN-18.5). AndroidKeyStore не годиться: на API 23 його ключі
 * в `SSLServerSocket` залежать від keymaster конкретної плати, а перевірити це можна лише на пристрої.
 * Тому ключ RSA-2048 і X.509 збираємо вручну (DER, без BouncyCastle) у програмному `KeyPairGenerator`;
 * зберігаються PKCS#8 і DER у DataStore (приватна папка застосунку).
 */
class FtpCertificate(val privateKeyPkcs8: ByteArray, val certDer: ByteArray) {
    /** SHA-256 відбитка у вигляді `AB:CD:…` (так показують клієнти FTP). */
    val fingerprint: String get() = fingerprintOf(certDer)

    override fun equals(other: Any?) = other is FtpCertificate && certDer.contentEquals(other.certDer)
    override fun hashCode() = certDer.contentHashCode()

    /** Без ключа, щоб він не потрапив у логи. */
    override fun toString() = "FtpCertificate($fingerprint)"

    fun socketFactory(): SSLSocketFactory {
        val key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(privateKeyPkcs8))
        val cert = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate
        val pwd = CharArray(0)
        val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setKeyEntry("tvshot", key, pwd, arrayOf(cert))
        }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply { init(ks, pwd) }
        return SSLContext.getInstance("TLS").apply { init(kmf.keyManagers, null, null) }.socketFactory
    }

    companion object {
        private const val CN = "TV-Shot FTP"

        /** Повільно на слабкому SoC (секунди): викликати лише поза головним потоком. */
        fun generate(random: SecureRandom = SecureRandom()): FtpCertificate {
            val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048, random) }.generateKeyPair()
            // Фіксований діапазон дат: у приставки без RTC годинник до синхронізації може бути в 1970 році.
            val serial = ByteArray(8).also { random.nextBytes(it); it[0] = (it[0].toInt() and 0x3F or 0x40).toByte() }
            val sigAlg = seq(oid(SHA256_RSA), byteArrayOf(0x05, 0x00))
            val name = seq(set(seq(oid(CN_OID), tlv(0x0C, CN.toByteArray(Charsets.UTF_8)))))
            val tbs = seq(
                tlv(0xA0, tlv(0x02, byteArrayOf(2))),
                tlv(0x02, serial),
                sigAlg,
                name,
                seq(tlv(0x17, "240101000000Z".toByteArray()), tlv(0x17, "491231235959Z".toByteArray())),
                name,
                pair.public.encoded,
            )
            val sig = Signature.getInstance("SHA256withRSA").run {
                initSign(pair.private, random)
                update(tbs)
                sign()
            }
            val cert = seq(tbs, sigAlg, tlv(0x03, byteArrayOf(0) + sig))
            return FtpCertificate(pair.private.encoded, cert)
        }

        fun fingerprintOf(der: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(der).joinToString(":") { "%02X".format(it.toInt() and 0xFF) }

        private val SHA256_RSA = byteArrayOf(0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B)
        private val CN_OID = byteArrayOf(0x55, 0x04, 0x03)

        private fun oid(body: ByteArray) = tlv(0x06, body)
        private fun seq(vararg parts: ByteArray) = tlv(0x30, concat(parts))
        private fun set(vararg parts: ByteArray) = tlv(0x31, concat(parts))

        private fun concat(parts: Array<out ByteArray>) = ByteArrayOutputStream().also { o -> parts.forEach { o.write(it) } }.toByteArray()

        private fun tlv(tag: Int, content: ByteArray): ByteArray {
            val o = ByteArrayOutputStream()
            o.write(tag)
            val n = content.size
            when {
                n < 0x80 -> o.write(n)
                else -> {
                    val len = BigInteger.valueOf(n.toLong()).toByteArray().let { if (it[0].toInt() == 0) it.copyOfRange(1, it.size) else it }
                    o.write(0x80 or len.size)
                    o.write(len)
                }
            }
            o.write(content)
            return o.toByteArray()
        }
    }
}
