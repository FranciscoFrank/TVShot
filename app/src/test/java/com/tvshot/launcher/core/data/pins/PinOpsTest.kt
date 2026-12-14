package com.tvshot.launcher.core.data.pins

import org.junit.Assert.assertEquals
import org.junit.Test

class PinOpsTest {
    private fun pkg(p: String) = PinRef.Package(p)
    private val cast = PinRef.Builtin(BuiltinId.Cast)
    private val media = PinRef.Builtin(BuiltinId.Media)
    private val all: (PinRef) -> Boolean = { true }

    @Test
    fun missingBuiltinsListsUnpinnedOnes() {
        assertEquals(listOf(BuiltinId.Cast, BuiltinId.Media, BuiltinId.Radio), PinOps.missingBuiltins(listOf(pkg("a"))))
        assertEquals(listOf(BuiltinId.Media, BuiltinId.Radio), PinOps.missingBuiltins(listOf(cast)))
        assertEquals(listOf(BuiltinId.Radio), PinOps.missingBuiltins(listOf(cast, media)))
    }

    @Test
    fun pinAppendsOnceAndUnpinRemoves() {
        val pins = listOf(pkg("a"), cast)
        assertEquals(listOf(pkg("a"), cast, pkg("b")), PinOps.pin(pins, pkg("b")))
        assertEquals(pins, PinOps.pin(pins, pkg("a")))
        assertEquals(listOf(pkg("a")), PinOps.unpin(pins, cast))
        assertEquals(pins, PinOps.unpin(pins, pkg("zzz")))
    }

    @Test
    fun moveSwapsWithNeighbour() {
        val pins = listOf(pkg("a"), cast, media, pkg("b"))
        assertEquals(listOf(pkg("a"), media, cast, pkg("b")), PinOps.move(pins, media, -1, all))
        assertEquals(listOf(pkg("a"), cast, pkg("b"), media), PinOps.move(pins, media, 1, all))
    }

    @Test
    fun moveDoesNothingAtEdgesOrForUnknown() {
        val pins = listOf(pkg("a"), cast)
        assertEquals(pins, PinOps.move(pins, pkg("a"), -1, all))
        assertEquals(pins, PinOps.move(pins, cast, 1, all))
        assertEquals(pins, PinOps.move(pins, pkg("x"), 1, all))
        assertEquals(pins, PinOps.move(pins, cast, 0, all))
    }

    @Test
    fun moveSkipsPinsThatAreNotVisible() {
        // "gone" — видалений застосунок: плитки немає, тож сусід — «b».
        val pins = listOf(pkg("a"), pkg("gone"), pkg("b"))
        val visible: (PinRef) -> Boolean = { it != pkg("gone") }
        assertEquals(listOf(pkg("b"), pkg("gone"), pkg("a")), PinOps.move(pins, pkg("a"), 1, visible))
        assertEquals(listOf(pkg("b"), pkg("gone"), pkg("a")), PinOps.move(pins, pkg("b"), -1, visible))
    }

    @Test
    fun moveOfInvisibleRefIsIgnored() {
        val pins = listOf(pkg("a"), pkg("gone"))
        assertEquals(pins, PinOps.move(pins, pkg("gone"), -1) { it != pkg("gone") })
    }
}
