package com.tvshot.launcher.core.data.alerts

import androidx.compose.runtime.Immutable

/** Вибір користувача: область і, можливо, район (`null` = уся область). Ідентифікатори alerts.in.ua (ті самі в дереві регіонів). */
@Immutable
data class AlertSelection(val stateId: String, val districtId: String? = null)

@Immutable
data class AlertDistrict(val id: String, val name: String, val communityIds: List<String>)

@Immutable
data class AlertState(val id: String, val name: String, val districts: List<AlertDistrict>)

/**
 * Дерево регіонів siren.pp.ua, вбудоване в `assets/alert_regions.txt` (LN-25.10; генерує
 * `scripts/gen-alert-regions.ps1`). Області вже відсортовані. Громади потрібні лише для
 * зіставлення тривог громади з її районом, тож екран налаштувань може їх не читати.
 */
@Immutable
class AlertRegionTree(val states: List<AlertState>) {
    fun state(id: String): AlertState? = states.firstOrNull { it.id == id }

    companion object {
        const val ASSET = "alert_regions.txt"

        /** Формат: `S\tid\tназва` і `D\tid\tназва\tгромади,через,кому`; `#` — коментар. */
        fun parse(text: String, withCommunities: Boolean = true): AlertRegionTree {
            val states = ArrayList<AlertState>(32)
            var id: String? = null
            var name = ""
            var districts = ArrayList<AlertDistrict>()
            fun flush() {
                id?.let { states += AlertState(it, name, districts) }
            }
            text.lineSequence().forEach { line ->
                if (line.isBlank() || line.startsWith("#")) return@forEach
                val parts = line.split('\t')
                if (parts.size < 3) return@forEach
                when (parts[0]) {
                    "S" -> {
                        flush()
                        id = parts[1]
                        name = parts[2]
                        districts = ArrayList()
                    }
                    "D" -> if (id != null) {
                        val communities = if (withCommunities) {
                            parts.getOrNull(3)?.split(',')?.filter(String::isNotEmpty).orEmpty()
                        } else {
                            emptyList()
                        }
                        districts += AlertDistrict(parts[1], parts[2], communities)
                    }
                }
            }
            flush()
            return AlertRegionTree(states)
        }
    }
}

/**
 * Що саме стежимо для острівця: id, тривога на будь-якому з яких рахується. Для району —
 * область, район і його громади; для всієї області — сама область і її райони (без громад).
 */
@Immutable
data class AlertArea(
    val selection: AlertSelection,
    val stateName: String,
    val districtName: String?,
    val ids: Set<String>,
) {
    /** Для вузької плашки: «Ковельський р-н», «Волинська обл.», «м. Харків». */
    val shortLabel: String
        get() = districtName?.let(AlertRegions::shortDistrict) ?: AlertRegions.shortName(stateName)

    /** Для озвучення: «Ковельський район, Волинська область». */
    val fullLabel: String
        get() = if (districtName != null) "$districtName, $stateName" else stateName

    companion object {
        /** Область із дерева для [selection]; `null`, якщо такого id немає (застаріле збереження). */
        fun of(tree: AlertRegionTree, selection: AlertSelection): AlertArea? {
            val state = tree.state(selection.stateId) ?: return null
            val districtId = selection.districtId
            if (districtId == null) {
                val ids = HashSet<String>()
                ids += state.id
                // Громади не рахуємо: у прифронтових громадах (Липецька, Нікопольщина) тривога
                // майже постійна, і «Уся область» світилася б цілодобово. Тривога на всю область
                // чи на район — так, як її розуміють удома.
                state.districts.forEach { d ->
                    ids += d.id
                }
                return AlertArea(selection, state.name, null, ids)
            }
            val district = state.districts.firstOrNull { it.id == districtId } ?: return null
            val ids = HashSet<String>(district.communityIds.size * 2 + 4)
            ids += state.id
            ids += district.id
            ids += district.communityIds
            return AlertArea(selection, state.name, district.name, ids)
        }
    }
}

object AlertRegions {
    /** «Волинська область» -> «Волинська обл.»; «м. Харків та Харківська …» -> «м. Харків». */
    fun shortName(region: String): String = when {
        region.startsWith("м. ") && region.contains(" та ") -> region.substringBefore(" та ")
        else -> region.replace(" область", " обл.")
    }

    /** «Ковельський район» -> «Ковельський р-н» (плашка вузька, рядок один). */
    fun shortDistrict(district: String): String = district.replace(" район", " р-н")

    /**
     * Області, які зберігав LN-25.2 (назви ubilling.net.ua), і їхні id у siren.pp.ua. Назви
     * областей збігаються; «Севастополь» у новому джерелі окремо не існує, тож не переноситься.
     */
    private val legacyStateIds: Map<String, String> = mapOf(
        "Вінницька область" to "4",
        "Волинська область" to "8",
        "Дніпропетровська область" to "9",
        "Донецька область" to "28",
        "Житомирська область" to "10",
        "Закарпатська область" to "11",
        "Запорізька область" to "12",
        "Івано-Франківська область" to "13",
        "Київська область" to "14",
        "м. Київ" to "31",
        "Кіровоградська область" to "15",
        "Луганська область" to "16",
        "Львівська область" to "27",
        "Миколаївська область" to "17",
        "Одеська область" to "18",
        "Полтавська область" to "19",
        "Рівненська область" to "5",
        "Сумська область" to "20",
        "Тернопільська область" to "21",
        "Харківська область" to "22",
        "Херсонська область" to "23",
        "Хмельницька область" to "3",
        "Черкаська область" to "24",
        "Чернівецька область" to "26",
        "Чернігівська область" to "25",
    )

    /** Старе збереження (назва області з LN-25.2) -> новий вибір; `null`, якщо назви немає. */
    fun migrateLegacy(name: String): AlertSelection? {
        val wanted = name.trim()
        val id = legacyStateIds[wanted]
            ?: legacyStateIds.entries.firstOrNull { it.key.equals(wanted, ignoreCase = true) }?.value
        return id?.let { AlertSelection(it) }
    }

    internal val legacyNames: Set<String> get() = legacyStateIds.keys
}
