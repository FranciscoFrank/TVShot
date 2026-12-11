package com.tvshot.launcher.core.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackPositionsTest {
    private fun rec(path: String = "/a.mkv", pos: Long, dur: Long = 100_000L, saved: Long = 1L, size: Long = 10, mtime: Long = 5) =
        PlaybackRecord(path, size, mtime, pos, dur, saved)

    @Test fun fractionAndWatchedThreshold() {
        assertEquals(0.5f, rec(pos = 50_000).fraction(), 0.0001f)
        assertFalse(rec(pos = 94_000).isWatched())
        assertTrue(rec(pos = 95_000).isWatched())
        assertFalse(rec(pos = 50_000, dur = 0).isWatched())
    }

    @Test fun resumeSkipsStartAndWatched() {
        assertNull(rec(pos = 9_000).resumePositionMs())
        assertEquals(10_000L, rec(pos = 10_000).resumePositionMs())
        assertNull(rec(pos = 96_000).resumePositionMs())
    }

    @Test fun progressOnlyForStartedUnwatched() {
        val book = PositionBook.Empty.with(rec(pos = 40_000))
        assertEquals(0.4f, book.progressFor("/a.mkv", 10, 5)!!, 0.0001f)
        val done = book.with(rec(pos = 99_000))
        assertNull(done.progressFor("/a.mkv", 10, 5))
        assertTrue(done.isWatched("/a.mkv", 10, 5))
    }

    @Test fun changedFileInvalidatesRecord() {
        val book = PositionBook.Empty.with(rec(pos = 40_000))
        assertNull(book.progressFor("/a.mkv", 11, 5))
        assertNull(book.resumeFor("/a.mkv", 10, 6))
        assertEquals(40_000L, book.resumeFor("/a.mkv", 10, 5))
    }

    @Test fun earlyPositionWithoutHistoryIsIgnoredButOverwritesExisting() {
        val empty = PositionBook.Empty.with(rec(pos = 3_000))
        assertEquals(0, empty.size)
        val reset = PositionBook.Empty.with(rec(pos = 40_000)).with(rec(pos = 2_000, saved = 2))
        assertEquals(1, reset.size)
        assertNull(reset.resumeFor("/a.mkv", 10, 5))
    }

    @Test fun trimsOldestBeyondLimit() {
        var book = PositionBook.Empty
        for (i in 1..5) book = book.with(rec(path = "/f$i", pos = 20_000, saved = i.toLong()), maxRecords = 3)
        assertEquals(setOf("/f3", "/f4", "/f5"), book.all().map { it.path }.toSet())
    }

    @Test fun withoutRemoves() {
        val book = PositionBook.Empty.with(rec(pos = 40_000)).without("/a.mkv")
        assertEquals(0, book.size)
    }

    @Test fun jsonRoundTrip() {
        val book = PositionBook.Empty.with(rec(pos = 40_000)).with(rec(path = "/б ї.mp4", pos = 20_000))
        val back = PositionBook.decode(book.encode())
        assertEquals(2, back.size)
        assertEquals(20_000L, back.resumeFor("/б ї.mp4", 10, 5))
    }

    @Test fun corruptJsonGivesEmptyBook() {
        assertEquals(0, PositionBook.decode("{oops").size)
        assertEquals(0, PositionBook.decode(null).size)
    }
}
