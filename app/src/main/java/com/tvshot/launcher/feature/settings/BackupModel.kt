package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Immutable

/** Один рядок попереднього перегляду імпорту (LN-16.2): що зміниться й як. */
@Immutable
data class BackupChange(val title: String, val value: String)

/** Побудова рядків «що зміниться» зі старого й нового значень (чиста логіка, без UI). */
object BackupDiff {
    /** «Світла → Темна»; `null`, якщо нічого не змінилося. */
    fun transition(title: String, from: String, to: String): BackupChange? =
        if (from == to) null else BackupChange(title, "$from → $to")

    /** «3 → 5» для лічильників; `null` для рівних значень. */
    fun count(title: String, from: Int, to: Int): BackupChange? =
        if (from == to) null else BackupChange(title, "$from → $to")

    /** «+2 застосунки» / «−1 застосунок»; `null` для 0. */
    fun appsDelta(title: String, delta: Int): BackupChange? = when {
        delta == 0 -> null
        delta > 0 -> BackupChange(title, "+$delta ${appsWord(delta)}")
        else -> BackupChange(title, "−${-delta} ${appsWord(-delta)}")
    }

    /** Українська форма «застосунок» за числом: 1 застосунок, 2–4 застосунки, 5+ застосунків. */
    fun appsWord(n: Int): String {
        val mod100 = n % 100
        val mod10 = n % 10
        return when {
            mod100 in 11..14 -> "застосунків"
            mod10 == 1 -> "застосунок"
            mod10 in 2..4 -> "застосунки"
            else -> "застосунків"
        }
    }

    fun summary(changes: List<BackupChange?>): List<BackupChange> = changes.filterNotNull()
}

/** Ім'я файлу резервної копії: `tv-shot-YYYY-MM-DD.json`. */
fun backupFileName(year: Int, month: Int, day: Int): String =
    "tv-shot-%04d-%02d-%02d.json".format(year, month, day)
