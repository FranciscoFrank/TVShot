package com.tvshot.launcher.core.data.media

/** Чиста логіка списку: фільтри, сортування, хлібні крихти. */

enum class TypeFilter { All, Video, Music, Photo }

enum class EntrySort { NameAsc, NameDesc, DateDesc, DateAsc, SizeDesc, SizeAsc }

/** Папки видно завжди, щоб можна було заходити глибше. */
fun filterEntries(entries: List<MediaEntry>, filter: TypeFilter): List<MediaEntry> =
    if (filter == TypeFilter.All) entries else entries.filter {
        it.isDirectory || when (filter) {
            TypeFilter.Video -> it.type == MediaType.Video
            TypeFilter.Music -> it.type == MediaType.Music
            TypeFilter.Photo -> it.type == MediaType.Photo
            TypeFilter.All -> true
        }
    }

/** Порівняння «природне»: `Серія 2` перед `Серія 10`, без урахування регістру. */
object NaturalOrder : Comparator<String> {
    override fun compare(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                var ei = i
                while (ei < a.length && a[ei].isDigit()) ei++
                var ej = j
                while (ej < b.length && b[ej].isDigit()) ej++
                val na = a.substring(i, ei).trimStart('0')
                val nb = b.substring(j, ej).trimStart('0')
                if (na.length != nb.length) return na.length - nb.length
                val c = na.compareTo(nb)
                if (c != 0) return c
                i = ei
                j = ej
            } else {
                val c = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (c != 0) return c
                i++
                j++
            }
        }
        return (a.length - i) - (b.length - j)
    }
}

/** Папки першими; усередині груп за [sort], за рівності за назвою. */
fun sortEntries(entries: List<MediaEntry>, sort: EntrySort): List<MediaEntry> {
    val byName = Comparator<MediaEntry> { x, y -> NaturalOrder.compare(x.name, y.name) }
    val main: Comparator<MediaEntry> = when (sort) {
        EntrySort.NameAsc -> byName
        EntrySort.NameDesc -> byName.reversed()
        EntrySort.DateDesc -> compareByDescending<MediaEntry> { it.modifiedMs }.then(byName)
        EntrySort.DateAsc -> compareBy<MediaEntry> { it.modifiedMs }.then(byName)
        EntrySort.SizeDesc -> compareByDescending<MediaEntry> { it.sizeBytes }.then(byName)
        EntrySort.SizeAsc -> compareBy<MediaEntry> { it.sizeBytes }.then(byName)
    }
    return entries.sortedWith(compareByDescending<MediaEntry> { it.isDirectory }.then(main))
}

/** Сегменти шляху відносно кореня тому: `/storage/X/Фільми/2025` з коренем `/storage/X` → `[Фільми, 2025]`. */
fun relativeSegments(rootPath: String, path: String): List<String> {
    val r = rootPath.replace('\\', '/').trimEnd('/')
    val p = path.replace('\\', '/').trimEnd('/')
    if (p == r || !p.startsWith("$r/")) return emptyList()
    return p.substring(r.length + 1).split('/').filter { it.isNotEmpty() }
}

/** Хлібні крихти `[назва тому, папки...]`. */
fun breadcrumbsFor(volumeLabel: String, rootPath: String, path: String): List<String> =
    listOf(volumeLabel) + relativeSegments(rootPath, path)

/** Шлях батьківської папки, але не вище кореня тому; `null`, якщо вже в корені. */
fun parentWithinRoot(rootPath: String, path: String): String? {
    val segs = relativeSegments(rootPath, path)
    if (segs.isEmpty()) return null
    val r = rootPath.replace('\\', '/').trimEnd('/')
    return if (segs.size == 1) r else r + "/" + segs.dropLast(1).joinToString("/")
}
