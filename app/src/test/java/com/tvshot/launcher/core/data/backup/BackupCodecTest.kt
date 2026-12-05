package com.tvshot.launcher.core.data.backup

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val sample = """
        {
          "schemaVersion": 1, "schemaMinor": 0, "appVersion": "0.1.0", "createdAt": "2026-12-05T10:30:00",
          "appearance": {"theme": "Dark", "accent": "Moss", "animation": "Full", "backgroundPattern": false, "uiMode": "Simple"},
          "pinned": ["com.netflix.mediaclient", "builtin:media"],
          "hiddenApps": ["com.a", "com.b"],
          "weather": {"city": {"name": "Київ", "region": "Київська", "latitude": 50.45, "longitude": 30.52}, "enabled": true, "fahrenheit": true}
        }
    """.trimIndent()

    private fun ok(text: String) = (BackupCodec.decode(text) as BackupParseResult.Ok).document

    @Test
    fun decode_fullSample() {
        val d = ok(sample)
        assertEquals("Dark", d.appearance?.theme)
        assertEquals(listOf("com.netflix.mediaclient", "builtin:media"), d.pinned)
        assertEquals("Київ", d.weather?.city?.name)
        assertEquals(true, d.weather?.fahrenheit)
    }

    @Test
    fun roundTrip() {
        val d = ok(sample)
        assertEquals(d, ok(BackupCodec.encode(d)))
    }

    @Test
    fun unknownFieldsAreIgnored_andMissingAreNull() {
        val d = ok("""{"schemaVersion":1,"future":{"x":1},"appearance":{"theme":"Light","hologram":true}}""")
        assertEquals("Light", d.appearance?.theme)
        assertNull(d.appearance?.accent)
        assertNull(d.pinned)
        assertNull(d.weather)
    }

    @Test
    fun newerMinorIsAccepted() {
        assertTrue(BackupCodec.decode("""{"schemaVersion":1,"schemaMinor":7}""") is BackupParseResult.Ok)
    }

    @Test
    fun newerMajorIsRefused() {
        val r = BackupCodec.decode("""{"schemaVersion":2}""")
        assertEquals(BackupParseResult.TooNew(2), r)
    }

    @Test
    fun garbageIsInvalid() {
        assertEquals(BackupParseResult.Invalid, BackupCodec.decode("not json"))
        assertEquals(BackupParseResult.Invalid, BackupCodec.decode("[1,2]"))
        assertEquals(BackupParseResult.Invalid, BackupCodec.decode("{}"))
        assertEquals(BackupParseResult.Invalid, BackupCodec.decode("""{"schemaVersion":0}"""))
        assertEquals(BackupParseResult.Invalid, BackupCodec.decode("""{"schemaVersion":1,"pinned":"oops"}"""))
    }

    @Test
    fun encodedSchemaHasNoPinFields() {
        val text = BackupCodec.encode(ok(sample)).lowercase()
        assertFalse(text.contains("pin_"))
        assertFalse(text.contains("hash"))
        assertFalse(text.contains("salt"))
    }

    @Test
    fun fileName_isPadded() {
        assertEquals("tvshot-backup-20261205-0930.json", backupFileName(LocalDateTime.of(2026, 12, 5, 9, 30)))
        assertTrue(isBackupFileName("tvshot-backup-20261205-0930.json"))
        assertFalse(isBackupFileName("photo.json"))
        assertFalse(isBackupFileName("tvshot-backup-1.txt"))
    }
}
