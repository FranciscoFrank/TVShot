package com.tvshot.launcher.core.system

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SystemMonitorTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val storage = StorageStats(freeBytes = 4_000_000_000L, totalBytes = 6_000_000_000L)

    private fun thermalTree(type: String, temp: String): File {
        val root = tmp.newFolder()
        val zone = File(root, "thermal_zone0").apply { mkdirs() }
        File(zone, "type").writeText("$type\n")
        File(zone, "temp").writeText("$temp\n")
        return root
    }

    private fun monitor(
        stat: String = fixturePath("stat_1.txt"),
        meminfo: String = fixturePath("meminfo.txt"),
        thermal: String = thermalTree("soc_thermal", "59000").path,
    ) = SystemMonitor(
        statPath = stat,
        meminfoPath = meminfo,
        thermalRoot = thermal,
        readStorage = { storage },
    )

    private fun fixturePath(name: String) = SystemTestData.fixture(name).path

    @Test
    fun firstSampleHasCorrectCoreCountAndNullLoad() {
        val sample = monitor().sample(prev = null).snapshot
        assertEquals(1, sample.cpuPerCore.size)
        assertNull(sample.cpuPerCore[0])
    }

    @Test
    fun secondSampleReadsDeltaFromFixtures() {
        val first = monitor().sample(prev = null)
        // Другий знімок — stat_2 з того самого пристрою; prev береться з першого.
        val second = monitor(stat = fixturePath("stat_2.txt")).sample(prev = first.cpuTimes)
        val load = second.snapshot.cpuPerCore.single()!!
        assertTrue(load in 0f..1f)
        assertEquals(48f / 216f, load, 1e-4f)
    }

    @Test
    fun memoryAndStorageComeFromSources() {
        val snap = monitor().sample(prev = null).snapshot
        assertEquals(837628L * 1024, snap.memTotalBytes)
        assertEquals((837628L - 345944L) * 1024, snap.memUsedBytes)
        assertEquals(4_000_000_000L, snap.storageFreeBytes)
        assertEquals(6_000_000_000L, snap.storageTotalBytes)
    }

    @Test
    fun cpuTempIsCelsiusFromMillidegrees() {
        assertEquals(59f, monitor().sample(prev = null).snapshot.cpuTempC!!, 0.001f)
    }

    @Test
    fun missingFilesGiveNullsWithoutThrowing() {
        val missing = File(tmp.root, "nope").path
        val snap = SystemMonitor(
            statPath = missing,
            meminfoPath = missing,
            thermalRoot = missing,
            readStorage = { null },
        ).sample(prev = null).snapshot
        assertEquals(emptyList<Float?>(), snap.cpuPerCore)
        assertNull(snap.memTotalBytes)
        assertNull(snap.memUsedBytes)
        assertNull(snap.storageFreeBytes)
        assertNull(snap.cpuTempC)
    }
}
