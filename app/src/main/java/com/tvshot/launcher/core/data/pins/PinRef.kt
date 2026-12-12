package com.tvshot.launcher.core.data.pins

/** Вбудована плитка лаунчера (не застосунок). */
enum class BuiltinId(val id: String) {
    Cast("cast"),
    Media("media"),
    Radio("radio");

    companion object {
        fun fromId(id: String): BuiltinId? = entries.firstOrNull { it.id == id }
    }
}

/** Посилання на закріплений елемент: пакет застосунку або вбудована плитка. Зберігається лише воно. */
sealed interface PinRef {
    data class Package(val packageName: String) : PinRef
    data class Builtin(val id: BuiltinId) : PinRef
}

/**
 * Серіалізація списку закріплених: елементи через `,`; вбудовані мають префікс `builtin:`
 * (в імені пакета двокрапки й коми бути не може). Порожній список = порожній рядок.
 */
object PinCodec {
    private const val BUILTIN_PREFIX = "builtin:"

    fun encode(pins: List<PinRef>): String = pins.joinToString(",") {
        when (it) {
            is PinRef.Package -> it.packageName
            is PinRef.Builtin -> BUILTIN_PREFIX + it.id.id
        }
    }

    fun decode(raw: String): List<PinRef> =
        raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull {
            if (it.startsWith(BUILTIN_PREFIX)) {
                BuiltinId.fromId(it.removePrefix(BUILTIN_PREFIX))?.let(PinRef::Builtin)
            } else {
                PinRef.Package(it)
            }
        }.distinct()
}

/** Стандартний набір «Головного» для першого запуску (CLAUDE.md LN-2.4). */
object DefaultPins {
    /** YouTube або його клієнти (SmartTube), у порядку пріоритету. */
    private val youtubePackages = listOf(
        "com.google.android.youtube",
        "com.teamsmart.videomanager.tv",
        "com.liskovsoft.smarttubetv",
    )
    private const val SMARTTUBE_PREFIX = "org.smarttube."

    const val SWEET_TV = "tv.sweet.player"
    const val NETFLIX = "com.netflix.mediaclient"

    /** AirScreen: приймач AirPlay / Cast / Miracast, який запускає екран «Трансляція» (LN-11). */
    const val AIRSCREEN = "com.ionitech.airscreen"

    /**
     * Порядок: YouTube/SmartTube, Трансляція, Медіа, sweet.tv, Netflix. Застосунки беруться, лише
     * якщо встановлені; вбудовані плитки є завжди.
     */
    fun resolve(installed: Set<String>): List<PinRef> = buildList {
        val yt = youtubePackages.firstOrNull { it in installed }
            ?: installed.sorted().firstOrNull { it.startsWith(SMARTTUBE_PREFIX) }
        if (yt != null) add(PinRef.Package(yt))
        add(PinRef.Builtin(BuiltinId.Cast))
        add(PinRef.Builtin(BuiltinId.Media))
        if (SWEET_TV in installed) add(PinRef.Package(SWEET_TV))
        if (NETFLIX in installed) add(PinRef.Package(NETFLIX))
    }
}
