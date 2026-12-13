package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.data.backup.BackupDocument

/** Рядки «Що зміниться» для імпорту (LN-16.2): різниця між поточним станом і файлом. Чиста логіка. */
object BackupPreview {
    private val themes = mapOf("Light" to "Світла", "Dark" to "Темна", "Auto" to "Авто")
    private val accents = mapOf("Olive" to "Олива", "Moss" to "Мох", "Khaki" to "Хакі")
    private val animations = mapOf("Full" to "Повні", "Light" to "Легкі", "Off" to "Вимкнені")

    /**
     * [current] і [incoming] мають бути вже відфільтровані ([com.tvshot.launcher.core.data.backup.BackupMerge.sanitize]).
     * Поля, яких у файлі немає або які не впізнано, змін не дають: вони лишаться як є.
     */
    fun build(current: BackupDocument, incoming: BackupDocument): List<BackupChange> {
        val ca = current.appearance
        val ia = incoming.appearance
        val list = mutableListOf<BackupChange?>()
        list += label("Тема", ca?.theme, ia?.theme, themes)
        list += label("Акцент", ca?.accent, ia?.accent, accents)
        list += label("Анімації", ca?.animation, ia?.animation, animations)
        if (ia?.backgroundPattern != null) {
            list += BackupDiff.transition("Візерунки фону", onOff(ca?.backgroundPattern), onOff(ia.backgroundPattern))
        }
        incoming.pinned?.let { list += listChange("«Головне»", current.pinned.orEmpty(), it, ordered = true) }
        incoming.hiddenApps?.let { list += hiddenChange(current.hiddenApps.orEmpty(), it) }
        incoming.weather?.let { w ->
            val cw = current.weather
            w.city?.let { list += BackupDiff.transition("Місто погоди", cw?.city?.name ?: "не вибрано", it.name) }
            w.enabled?.let { list += BackupDiff.transition("Погода", onOff(cw?.enabled), onOff(it)) }
            w.fahrenheit?.let { list += BackupDiff.transition("Градуси", degrees(cw?.fahrenheit), degrees(it)) }
        }
        incoming.alerts?.let { a ->
            val ca = current.alerts
            a.enabled?.let { on ->
                if (on != (ca?.enabled == true)) {
                    list += BackupDiff.transition("Тривоги", onOff(ca?.enabled == true), onOff(on))
                } else if (on && (a.stateId != ca?.stateId || a.districtId != ca?.districtId)) {
                    list += BackupChange("Регіон тривог", "інший")
                }
            }
            a.calmDot?.let { list += BackupDiff.transition("Сирена в спокої", onOff(ca?.calmDot), onOff(it)) }
        }
        return BackupDiff.summary(list)
    }

    private fun label(title: String, from: String?, to: String?, names: Map<String, String>): BackupChange? {
        val target = names[to] ?: return null
        return BackupDiff.transition(title, names[from] ?: "—", target)
    }

    private fun onOff(v: Boolean?) = if (v == false) "вимкнено" else "увімкнено"
    private fun degrees(f: Boolean?) = if (f == true) "°F" else "°C"

    private fun listChange(title: String, from: List<String>, to: List<String>, ordered: Boolean): BackupChange? {
        val delta = to.size - from.size
        BackupDiff.appsDelta(title, delta)?.let { return it }
        val same = if (ordered) from == to else from.toSet() == to.toSet()
        return if (same) null else BackupChange(title, if (ordered) "інший склад чи порядок" else "інший склад")
    }

    private fun hiddenChange(from: List<String>, to: List<String>): BackupChange? =
        BackupDiff.count("Приховані застосунки", from.size, to.size)
            ?: listChange("Приховані застосунки", from, to, ordered = false)
}
