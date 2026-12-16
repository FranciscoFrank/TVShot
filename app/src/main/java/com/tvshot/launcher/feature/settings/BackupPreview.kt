package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.data.backup.BackupDocument
import com.tvshot.launcher.core.design.labelRes
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.Accent
import androidx.annotation.StringRes
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R

/** Рядки «Що зміниться» для імпорту (LN-16.2): різниця між поточним станом і файлом. Чиста логіка. */
object BackupPreview {
    private val themes = mapOf(
        "Light" to UiText.res(R.string.settings_theme_light),
        "Dark" to UiText.res(R.string.settings_theme_dark),
        "Auto" to UiText.res(R.string.settings_theme_auto),
    )
    private val accents = Accent.entries.associate { it.name to UiText.res(it.labelRes()) }
    private val animations = AnimationMode.entries.associate { it.name to UiText.res(it.labelRes()) }

    private fun text(@StringRes id: Int) = UiText.res(id)

    /**
     * [current] і [incoming] мають бути вже відфільтровані ([com.tvshot.launcher.core.data.backup.BackupMerge.sanitize]).
     * Поля, яких у файлі немає або які не впізнано, змін не дають: вони лишаться як є.
     */
    fun build(current: BackupDocument, incoming: BackupDocument): List<BackupChange> {
        val ca = current.appearance
        val ia = incoming.appearance
        val list = mutableListOf<BackupChange?>()
        list += label(text(R.string.settings_backup_change_theme), ca?.theme, ia?.theme, themes)
        list += label(text(R.string.settings_backup_change_accent), ca?.accent, ia?.accent, accents)
        list += label(text(R.string.settings_backup_change_animations), ca?.animation, ia?.animation, animations)
        if (ia?.backgroundPattern != null) {
            list += BackupDiff.transition(text(R.string.settings_backup_change_patterns), onOff(ca?.backgroundPattern), onOff(ia.backgroundPattern))
        }
        incoming.pinned?.let { list += listChange(text(R.string.settings_backup_change_pinned), current.pinned.orEmpty(), it, ordered = true) }
        incoming.hiddenApps?.let { list += hiddenChange(current.hiddenApps.orEmpty(), it) }
        incoming.weather?.let { w ->
            val cw = current.weather
            w.city?.let { list += BackupDiff.transition(
                text(R.string.settings_backup_change_city),
                cw?.city?.name?.let { name -> UiText.Raw(name) } ?: text(R.string.settings_backup_city_none),
                UiText.Raw(it.name),
            ) }
            w.enabled?.let { list += BackupDiff.transition(text(R.string.settings_backup_change_weather), onOff(cw?.enabled), onOff(it)) }
            w.fahrenheit?.let { list += BackupDiff.transition(text(R.string.settings_backup_change_degrees), degrees(cw?.fahrenheit), degrees(it)) }
        }
        incoming.alerts?.let { a ->
            val ca = current.alerts
            a.enabled?.let { on ->
                if (on != (ca?.enabled == true)) {
                    list += BackupDiff.transition(text(R.string.settings_backup_change_alerts), onOff(ca?.enabled == true), onOff(on))
                } else if (on && (a.stateId != ca?.stateId || a.districtId != ca?.districtId)) {
                    list += BackupChange(text(R.string.settings_backup_change_alert_region), text(R.string.settings_backup_alert_region_other))
                }
            }
            a.calmDot?.let { list += BackupDiff.transition(text(R.string.settings_backup_change_calm_siren), onOff(ca?.calmDot), onOff(it)) }
        }
        return BackupDiff.summary(list)
    }

    private fun label(title: UiText, from: String?, to: String?, names: Map<String, UiText>): BackupChange? {
        val target = names[to] ?: return null
        return BackupDiff.transition(title, names[from] ?: UiText.Raw("—"), target)
    }

    private fun onOff(v: Boolean?) =
        text(if (v == false) R.string.settings_backup_off else R.string.settings_backup_on)
    private fun degrees(f: Boolean?) = UiText.Raw(if (f == true) "°F" else "°C")

    private fun listChange(title: UiText, from: List<String>, to: List<String>, ordered: Boolean): BackupChange? {
        val delta = to.size - from.size
        BackupDiff.appsDelta(title, delta)?.let { return it }
        val same = if (ordered) from == to else from.toSet() == to.toSet()
        return if (same) null else BackupChange(
            title,
            text(if (ordered) R.string.settings_backup_list_other_order else R.string.settings_backup_list_other),
        )
    }

    private fun hiddenChange(from: List<String>, to: List<String>): BackupChange? =
        BackupDiff.count(text(R.string.settings_backup_change_hidden), from.size, to.size)
            ?: listChange(text(R.string.settings_backup_change_hidden), from, to, ordered = false)
}
