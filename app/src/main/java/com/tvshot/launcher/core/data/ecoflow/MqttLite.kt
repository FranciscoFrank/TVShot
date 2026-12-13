package com.tvshot.launcher.core.data.ecoflow

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/** Брокер відхилив логін або пароль MQTT (CONNACK 4/5): потрібен новий вхід в акаунт. */
class MqttAuthException(message: String) : IOException(message)

/**
 * Мінімальний MQTT 3.1.1 (LN-25.3.2): лише те, що потрібно для брокера застосунку EcoFlow —
 * CONNECT, SUBSCRIBE, PUBLISH (QoS 0/1), PUBACK, PINGREQ, DISCONNECT. Paho не беремо: ~200 КБ і
 * власні потоки заради п'яти пакетів. Тут лише чисте кодування й розбір, без мережі.
 */
object MqttCodec {
    const val CONNECT = 1
    const val CONNACK = 2
    const val PUBLISH = 3
    const val PUBACK = 4
    const val SUBSCRIBE = 8
    const val SUBACK = 9
    const val PINGREQ = 12
    const val PINGRESP = 13
    const val DISCONNECT = 14

    /** Пакет: тип (старші 4 біти), прапорці (молодші 4) і тіло без фіксованого заголовка. */
    class Packet(val type: Int, val flags: Int, val body: ByteArray)

    class Publish(val topic: String, val payload: ByteArray, val qos: Int, val packetId: Int)

    fun connect(clientId: String, user: String, password: String, keepAliveSec: Int): ByteArray {
        val b = Body()
        b.string("MQTT")
        b.byte(4) // рівень протоколу 3.1.1
        b.byte(0x80 or 0x40 or 0x02) // логін, пароль, чиста сесія
        b.short(keepAliveSec)
        b.string(clientId)
        b.string(user)
        b.string(password)
        return frame(CONNECT shl 4, b.bytes())
    }

    fun subscribe(packetId: Int, topics: List<String>, qos: Int = 1): ByteArray {
        val b = Body()
        b.short(packetId)
        for (t in topics) {
            b.string(t)
            b.byte(qos)
        }
        return frame((SUBSCRIBE shl 4) or 0x02, b.bytes())
    }

    fun publish(topic: String, payload: ByteArray, qos: Int, packetId: Int): ByteArray {
        val b = Body()
        b.string(topic)
        if (qos > 0) b.short(packetId)
        b.raw(payload)
        return frame((PUBLISH shl 4) or (qos shl 1), b.bytes())
    }

    fun puback(packetId: Int): ByteArray = frame(PUBACK shl 4, Body().apply { short(packetId) }.bytes())

    val pingreq: ByteArray = byteArrayOf((PINGREQ shl 4).toByte(), 0)
    val disconnect: ByteArray = byteArrayOf((DISCONNECT shl 4).toByte(), 0)

    /** Код повернення CONNACK: 0 = прийнято, 4 = поганий логін/пароль, 5 = не авторизовано. */
    fun connackCode(p: Packet): Int = if (p.body.size >= 2) p.body[1].toInt() and 0xff else -1

    fun parsePublish(p: Packet): Publish {
        val qos = (p.flags shr 1) and 3
        var pos = 0
        val len = ((p.body[0].toInt() and 0xff) shl 8) or (p.body[1].toInt() and 0xff)
        pos += 2
        if (pos + len > p.body.size) throw IOException("bad PUBLISH topic length")
        val topic = String(p.body, pos, len, Charsets.UTF_8)
        pos += len
        var id = 0
        if (qos > 0) {
            if (pos + 2 > p.body.size) throw IOException("bad PUBLISH packet id")
            id = ((p.body[pos].toInt() and 0xff) shl 8) or (p.body[pos + 1].toInt() and 0xff)
            pos += 2
        }
        return Publish(topic, p.body.copyOfRange(pos, p.body.size), qos, id)
    }

    /** Читає один пакет; кидає [EOFException], коли з'єднання закрито. */
    fun read(input: InputStream): Packet {
        val first = input.read()
        if (first < 0) throw EOFException("MQTT closed")
        var length = 0
        var multiplier = 1
        var count = 0
        while (true) {
            val b = input.read()
            if (b < 0) throw EOFException("MQTT closed")
            length += (b and 0x7f) * multiplier
            if (b and 0x80 == 0) break
            multiplier *= 128
            if (++count >= 4) throw IOException("bad remaining length")
        }
        if (length > MAX_PACKET) throw IOException("packet too large: $length")
        val body = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = input.read(body, read, length - read)
            if (n < 0) throw EOFException("MQTT closed")
            read += n
        }
        return Packet(first ushr 4, first and 0x0f, body)
    }

    internal fun frame(header: Int, body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(body.size + 5)
        out.write(header)
        var len = body.size
        do {
            var digit = len % 128
            len /= 128
            if (len > 0) digit = digit or 0x80
            out.write(digit)
        } while (len > 0)
        out.write(body)
        return out.toByteArray()
    }

    private class Body {
        private val out = ByteArrayOutputStream()
        fun byte(v: Int) = out.write(v)
        fun short(v: Int) {
            out.write((v shr 8) and 0xff)
            out.write(v and 0xff)
        }
        fun string(s: String) {
            val b = s.toByteArray(Charsets.UTF_8)
            short(b.size)
            out.write(b)
        }
        fun raw(b: ByteArray) = out.write(b)
        fun bytes(): ByteArray = out.toByteArray()
    }

    /** Знімок DELTA 3 — десятки КБ; більше вважаємо збоєм. */
    private const val MAX_PACKET = 1 shl 20
}

/**
 * З'єднання з брокером по TLS. Блокуюче: [connect] і [readLoop] викликаються з фонового потоку
 * (корутина на `Dispatchers.IO`), [publish]/[ping]/[close] — з будь-якого.
 */
class MqttLiteConnection(private val host: String, private val port: Int) {
    private var socket: SSLSocket? = null
    private var output: OutputStream? = null
    private var input: InputStream? = null
    private var nextId = 1

    fun connect(clientId: String, user: String, password: String, keepAliveSec: Int) {
        val s = SSLSocketFactory.getDefault().createSocket() as SSLSocket
        try {
            s.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
            s.soTimeout = (keepAliveSec * 1_500)
            // createSocket(host, port) на API 23 сам вмикає SNI, а голий connect — ні: ставимо явно.
            runCatching { s.javaClass.getMethod("setHostname", String::class.java).invoke(s, host) }
            s.startHandshake()
            // Сирий SSLSocket ім'я хоста не перевіряє: робимо те саме, що HttpsURLConnection.
            if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(host, s.session)) {
                throw IOException("TLS: certificate does not match $host")
            }
            socket = s
            input = s.inputStream.buffered()
            output = s.outputStream
            write(MqttCodec.connect(clientId, user, password, keepAliveSec))
            val ack = MqttCodec.read(input!!)
            if (ack.type != MqttCodec.CONNACK) throw IOException("expected CONNACK, got ${ack.type}")
            when (val code = MqttCodec.connackCode(ack)) {
                0 -> Unit
                4, 5 -> throw MqttAuthException("MQTT rejected credentials ($code)")
                else -> throw IOException("CONNACK $code")
            }
        } catch (e: Exception) {
            runCatching { s.close() }
            socket = null
            throw e
        }
    }

    fun subscribe(topics: List<String>) = write(MqttCodec.subscribe(newId(), topics))

    fun publish(topic: String, payload: ByteArray, qos: Int = 1) =
        write(MqttCodec.publish(topic, payload, qos, if (qos > 0) newId() else 0))

    fun ping() = write(MqttCodec.pingreq)

    /** Читає, доки з'єднання живе; кидає виняток, коли воно обірвалося. */
    fun readLoop(onPublish: (MqttCodec.Publish) -> Unit) {
        val i = input ?: throw IOException("not connected")
        while (true) {
            val p = MqttCodec.read(i)
            if (p.type == MqttCodec.PUBLISH) {
                val msg = MqttCodec.parsePublish(p)
                if (msg.qos == 1) write(MqttCodec.puback(msg.packetId))
                onPublish(msg)
            }
        }
    }

    fun close() {
        runCatching { write(MqttCodec.disconnect) }
        runCatching { socket?.close() }
        socket = null
    }

    @Synchronized
    private fun newId(): Int {
        val id = nextId
        nextId = if (nextId >= 65_535) 1 else nextId + 1
        return id
    }

    @Synchronized
    private fun write(bytes: ByteArray) {
        val o = output ?: throw IOException("not connected")
        o.write(bytes)
        o.flush()
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
    }
}
