package com.tvshot.launcher.core.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NavTest {
    @Test fun popNeverRemovesRoot() {
        val s = NavStack("home")
        assertSame(s, s.pop())
        assertFalse(s.canPop)
    }

    @Test fun pushAndPop() {
        val s = NavStack("home").push("a").push("b")
        assertEquals("b", s.top)
        assertEquals("a", s.pop().top)
        assertEquals("home", s.pop().pop().top)
        assertEquals(3, s.size)
    }

    @Test fun replaceKeepsDepth() {
        val s = NavStack("home").push("a").replaceTop("b")
        assertEquals(listOf("home", "b"), s.toList())
    }

    @Test fun replaceOnRootPushesInstead() {
        assertEquals(listOf("home", "x"), NavStack("home").replaceTop("x").toList())
    }

    @Test fun navigatorBackOnHomeDoesNothing() {
        val n = Navigator()
        assertFalse(n.pop())
        assertEquals(Screen.Home, n.top.screen)
    }

    @Test fun navigatorPopToRootReturnsHome() {
        val n = Navigator()
        n.push(Screen.Media)
        n.push(Screen.Idle)
        n.popToRoot()
        assertEquals(Screen.Home, n.top.screen)
        assertFalse(n.canPop)
        n.popToRoot()
        assertEquals(Screen.Home, n.top.screen)
    }

    @Test fun navigatorIgnoresDuplicatePush() {
        val n = Navigator()
        n.push(Screen.Media)
        n.push(Screen.Media)
        assertEquals(2, n.stack.size)
        assertTrue(n.pop())
        assertEquals(Screen.Home, n.top.screen)
    }

    @Test fun navigatorEntryIdsAreUnique() {
        val n = Navigator()
        n.push(Screen.Media)
        val first = n.top.id
        n.pop()
        n.push(Screen.Media)
        assertTrue(n.top.id != first)
    }

    @Test fun sectionRouting() {
        assertEquals(Screen.Settings(SettingsPage.Clock), Screen.forSection("clock"))
        assertEquals(Screen.Settings(SettingsPage.Island), Screen.forSection("island"))
        assertEquals(Screen.Settings(SettingsPage.Home), Screen.forSection("home"))
        assertEquals(Screen.Settings(SettingsPage.Media), Screen.forSection("media"))
        assertNull(Screen.forSection("unknown"))
    }

    @Test fun debugNames() {
        assertEquals(Screen.Idle, Screen.forDebugName("IDLE"))
        assertNull(Screen.forDebugName(null))
        assertNull(Screen.forDebugName("nope"))
    }
}
