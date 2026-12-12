package com.tvshot.launcher.core.ftp

import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Стан AUTH/PBSZ/PROT (RFC 4217), самопідписаний сертифікат і справжнє рукостискання TLS (LN-18.5). */
class FtpTlsTest {
    // ---- чиста логіка FtpSecurity ----

    @Test fun authRequiresEnabledTlsAndKnownMechanism() {
        val s = FtpSecurity()
        assertTrue(s.auth("TLS", available = false).reply.startsWith("502"))
        assertTrue(s.auth("SSL", available = true).reply.startsWith("504"))
        val ok = s.auth("tls", available = true)
        assertTrue(ok.reply.startsWith("234"))
        assertTrue(ok.startTls)
        assertTrue(s.auth("TLS-C", available = true).startTls)
    }

    @Test fun authTwiceIsRefusedAfterHandshake() {
        val s = FtpSecurity()
        s.onTlsStarted()
        val r = s.auth("TLS", available = true)
        assertTrue(r.reply.startsWith("503"))
        assertFalse(r.startTls)
    }

    @Test fun pbszAndProtNeedTlsAndOrder() {
        val s = FtpSecurity()
        assertTrue(s.pbsz("0").startsWith("503"))
        assertTrue(s.prot("P").startsWith("503"))
        s.onTlsStarted()
        assertTrue(s.prot("P").startsWith("503"))
        assertTrue(s.pbsz("x").startsWith("501"))
        assertTrue(s.pbsz("0").startsWith("200 PBSZ=0"))
        assertTrue(s.pbsz("4096").startsWith("200 PBSZ=0"))
        assertFalse(s.dataProtected)
        assertTrue(s.prot("p").startsWith("200"))
        assertTrue(s.dataProtected)
        assertTrue(s.prot("C").startsWith("200"))
        assertFalse(s.dataProtected)
        assertTrue(s.prot("E").startsWith("536"))
        assertTrue(s.prot("Z").startsWith("504"))
    }

    @Test fun blocksLoginAndDataOnlyWhenTlsIsEnabled() {
        val s = FtpSecurity()
        assertNull(s.loginBlock(tlsEnabled = false))
        assertNull(s.dataBlock(tlsEnabled = false))
        assertTrue(s.loginBlock(true)!!.startsWith("530"))
        s.onTlsStarted()
        assertNull(s.loginBlock(true))
        assertTrue(s.dataBlock(true)!!.startsWith("522"))
        s.pbsz("0"); s.prot("P")
        assertNull(s.dataBlock(true))
    }

    @Test fun featListsTlsOnlyWhenEnabled() {
        assertFalse(FtpReplies.features(false).any { it.startsWith("AUTH") })
        assertTrue(FtpReplies.features(true).containsAll(listOf("AUTH TLS", "PBSZ", "PROT")))
    }

    // ---- сертифікат ----

    @Test fun generatedCertificateIsValidSelfSignedX509() {
        val x = x509(cert.certDer)
        x.checkValidity()
        x.verify(x.publicKey)
        assertEquals("CN=TV-Shot FTP", x.subjectX500Principal.name)
        assertEquals(x.subjectX500Principal, x.issuerX500Principal)
        assertEquals("SHA256withRSA", x.sigAlgName)
    }

    @Test fun fingerprintIsColonSeparatedSha256() {
        assertTrue(Regex("([0-9A-F]{2}:){31}[0-9A-F]{2}").matches(cert.fingerprint))
        assertEquals(cert.fingerprint, FtpCertificate.fingerprintOf(cert.certDer))
        assertFalse(cert.toString().contains("privateKey"))
    }

    // ---- рукостискання ----

    @get:Rule val tmp = TemporaryFolder()
    private lateinit var server: FtpServer

    @Before fun setUp() {
        val root = tmp.newFolder("root").also { File(it, "hello.txt").writeText("hi there") }
        server = FtpServer({ FtpServerConfig("tvshot", "SECRET-1", root, false, cert.socketFactory()) }, port = 0, passivePorts = 40142..40151)
        server.start()
    }

    @After fun tearDown() = server.stop()

    private class Line(val ins: InputStream) {
        fun read(): Pair<Int, String> {
            var line = raw()
            val code = line.substring(0, 3).toInt()
            if (line[3] == '-') while (!line.startsWith("$code ")) line = raw()
            return code to line
        }

        private fun raw(): String {
            val b = ByteArrayOutputStream()
            while (true) {
                val c = ins.read()
                if (c < 0 || c == '\n'.code) break
                b.write(c)
            }
            return b.toString("UTF-8").trimEnd('\r')
        }
    }

    private fun trustAll(): SSLContext = SSLContext.getInstance("TLS").apply {
        val tm = object : X509TrustManager {
            override fun checkClientTrusted(c: Array<X509Certificate>, a: String) = Unit
            override fun checkServerTrusted(c: Array<X509Certificate>, a: String) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        init(null, arrayOf<TrustManager>(tm), null)
    }

    @Test fun plainLoginIsRefusedAndExplicitTlsWorksEndToEnd() {
        val raw = Socket().apply { connect(InetSocketAddress("127.0.0.1", server.localPort), 2000); soTimeout = 10_000 }
        var rd = Line(BufferedInputStream(raw.getInputStream()))
        assertEquals(220, rd.read().first)
        fun plain(cmd: String): Pair<Int, String> {
            raw.getOutputStream().apply { write("$cmd\r\n".toByteArray()); flush() }
            return rd.read()
        }
        assertTrue(plain("FEAT").second.let { true })
        assertEquals(530, plain("USER tvshot").first)
        assertEquals(234, plain("AUTH TLS").first)

        val ssl = trustAll().socketFactory.createSocket(raw, "127.0.0.1", raw.port, true) as SSLSocket
        ssl.startHandshake()
        // Відбиток сертифіката, який бачить клієнт, збігається з показаним на екрані.
        val seen = ssl.session.peerCertificates[0].encoded
        assertEquals(cert.fingerprint, FtpCertificate.fingerprintOf(seen))
        rd = Line(BufferedInputStream(ssl.inputStream))
        fun secure(cmd: String): Pair<Int, String> {
            ssl.outputStream.apply { write("$cmd\r\n".toByteArray()); flush() }
            return rd.read()
        }
        assertEquals(331, secure("USER tvshot").first)
        assertEquals(230, secure("PASS SECRET-1").first)
        // Дані без PROT P заборонені.
        assertEquals(522, secure("LIST").first)
        assertEquals(503, secure("PROT P").first)
        assertEquals(200, secure("PBSZ 0").first)
        assertEquals(200, secure("PROT P").first)
        val epsv = secure("EPSV")
        assertEquals(229, epsv.first)
        val port = epsv.second.substringAfter("(|||").substringBefore("|").toInt()
        // Як у реальних клієнтів: спершу команда, потім рукостискання на каналі даних.
        ssl.outputStream.apply { write("LIST\r\n".toByteArray()); flush() }
        val data = trustAll().socketFactory.createSocket("127.0.0.1", port) as SSLSocket
        assertEquals(150, rd.read().first)
        data.startHandshake()
        val listing = String(data.inputStream.readBytes())
        data.close()
        assertTrue(listing, listing.contains("hello.txt"))
        assertEquals(226, rd.read().first)
        raw.close()
    }

    @Test fun plainFtpStillWorksWhenTlsIsOff() {
        val root = tmp.newFolder("plain")
        val s = FtpServer({ FtpServerConfig("tvshot", "SECRET-1", root, false) }, port = 0, passivePorts = 40152..40155)
        s.start()
        try {
            Socket("127.0.0.1", s.localPort).use { c ->
                c.soTimeout = 5000
                val rd = Line(BufferedInputStream(c.getInputStream()))
                assertEquals(220, rd.read().first)
                fun cmd(l: String): Int { c.getOutputStream().apply { write("$l\r\n".toByteArray()); flush() }; return rd.read().first }
                assertEquals(502, cmd("AUTH TLS"))
                assertEquals(331, cmd("USER tvshot"))
                assertEquals(230, cmd("PASS SECRET-1"))
            }
        } finally { s.stop() }
    }

    private fun x509(der: ByteArray) = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(der)) as X509Certificate

    companion object {
        // RSA-2048 генерується секунду-дві, тож один сертифікат на весь клас.
        private lateinit var cert: FtpCertificate

        @BeforeClass @JvmStatic fun generate() { cert = FtpCertificate.generate() }
    }
}
