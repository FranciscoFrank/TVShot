package com.tvshot.launcher.core.data.pins

/** Чисті операції над списком закріплених (без Android, тестуються на JVM). */
object PinOps {
    fun pin(pins: List<PinRef>, ref: PinRef): List<PinRef> = if (ref in pins) pins else pins + ref

    /** Вбудовані плитки, яких немає серед закріплених (їх можна повернути в налаштуваннях). */
    fun missingBuiltins(pins: List<PinRef>): List<BuiltinId> =
        BuiltinId.entries.filter { PinRef.Builtin(it) !in pins }

    fun unpin(pins: List<PinRef>, ref: PinRef): List<PinRef> = pins - ref

    /**
     * Міняє [ref] місцями із сусідом у напрямку [delta] (-1 вліво, +1 вправо). Сусід рахується серед
     * *видимих* ([isVisible]): у сховищі можуть лежати посилання на видалені застосунки, які плитки
     * не мають, і їх треба перестрибувати. На краю чи для невідомого [ref] список не змінюється.
     */
    fun move(pins: List<PinRef>, ref: PinRef, delta: Int, isVisible: (PinRef) -> Boolean): List<PinRef> {
        val from = pins.indexOf(ref)
        if (from < 0 || delta == 0) return pins
        val visible = pins.indices.filter { isVisible(pins[it]) }
        val pos = visible.indexOf(from)
        if (pos < 0) return pins
        val to = visible.getOrNull(pos + if (delta > 0) 1 else -1) ?: return pins
        return pins.toMutableList().apply {
            this[from] = pins[to]
            this[to] = pins[from]
        }
    }
}
