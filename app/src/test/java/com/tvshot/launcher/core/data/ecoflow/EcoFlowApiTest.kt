package com.tvshot.launcher.core.data.ecoflow

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EcoFlowApiTest {

    @Test
    fun loginBodyEncodesPasswordInBase64() {
        val body = EcoFlowApi.loginBody(" a@b.c ", "pass")
        assertTrue(body, body.contains("\"email\":\"a@b.c\""))
        assertTrue(body, body.contains("\"password\":\"cGFzcw==\""))
        assertTrue(body, body.contains("\"scene\":\"IOT_APP\""))
    }

    @Test
    fun parsesLoginAndNumericUserId() {
        val (token, user) = EcoFlowApi.parseLogin(
            200,
            """{"code":"0","message":"Success","data":{"token":"T1","user":{"userId":123456,"name":"K"}}}""",
        )
        assertEquals("T1", token)
        assertEquals("123456", user)
    }

    @Test(expected = EcoFlowAuthException::class)
    fun wrongPasswordIsAuthError() {
        EcoFlowApi.parseLogin(200, """{"code":"2026","message":"Incorrect password"}""")
    }

    @Test(expected = EcoFlowAuthException::class)
    fun http401IsAuthError() {
        EcoFlowApi.parseLogin(401, "")
    }

    @Test(expected = IOException::class)
    fun garbageIsIoError() {
        EcoFlowApi.parseLogin(502, "<html>")
    }

    @Test
    fun parsesCertificationAndRoundTripsSession() {
        val s = EcoFlowApi.parseCertification(
            200,
            """{"code":"0","data":{"url":"mqtt-e.ecoflow.com","port":"8883","certificateAccount":"app-1","certificatePassword":"pw"}}""",
            token = "T1", userId = "42", nowMs = 1000,
        )
        assertEquals("mqtt-e.ecoflow.com", s.mqttHost)
        assertEquals(8883, s.mqttPort)
        assertEquals("/app/42/SN/thing/property/get", s.getTopic("SN"))
        assertEquals("ANDROID_x_42", s.clientId("x"))
        assertEquals(s, EcoFlowApi.decodeSession(EcoFlowApi.encodeSession(s)))
    }

    @Test
    fun sessionExpiresAfterAWeek() {
        val s = EcoFlowSession("t", "u", "h", 1, "a", "p", obtainedAtMs = 0)
        assertTrue(s.isFresh(1000))
        assertTrue(!s.isFresh(EcoFlowSession.MAX_AGE_MS))
    }

    @Test
    fun jsonPayloadParamsAreFlattened() {
        val v = EcoFlowPayload.decode("""{"params":{"pd.soc":87,"inv":{"outputWatts":120}}}""".toByteArray())
        assertEquals(87L, v["pd.soc"])
        assertEquals(120L, v["inv.outputWatts"])
        val snap = QuotaMapper.map(v, 0)
        assertEquals(87, snap.socPercent)
        assertEquals(120, snap.acOutW)
    }
}
