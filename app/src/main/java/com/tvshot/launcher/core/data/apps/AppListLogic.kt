package com.tvshot.launcher.core.data.apps

/** Наші власні пакети: у списку їх немає (release і debug-варіант). */
val OwnPackages: Set<String> = setOf("com.tvshot.launcher", "com.tvshot.launcher.debug")

/**
 * Чиста логіка побудови списку (без Android, тому тестується на JVM):
 *  1. відкинути [excluded] пакети;
 *  2. дедуплікація за пакетом: LEANBACK-активність має перевагу над LAUNCHER, бо ТВ-застосунки
 *     тоді стартують свій ТВ-інтерфейс; серед рівних лишається перша (порядок системи);
 *  3. сортування за назвою через [labelComparator] (на пристрої: `Collator` для uk).
 *     Однакові назви впорядковуються за пакетом, щоб порядок був стабільним.
 */
fun buildAppList(
    candidates: List<AppEntry>,
    excluded: Set<String> = OwnPackages,
    labelComparator: Comparator<String>,
): List<AppEntry> {
    val byPackage = LinkedHashMap<String, AppEntry>()
    for (c in candidates) {
        if (c.packageName in excluded) continue
        val current = byPackage[c.packageName]
        if (current == null || (c.isLeanback && !current.isLeanback)) byPackage[c.packageName] = c
    }
    return byPackage.values.sortedWith(
        compareBy<AppEntry, String>(labelComparator) { it.label }.thenBy { it.packageName },
    )
}
