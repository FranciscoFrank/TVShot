package com.tvshot.launcher.core.i18n

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * The English default (`values/`) and the Ukrainian translation (`values-uk/`) must stay in step
 * (LN-37.2): the same keys, the same format arguments, and plural forms that each language needs.
 * Lint's MissingTranslation catches a missing key at build time; this test also catches extra keys,
 * mismatched arguments and missing plural forms, and runs with the unit tests.
 */
class StringResourcesTest {

    private val english = Catalog.readFolder(File("src/main/res/values"))
    private val ukrainian = Catalog.readFolder(File("src/main/res/values-uk"))

    @Test
    fun ukrainianHasEveryTranslatableKeyAndNoOthers() {
        assertEquals(sorted(english.translatable.keys), sorted(ukrainian.strings.keys))
        assertEquals(sorted(english.plurals.keys), sorted(ukrainian.plurals.keys))
    }

    @Test
    fun arraysHaveTheSameKeysAndLengths() {
        assertEquals(english.arrays.mapValues { it.value.size }, ukrainian.arrays.mapValues { it.value.size })
    }

    @Test
    fun everyResourceFileHasBothLanguages() {
        val names = { dir: String -> File(dir).listFiles().orEmpty().map { it.name }.filter { Catalog.isStrings(it) }.toSet() }
        assertEquals(names("src/main/res/values"), names("src/main/res/values-uk"))
    }

    @Test
    fun untranslatableKeysAreNotTranslated() {
        val leaked = english.untranslatable.filter { it in ukrainian.strings }
        assertTrue("translatable=\"false\" yet translated: $leaked", leaked.isEmpty())
    }

    @Test
    fun formatArgumentsMatch() {
        val mismatched = english.translatable.keys.filter { key ->
            Catalog.arguments(english.translatable.getValue(key)) != Catalog.arguments(ukrainian.strings[key].orEmpty())
        } + english.plurals.keys.filter { key ->
            val en = english.plurals.getValue(key).values.map(Catalog::arguments).toSet()
            val uk = ukrainian.plurals[key].orEmpty().values.map(Catalog::arguments).toSet()
            en != uk
        }
        assertTrue("format arguments differ: $mismatched", mismatched.isEmpty())
    }

    @Test
    fun severalArgumentsArePositional() {
        val loose = (english.strings + ukrainian.strings).filter { (_, v) -> Catalog.needsPositions(v) }.keys
        assertTrue("use %1\$s, %2\$d… when there is more than one argument: $loose", loose.isEmpty())
    }

    @Test
    fun pluralsHaveEveryForm() {
        val en = english.plurals.filterValues { !it.keys.containsAll(EnglishForms) }.keys
        val uk = ukrainian.plurals.filterValues { !it.keys.containsAll(UkrainianForms) }.keys
        assertTrue("English plurals need $EnglishForms: $en", en.isEmpty())
        assertTrue("Ukrainian plurals need $UkrainianForms: $uk", uk.isEmpty())
    }

    @Test
    fun noEmptyValues() {
        val empty = (english.strings + ukrainian.strings).filterValues { it.isBlank() }.keys +
            (english.arrays + ukrainian.arrays).filterValues { items -> items.any { it.isBlank() } }.keys
        assertTrue("empty strings: $empty", empty.isEmpty())
    }

    @Test
    fun noResourceIdInConstVal() {
        // R8 folds a `const val` copy of an id to 0 in release builds (crash seen on the box, LN-37.4).
        val pattern = Regex("""const\s+val\s+\w+(\s*:\s*Int)?\s*=\s*R\.""")
        val hits = File("src/main/java").walkTopDown().filter { it.extension == "kt" }
            .flatMap { f -> f.readLines().mapIndexedNotNull { i, line -> if (pattern.containsMatchIn(line)) "${f.name}:${i + 1}" else null } }
            .toList()
        assertTrue("resource ids in const val: $hits", hits.isEmpty())
    }

    @Test
    fun catalogReadsSampleCorrectly() {
        val sample = Catalog.parse(
            """
            <resources>
                <string name="a">One %1${'$'}s</string>
                <string name="b" translatable="false">Brand</string>
                <plurals name="photos"><item quantity="one">%d photo</item><item quantity="other">%d photos</item></plurals>
            </resources>
            """.trimIndent(),
        )
        assertEquals(setOf("a"), sample.translatable.keys)
        assertEquals(setOf("b"), sample.untranslatable)
        assertEquals(setOf("one", "other"), sample.plurals.getValue("photos").keys)
        assertEquals(listOf("1\$s"), Catalog.arguments("One %1\$s"))
        assertEquals(listOf("d", "d"), Catalog.arguments("%d of %d"))
        assertTrue(Catalog.needsPositions("%d of %d"))
        assertTrue(!Catalog.needsPositions("%1\$d of %2\$d") && !Catalog.needsPositions("100%% done"))
    }

    private fun sorted(keys: Set<String>) = keys.sorted()

    private companion object {
        val EnglishForms = setOf("one", "other")
        val UkrainianForms = setOf("one", "few", "many", "other")
    }
}

/** A parsed `strings.xml`: strings, the untranslatable ones, and plurals by quantity. */
private class Catalog(
    val strings: Map<String, String>,
    val untranslatable: Set<String>,
    val plurals: Map<String, Map<String, String>>,
    val arrays: Map<String, List<String>> = emptyMap(),
) {
    val translatable: Map<String, String> get() = strings - untranslatable

    companion object {
        private val Argument = Regex("""%(?:(\d+\$))?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])""")

        /** `strings.xml` and the per-feature `strings_<feature>.xml` files of one folder, merged. */
        fun readFolder(dir: File): Catalog {
            val files = dir.listFiles().orEmpty().filter { isStrings(it.name) }.sortedBy { it.name }
            assertTrue("no strings in ${dir.absolutePath}", files.isNotEmpty())
            val parts = files.map(::read)
            val keys = parts.flatMap { it.strings.keys + it.plurals.keys + it.arrays.keys }
            val duplicates = keys.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
            assertTrue("keys defined twice in ${dir.name}: $duplicates", duplicates.isEmpty())
            return Catalog(
                parts.fold(emptyMap()) { acc, c -> acc + c.strings },
                parts.flatMap { it.untranslatable }.toSet(),
                parts.fold(emptyMap()) { acc, c -> acc + c.plurals },
                parts.fold(emptyMap()) { acc, c -> acc + c.arrays },
            )
        }

        fun isStrings(name: String) = name == "strings.xml" || (name.startsWith("strings_") && name.endsWith(".xml"))

        fun read(file: File): Catalog {
            assertTrue("missing ${file.absolutePath}", file.isFile)
            return parse(file.readText())
        }

        fun parse(xml: String): Catalog {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.byteInputStream())
            val strings = LinkedHashMap<String, String>()
            val untranslatable = HashSet<String>()
            val stringNodes = doc.getElementsByTagName("string")
            for (i in 0 until stringNodes.length) {
                val e = stringNodes.item(i) as Element
                val name = e.getAttribute("name")
                strings[name] = e.textContent
                if (e.getAttribute("translatable") == "false") untranslatable += name
            }
            val plurals = LinkedHashMap<String, Map<String, String>>()
            val pluralNodes = doc.getElementsByTagName("plurals")
            for (i in 0 until pluralNodes.length) {
                val e = pluralNodes.item(i) as Element
                val items = e.getElementsByTagName("item")
                plurals[e.getAttribute("name")] = (0 until items.length).associate { j ->
                    val item = items.item(j) as Element
                    item.getAttribute("quantity") to item.textContent
                }
            }
            val arrays = LinkedHashMap<String, List<String>>()
            val arrayNodes = doc.getElementsByTagName("string-array")
            for (i in 0 until arrayNodes.length) {
                val e = arrayNodes.item(i) as Element
                val items = e.getElementsByTagName("item")
                arrays[e.getAttribute("name")] = (0 until items.length).map { items.item(it).textContent }
            }
            return Catalog(strings, untranslatable, plurals, arrays)
        }

        /**
         * Format arguments, `%%` excluded: `1$s`, `d`… Sorted, since a translation may reorder numbered
         * arguments («16 грудня» against "December 16"); unnumbered ones are only allowed alone.
         */
        fun arguments(value: String): List<String> =
            Argument.findAll(value).filter { it.groupValues[2] != "%" }
                .map { it.groupValues[1] + it.groupValues[2] }.toList().sorted()

        /** More than one argument, and not all of them numbered. */
        fun needsPositions(value: String): Boolean {
            val args = arguments(value)
            return args.size > 1 && args.any { !it.contains('$') }
        }
    }
}
