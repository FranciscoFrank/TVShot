package com.tvshot.launcher.core.data.pins

import org.junit.Assert.assertEquals
import org.junit.Test

class PinsTest {
    private fun pkg(p: String) = PinRef.Package(p)
    private val cast = PinRef.Builtin(BuiltinId.Cast)
    private val media = PinRef.Builtin(BuiltinId.Media)

    @Test
    fun defaultsWithEverythingInstalledKeepOrder() {
        val installed = setOf("tv.sweet.player", "com.netflix.mediaclient", "com.google.android.youtube", "x.y")
        assertEquals(
            listOf(pkg("com.google.android.youtube"), cast, media, pkg("tv.sweet.player"), pkg("com.netflix.mediaclient")),
            DefaultPins.resolve(installed),
        )
    }

    @Test
    fun defaultsSkipMissingAppsButKeepBuiltins() {
        assertEquals(listOf(cast, media), DefaultPins.resolve(emptySet()))
        assertEquals(listOf(cast, media, pkg("tv.sweet.player")), DefaultPins.resolve(setOf("tv.sweet.player")))
    }

    @Test
    fun smartTubeAliasesAreUsedWhenYoutubeIsAbsent() {
        assertEquals(pkg("com.teamsmart.videomanager.tv"), DefaultPins.resolve(setOf("com.teamsmart.videomanager.tv")).first())
        assertEquals(pkg("org.smarttube.beta"), DefaultPins.resolve(setOf("org.smarttube.beta")).first())
        assertEquals(
            pkg("com.google.android.youtube"),
            DefaultPins.resolve(setOf("org.smarttube.beta", "com.google.android.youtube")).first(),
        )
    }

    @Test
    fun codecRoundTrip() {
        val pins = listOf(pkg("com.a.b"), cast, pkg("c.d"), media)
        assertEquals(pins, PinCodec.decode(PinCodec.encode(pins)))
        assertEquals("com.a.b,builtin:cast", PinCodec.encode(listOf(pkg("com.a.b"), cast)))
    }

    @Test
    fun codecHandlesEmptyUnknownAndDuplicates() {
        assertEquals(emptyList<PinRef>(), PinCodec.decode(""))
        assertEquals(listOf(pkg("a")), PinCodec.decode("a, ,builtin:unknown,a"))
    }
}
