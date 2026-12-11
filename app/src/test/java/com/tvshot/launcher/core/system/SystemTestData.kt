package com.tvshot.launcher.core.system

import java.io.File

/** Доступ до фікстур з `src/test/resources/proc/`, знятих з реальної приставки. */
internal object SystemTestData {

    fun fixture(name: String): File {
        val url = SystemTestData::class.java.classLoader!!.getResource("proc/$name")
            ?: error("Немає фікстури proc/$name")
        return File(url.toURI())
    }

    fun fixtureText(name: String): String = fixture(name).readText()
}
