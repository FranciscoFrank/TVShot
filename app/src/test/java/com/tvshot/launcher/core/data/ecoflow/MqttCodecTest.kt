package com.tvshot.launcher.core.data.ecoflow

import java.io.ByteArrayInputStream
import java.io.EOFException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class MqttCodecTest {

    @Test
    fun connectMatchesSpecLayout() {
        val p = MqttCodec.connect("c", "u", "p", 60)
        val expected = byteArrayOf(
            0x10, 19,
            0, 4, 'M'.code.toByte(), 'Q'.code.toByte(), 'T'.code.toByte(), 'T'.code.toByte(),
            4, 0xC2.toByte(), 0, 60,
            0, 1, 'c'.code.toByte(),
            0, 1, 'u'.code.toByte(),
            0, 1, 'p'.code.toByte(),
        )
        assertArrayEquals(expected, p)
    }

    @Test
    fun remainingLengthUsesVarintAbove127() {
        val f = MqttCodec.frame(0x30, ByteArray(321))
        assertEquals(0xC1, f[1].toInt() and 0xff) // 321 = 0x41 | 0x80, 0x02
        assertEquals(0x02, f[2].toInt())
        assertEquals(3 + 321, f.size)
    }

    @Test
    fun publishRoundTripWithQos1() {
        val payload = byteArrayOf(1, 2, 3)
        val bytes = MqttCodec.publish("/app/device/property/SN1", payload, qos = 1, packetId = 7)
        val packet = MqttCodec.read(ByteArrayInputStream(bytes))
        assertEquals(MqttCodec.PUBLISH, packet.type)
        val msg = MqttCodec.parsePublish(packet)
        assertEquals("/app/device/property/SN1", msg.topic)
        assertEquals(1, msg.qos)
        assertEquals(7, msg.packetId)
        assertArrayEquals(payload, msg.payload)
    }

    @Test
    fun publishQos0HasNoPacketId() {
        val bytes = MqttCodec.publish("t", byteArrayOf(9), qos = 0, packetId = 0)
        val msg = MqttCodec.parsePublish(MqttCodec.read(ByteArrayInputStream(bytes)))
        assertEquals(0, msg.qos)
        assertArrayEquals(byteArrayOf(9), msg.payload)
    }

    @Test
    fun subscribeCarriesTopicsAndQos() {
        val p = MqttCodec.read(ByteArrayInputStream(MqttCodec.subscribe(3, listOf("a", "bc"))))
        assertEquals(MqttCodec.SUBSCRIBE, p.type)
        assertEquals(2, p.flags)
        assertArrayEquals(byteArrayOf(0, 3, 0, 1, 'a'.code.toByte(), 1, 0, 2, 'b'.code.toByte(), 'c'.code.toByte(), 1), p.body)
    }

    @Test
    fun connackCodes() {
        val ok = MqttCodec.read(ByteArrayInputStream(byteArrayOf(0x20, 2, 0, 0)))
        val bad = MqttCodec.read(ByteArrayInputStream(byteArrayOf(0x20, 2, 0, 5)))
        assertEquals(0, MqttCodec.connackCode(ok))
        assertEquals(5, MqttCodec.connackCode(bad))
    }

    @Test(expected = EOFException::class)
    fun truncatedPacketIsEof() {
        MqttCodec.read(ByteArrayInputStream(byteArrayOf(0x30, 10, 0, 1)))
    }
}
