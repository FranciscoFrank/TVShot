package com.tvshot.launcher.core.system.net

import java.io.File
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.X509TrustManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TlsTest {
    private class Fake(val trusts: Boolean) : X509TrustManager {
        var calls = 0
        override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) = Unit
        override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) {
            calls++
            if (!trusts) throw CertificateException("no")
        }
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    @Test fun trustsWhenAnyManagerTrusts() {
        val a = Fake(false)
        val b = Fake(true)
        CompositeTrustManager(listOf(a, b)).checkServerTrusted(emptyArray(), "RSA")
        assertEquals(1, a.calls)
        assertEquals(1, b.calls)
    }

    @Test fun stopsAtFirstTrusting() {
        val a = Fake(true)
        val b = Fake(true)
        CompositeTrustManager(listOf(a, b)).checkServerTrusted(emptyArray(), "RSA")
        assertEquals(0, b.calls)
    }

    @Test fun failsWhenNoneTrusts() {
        val tm = CompositeTrustManager(listOf(Fake(false), Fake(false)))
        assertThrows(CertificateException::class.java) { tm.checkServerTrusted(emptyArray(), "RSA") }
    }

    private fun fingerprint(name: String): String {
        val certs = PemCertificates.parse(File("src/main/res/raw/$name").inputStream())
        assertEquals(1, certs.size)
        return PemCertificates.sha256Fingerprint(certs[0])
    }

    @Test fun bundledIsrgRootX1Fingerprint() {
        assertEquals(
            "96:BC:EC:06:26:49:76:F3:74:60:77:9A:CF:28:C5:A7:CF:E8:A3:C0:AA:E1:1A:8F:FC:EE:05:C0:BD:DF:08:C6",
            fingerprint("isrg_root_x1.pem"),
        )
    }

    @Test fun bundledIsrgRootX2Fingerprint() {
        assertEquals(
            "69:72:9B:8E:15:A8:6E:FC:17:7A:57:AF:B7:17:1D:FC:64:AD:D2:8C:2F:CA:8C:F1:50:7E:34:45:3C:CB:14:70",
            fingerprint("isrg_root_x2.pem"),
        )
    }
}
