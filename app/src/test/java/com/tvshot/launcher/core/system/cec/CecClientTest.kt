package com.tvshot.launcher.core.system.cec

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CecClientTest {
    private val sent = mutableListOf<String>()
    private val nowMs = 1_797_250_837_000L

    private fun client(
        dump: String?,
        write: Boolean = true,
        granted: Set<String> = emptySet(),
        writable: Boolean = true,
    ) = CecClient(
        granted = { it in granted },
        frameWriter = { b -> sent += b.joinToString(" ") { "%02x".format(it) }; write },
        deviceWritable = { writable },
        logDump = { dump },
        now = { nowMs },
        replyWaitMs = 0,
    )

    /** Рядок журналу з часом [offsetMs] від «зараз» у поясі пристрою, як у `logcat -v time`. */
    private fun line(body: String, offsetMs: Long): String =
        SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date(nowMs + offsetMs)) +
            " D/CEC     ( 4051): [cec_rx_loop]msg:$body "

    @Test
    fun queryPowerReadsFreshReply() = runBlocking {
        assertEquals(Ps3Power.Standby, client(line("84 90 01", 100)).queryPower(8))
        assertEquals(listOf("48 8f"), sent)
    }

    @Test
    fun queryPowerIgnoresStaleReply() = runBlocking {
        assertNull(client(line("84 90 00", -5_000)).queryPower(8))
    }

    @Test
    fun queryPowerNullWithoutReplyOrWrite() = runBlocking {
        assertNull(client("nothing").queryPower(8))
        assertNull(client(line("84 90 00", 100), write = false).queryPower(8))
        assertNull(client(null).queryPower(8))
    }

    @Test
    fun findPs3AsksAllCandidatesAndCachesSony() = runBlocking {
        val c = client(line("bf 87 08 00 46", 200))
        assertEquals(11, c.findPs3())
        assertEquals(listOf("48 8c", "4b 8c", "49 8c"), sent)
        assertEquals(11, c.ps3Address)
        sent.clear()
        assertEquals(11, c.findPs3())
        assertTrue(sent.isEmpty())
    }

    @Test
    fun findPs3IgnoresOtherVendors() = runBlocking {
        assertNull(client(line("8f 87 00 80 45", 200)).findPs3())
    }

    @Test
    fun availableNeedsBothPermissions() {
        assertFalse(client(null).available)
        assertFalse(client(null, granted = setOf(CecClient.READ_LOGS), writable = false).available)
        assertTrue(client(null, granted = setOf(CecClient.READ_LOGS)).available)
    }

    @Test
    fun malformedFrameIsNotSent() = runBlocking {
        assertFalse(client(null).send("48 zz"))
        assertFalse(client(null).send(""))
        assertTrue(sent.isEmpty())
    }

    @Test
    fun frameBytesParsesHex() {
        val bytes = Ps3Logic.frameBytes(" 48  8f ")!!
        assertEquals(listOf(0x48, 0x8f), bytes.map { it.toInt() and 0xFF })
        assertNull(Ps3Logic.frameBytes("123"))
    }

    @Test
    fun hdmiPortFromPhysicalAddress() = runBlocking {
        assertEquals(2, client(line("8f 84 20 00 04", 100)).queryHdmiPort(8))
    }
}
