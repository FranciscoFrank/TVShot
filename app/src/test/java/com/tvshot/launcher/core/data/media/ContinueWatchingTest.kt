package com.tvshot.launcher.core.data.media

import org.junit.Assert.assertEquals
import org.junit.Test

class ContinueWatchingTest {
    private fun rec(path: String, pos: Long, dur: Long = 100_000, saved: Long = 0, size: Long = 1, mtime: Long = 1) =
        PlaybackRecord(path, size, mtime, pos, dur, saved)

    @Test
    fun keepsUnfinishedVideosNewestFirst() {
        val records = listOf(
            rec("/u/a.mp4", 30_000, saved = 1),
            rec("/u/b.mkv", 40_000, saved = 3),
            rec("/u/done.mp4", 99_000, saved = 5),
            rec("/u/start.mp4", 5_000, saved = 6),
            rec("/u/song.mp3", 30_000, saved = 7),
        )
        assertEquals(listOf("/u/b.mkv", "/u/a.mp4"), ContinueWatching.candidates(records).map { it.path })
    }

    @Test
    fun dropsMissingOrReplacedFilesAndLimits() {
        val records = (1..6).map { rec("/u/$it.mp4", 30_000, saved = it.toLong()) } + rec("/u/changed.mp4", 30_000, saved = 10)
        val stat = { p: String ->
            when (p) {
                "/u/6.mp4" -> null
                "/u/changed.mp4" -> ContinueWatching.FileStat(2, 1)
                else -> ContinueWatching.FileStat(1, 1)
            }
        }
        assertEquals(listOf("/u/5.mp4", "/u/4.mp4", "/u/3.mp4"), ContinueWatching.pick(records, limit = 3, stat = stat).map { it.path })
    }
}
