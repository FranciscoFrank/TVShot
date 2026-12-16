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

    private val english = Catalog.read(File("src/main/res/values/strings.xml"))
    private val ukrainian = Catalog.read(File("src/main/res/values-uk/strings.xml"))

    @Test
    fun ukrainianHasEveryTranslatableKeyAndNoOthers() {
        assertEquals(sorted(english.translatable.keys), sorted(ukrainian.strings.keys))
        assertEquals(sorted(english.plurals.keys), sorted(ukrainian.plurals.keys))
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
        val empty = (english.strings + ukrainian.strings).filterValues { it.isBlank() }.keys
        assertTrue("empty strings: $empty", empty.isEmpty())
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
) {
    val translatable: Map<String, String> get() = strings - untranslatable

    companion object {
        private val Argument = Regex("""%(?:(\d+\$))?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])""")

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
            return Catalog(strings, untranslatable, plurals)
        }

        /** Format arguments in order, `%%` excluded: `1$s`, `d`… */
        fun arguments(value: String): List<String> =
            Argument.findAll(value).filter { it.groupValues[2] != "%" }
                .map { it.groupValues[1] + it.groupValues[2] }.toList()

        /** More than one argument, and not all of them numbered. */
        fun needsPositions(value: String): Boolean {
            val args = arguments(value)
            return args.size > 1 && args.any { !it.contains('$') }
        }
    }
}
