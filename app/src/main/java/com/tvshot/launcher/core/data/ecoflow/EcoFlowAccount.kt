package com.tvshot.launcher.core.data.ecoflow

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** E-mail чи пароль відхилено: повторювати без виправлення немає сенсу. */
class EcoFlowAuthException(message: String) : IOException(message)

/** Сесія застосунку EcoFlow: токен і дані для MQTT-брокера. Зберігається лише зашифрованою. */
@Serializable
data class EcoFlowSession(
    val token: String,
    val userId: String,
    val mqttHost: String,
    val mqttPort: Int,
    val mqttUser: String,
    val mqttPassword: String,
    val obtainedAtMs: Long,
) {
    fun clientId(installId: String): String = "ANDROID_${installId}_$userId"

    /** Тема, куди станція сама шле зміни. */
    fun propertyTopic(sn: String) = "/app/device/property/$sn"

    /** Запит повного знімка й відповідь на нього (так робить застосунок EcoFlow). */
    fun getTopic(sn: String) = "/app/$userId/$sn/thing/property/get"
    fun getReplyTopic(sn: String) = "/app/$userId/$sn/thing/property/get_reply"

    fun isFresh(nowMs: Long): Boolean = nowMs - obtainedAtMs in 0 until MAX_AGE_MS

    companion object {
        const val MAX_AGE_MS = 7 * 24 * 60 * 60_000L
    }
}

/**
 * Вхід тим самим шляхом, що й застосунок EcoFlow (неофіційно; так само робить EcoWi й інтеграція
 * Home Assistant `tolwi/hassio-ecoflow-cloud`):
 *  1. `POST https://api.ecoflow.com/auth/login` {email, password: base64, scene: IOT_APP, userType: ECOFLOW}
 *  2. `GET /iot-auth/app/certification?userId=…` (Bearer) → MQTT host/port/логін/пароль.
 * Сертифікат `*.ecoflow.com` від DigiCert Global Root G2, що є в системному сховищі приставки.
 */
object EcoFlowApi {
    const val HOST = "api.ecoflow.com"

    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalEncodingApi::class)
    fun loginBody(email: String, password: String): String = buildJsonObject {
        put("email", email.trim())
        put("password", Base64.encode(password.toByteArray(Charsets.UTF_8)))
        put("scene", "IOT_APP")
        put("userType", "ECOFLOW")
    }.toString()

    /** `(token, userId)` з відповіді входу або [EcoFlowAuthException]/[IOException]. */
    fun parseLogin(status: Int, body: String): Pair<String, String> {
        val data = checkOk(status, body, auth = true)
        val token = data.str("token") ?: throw IOException("login: no token")
        val user = data["user"] as? JsonObject ?: throw IOException("login: no user")
        val userId = user.str("userId") ?: throw IOException("login: no userId")
        return token to userId
    }

    fun parseCertification(status: Int, body: String, token: String, userId: String, nowMs: Long): EcoFlowSession {
        val d = checkOk(status, body, auth = false)
        return EcoFlowSession(
            token = token,
            userId = userId,
            mqttHost = d.str("url") ?: throw IOException("certification: no url"),
            mqttPort = d.str("port")?.toIntOrNull() ?: 8883,
            mqttUser = d.str("certificateAccount").orEmpty(),
            mqttPassword = d.str("certificatePassword").orEmpty(),
            obtainedAtMs = nowMs,
        )
    }

    /** Мережа; лише з фонового потоку. */
    fun login(email: String, password: String, nowMs: Long = System.currentTimeMillis()): EcoFlowSession {
        val (s1, b1) = request("POST", "/auth/login", body = loginBody(email, password))
        val (token, userId) = parseLogin(s1, b1)
        val (s2, b2) = request("GET", "/iot-auth/app/certification?userId=" + URLEncoder.encode(userId, "UTF-8"), token = token)
        return parseCertification(s2, b2, token, userId, nowMs)
    }

    fun encodeSession(s: EcoFlowSession): String = json.encodeToString(EcoFlowSession.serializer(), s)

    fun decodeSession(text: String): EcoFlowSession? =
        runCatching { json.decodeFromString(EcoFlowSession.serializer(), text) }.getOrNull()

    private fun checkOk(status: Int, body: String, auth: Boolean): JsonObject {
        if (status == 401 || status == 403) throw EcoFlowAuthException("HTTP $status")
        val o = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw IOException("HTTP $status: ${body.take(120)}")
        val code = o.str("code")
        val message = o.str("message").orEmpty()
        val ok = status in 200..299 && if (code != null) code == "0" else message.equals("success", ignoreCase = true)
        if (!ok) {
            val text = "${message.ifBlank { "HTTP $status" }} (code=$code)"
            // API відповіло кодом помилки на вході — це неправильні e-mail чи пароль.
            throw if (auth && code != null) EcoFlowAuthException(text) else IOException(text)
        }
        return o["data"] as? JsonObject ?: throw IOException("no data")
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.takeIf(String::isNotBlank)

    private fun request(method: String, path: String, body: String? = null, token: String? = null): Pair<Int, String> {
        val conn = URL("https://$HOST$path").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("lang", "en_US")
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            return status to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally {
            conn.disconnect()
        }
    }
}

/** Повідомлення брокера → іменовані значення: protobuf (DELTA 3) або JSON (старші моделі). */
object EcoFlowPayload {
    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalEncodingApi::class)
    fun decode(payload: ByteArray): Map<String, Any?> {
        if (payload.isEmpty()) return emptyMap()
        if (payload[0] == '{'.code.toByte()) {
            val o = runCatching { json.parseToJsonElement(String(payload, Charsets.UTF_8)) as? JsonObject }.getOrNull()
            if (o != null) {
                val body = (o["params"] as? JsonObject)
                    ?: ((o["data"] as? JsonObject)?.get("quotaMap") as? JsonObject)
                    ?: (o["param"] as? JsonObject) ?: o
                return QuotaMapper.flatten(toMap(body))
            }
        }
        // Деякі прошивки загортають кадр protobuf у base64.
        if (looksLikeBase64(payload)) {
            val raw = runCatching { Base64.decode(payload) }.getOrNull()
            if (raw != null) {
                val d = Delta3Codec.decode(raw)
                if (d.values.isNotEmpty()) return d.values
            }
        }
        return Delta3Codec.decode(payload).values
    }

    internal fun toMap(o: JsonObject): Map<String, Any?> = o.mapValues { (_, v) -> unwrap(v) }

    private fun unwrap(v: JsonElement): Any? = when (v) {
        is JsonObject -> toMap(v)
        is JsonArray -> v.map(::unwrap)
        is JsonNull -> null
        is JsonPrimitive -> when {
            v.isString -> v.content
            v.booleanOrNull != null -> v.booleanOrNull
            v.longOrNull != null -> v.longOrNull
            else -> v.doubleOrNull
        }
    }

    private fun looksLikeBase64(b: ByteArray): Boolean =
        b.size % 4 == 0 && b.size >= 8 && b.all {
            val c = it.toInt().toChar()
            c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '+' || c == '/' || c == '='
        }
}
