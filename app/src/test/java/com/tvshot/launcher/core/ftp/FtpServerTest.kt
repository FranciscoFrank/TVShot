package com.tvshot.launcher.core.ftp

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Справжній сервер на тимчасовій папці й сирий сокетний клієнт. */
class FtpServerTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var root: File
    private lateinit var server: FtpServer
    @Volatile private var readOnly = false

    @Before fun setUp() {
        root = tmp.newFolder("root")
        server = FtpServer(
            config = { FtpServerConfig("tvshot", "SECRET-1", root, readOnly) },
            port = 0,
            passivePorts = 40122..40131,
            maxSessions = 2,
        )
        server.start()
    }

    @After fun tearDown() = server.stop()

    private inner class Client {
        val s = Socket().apply { connect(InetSocketAddress("127.0.0.1", server.localPort), 2000); soTimeout = 5000 }
        private val ins = BufferedInputStream(s.getInputStream())
        init { assertEquals(220, read().first) }

        fun read(): Pair<Int, String> {
            var line = readLine()
            val code = line.substring(0, 3).toInt()
            if (line[3] == '-') while (!line.startsWith("$code ")) line = readLine()
            return code to line
        }

        private fun readLine(): String {
            val b = ByteArrayOutputStream()
            while (true) {
                val c = ins.read()
                if (c < 0 || c == '\n'.code) break
                b.write(c)
            }
            return b.toString("UTF-8").trimEnd('\r')
        }

        fun cmd(line: String): Pair<Int, String> {
            s.getOutputStream().apply { write((line + "\r\n").toByteArray(Charsets.UTF_8)); flush() }
            return read()
        }

        fun login(pass: String = "SECRET-1"): Int { cmd("USER tvshot"); return cmd("PASS $pass").first }

        fun pasvPort(): Int {
            val (code, text) = cmd("EPSV")
            assertEquals(229, code)
            return text.substringAfter("(|||").substringBefore("|").toInt()
        }

        fun readData(port: Int): ByteArray = Socket("127.0.0.1", port).use { d -> d.getInputStream().readBytes() }

        fun close() = s.close()
    }

    private fun client() = Client()

    @Test fun refusesAnonymousAndWrongPassword() {
        val c = client()
        assertEquals(530, c.cmd("PWD").first)
        c.cmd("USER anonymous")
        assertEquals(530, c.cmd("PASS x").first)
        assertEquals(530, c.cmd("LIST").first)
        c.cmd("USER tvshot")
        assertEquals(530, c.cmd("PASS wrong").first)
        assertEquals(230, c.login())
        c.close()
    }

    @Test fun listsDirectoryWithUtf8Names() {
        File(root, "Відпустка 2025.mkv").writeText("12345")
        File(root, "Фото").mkdir()
        val c = client()
        assertEquals(230, c.login())
        assertEquals(200, c.cmd("OPTS UTF8 ON").first)
        val port = c.pasvPort()
        assertEquals(150, c.cmd("LIST").first)
        val text = c.readData(port).toString(Charsets.UTF_8)
        assertEquals(226, c.read().first)
        assertTrue(text, text.contains("Відпустка 2025.mkv"))
        assertTrue(text, text.lines().first().startsWith("drwxr-xr-x"))

        val p2 = c.pasvPort()
        assertEquals(150, c.cmd("MLSD").first)
        val mlsd = c.readData(p2).toString(Charsets.UTF_8)
        c.read()
        assertTrue(mlsd, mlsd.contains("type=file;size=5;") && mlsd.contains("; Відпустка 2025.mkv"))
        c.close()
    }

    @Test fun activeModeConnectsBackToClient() {
        File(root, "a.txt").writeText("hello")
        val c = client()
        c.login()
        java.net.ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1")).use { ss ->
            val p = ss.localPort
            assertEquals(200, c.cmd("PORT 127,0,0,1,${p shr 8},${p and 0xFF}").first)
            assertEquals(150, c.cmd("RETR a.txt").first)
            val got = ss.accept().use { it.getInputStream().readBytes() }
            assertEquals(226, c.read().first)
            assertEquals("hello", got.toString(Charsets.UTF_8))
        }
        java.net.ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1")).use { ss ->
            assertEquals(200, c.cmd("EPRT |1|127.0.0.1|${ss.localPort}|").first)
            assertEquals(150, c.cmd("NLST").first)
            val names = ss.accept().use { it.getInputStream().readBytes() }.toString(Charsets.UTF_8)
            assertEquals(226, c.read().first)
            assertTrue(names, names.contains("a.txt"))
        }
        // Чужий IP і системний порт відхиляються (захист від FTP bounce).
        assertEquals(504, c.cmd("PORT 10,0,0,9,200,10").first)
        assertEquals(504, c.cmd("PORT 127,0,0,1,0,21").first)
        assertEquals(501, c.cmd("PORT garbage").first)
        c.close()
    }

    @Test fun retrievesAndStoresFiles() {
        File(root, "a.bin").writeBytes(ByteArray(100_000) { (it % 251).toByte() })
        val c = client()
        c.login()
        assertEquals("213 100000", c.cmd("SIZE a.bin").let { "${it.first} ${it.second.substring(4)}" })
        val port = c.pasvPort()
        assertEquals(150, c.cmd("RETR a.bin").first)
        val got = c.readData(port)
        assertEquals(226, c.read().first)
        assertEquals(100_000, got.size)
        assertEquals((99_999 % 251).toByte(), got.last())

        val p2 = c.pasvPort()
        assertEquals(150, c.cmd("STOR Новий файл.txt").first)
        Socket("127.0.0.1", p2).use { d -> d.getOutputStream().write("привіт".toByteArray()) }
        assertEquals(226, c.read().first)
        assertEquals("привіт", File(root, "Новий файл.txt").readText())
        c.close()
    }

    @Test fun supportsRestForRetr() {
        File(root, "r.txt").writeText("0123456789")
        val c = client()
        c.login()
        val port = c.pasvPort()
        assertEquals(350, c.cmd("REST 4").first)
        assertEquals(150, c.cmd("RETR r.txt").first)
        assertEquals("456789", c.readData(port).toString(Charsets.UTF_8))
        c.read()
        c.close()
    }

    @Test fun neverEscapesRoot() {
        File(root.parentFile, "secret.txt").writeText("x")
        val c = client()
        c.login()
        assertEquals(550, c.cmd("CWD ..").first)
        assertEquals(550, c.cmd("CDUP").first)
        assertEquals(550, c.cmd("CWD /../").first)
        assertEquals(550, c.cmd("SIZE ../secret.txt").first)
        assertEquals(550, c.cmd("RETR /../secret.txt").first)
        assertEquals(550, c.cmd("DELE ../secret.txt").first)
        assertTrue(File(root.parentFile, "secret.txt").exists())
        assertEquals(257, c.cmd("PWD").first)
        c.close()
    }

    @Test fun managesFilesAndDirectories() {
        File(root, "x.txt").writeText("x")
        val c = client()
        c.login()
        assertEquals(257, c.cmd("MKD Папка").first)
        assertEquals(250, c.cmd("CWD Папка").first)
        assertEquals("257 \"/Папка\" is current directory", c.cmd("PWD").let { "${it.first} ${it.second.substring(4)}" })
        assertEquals(250, c.cmd("CDUP").first)
        assertEquals(350, c.cmd("RNFR x.txt").first)
        assertEquals(250, c.cmd("RNTO Папка/y.txt").first)
        assertTrue(File(root, "Папка/y.txt").isFile)
        assertEquals(550, c.cmd("RMD Папка").first) // не порожня
        assertEquals(250, c.cmd("DELE Папка/y.txt").first)
        assertEquals(250, c.cmd("RMD Папка").first)
        assertEquals(550, c.cmd("RMD /").first)
        assertFalse(File(root, "Папка").exists())
        c.close()
    }

    @Test fun readOnlyRejectsEveryWriteCommand() {
        File(root, "keep.txt").writeText("k")
        readOnly = true
        val c = client()
        c.login()
        for (w in listOf("DELE keep.txt", "MKD d", "RMD d", "RNFR keep.txt", "RNTO z", "STOR new.txt")) {
            assertEquals(w, 550, c.cmd(w).first)
        }
        assertTrue(File(root, "keep.txt").exists())
        assertFalse(File(root, "new.txt").exists())
        // читання лишається доступним
        assertEquals(213, c.cmd("SIZE keep.txt").first)
        c.close()
    }

    @Test fun featAndMisc() {
        val c = client()
        assertEquals(211, c.cmd("FEAT").first)
        assertEquals(215, c.cmd("SYST").first)
        c.login()
        assertEquals(200, c.cmd("TYPE I").first)
        assertEquals(200, c.cmd("NOOP").first)
        assertEquals(504, c.cmd("PORT 1,2,3,4,5,6").first) // чужий IP: захист від FTP bounce
        assertEquals(502, c.cmd("FOO").first)
        assertEquals(221, c.cmd("QUIT").first)
    }

    @Test fun limitsConcurrentSessions() {
        val a = client()
        val b = client()
        val s = Socket().apply { connect(InetSocketAddress("127.0.0.1", server.localPort), 2000); soTimeout = 3000 }
        val line = s.getInputStream().bufferedReader().readLine()
        assertTrue(line, line.startsWith("421"))
        s.close(); a.close(); b.close()
    }
}
