package com.tvshot.launcher.core.i18n

import com.tvshot.launcher.R
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Resolves a [UiText] against the real `values-uk` / `values` string files, so JVM tests assert the
 * exact text the box shows. Resource ids are mapped back to names through the generated `R` class.
 * Ukrainian plural rules: one (1, 21…), few (2–4, 22–24…), many (0, 5–20…).
 */
object UkText {
    private val ukFiles by lazy { FilesImpl.read("values-uk", Locale.forLanguageTag("uk")) }
    private val enFiles by lazy { FilesImpl.read("values", Locale.US) }

    /** The text in Ukrainian (the family's language). */
    fun of(text: UiText?): String? = text?.let { ukFiles.resolve(it) }

    fun uk(text: UiText): String = ukFiles.resolve(text)

    fun en(text: UiText): String = enFiles.resolve(text)

    private class FilesImpl(val locale: Locale, val strings: Map<String, String>, val plurals: Map<String, Map<String, String>>) {
        fun resolve(text: UiText): String = when (text) {
            is UiText.Raw -> text.value
            is UiText.Res -> String.format(locale, strings.getValue(stringName(text.id)), *args(text.args))
            is UiText.Plural -> {
                val forms = plurals.getValue(pluralName(text.id))
                String.format(locale, forms.getValue(form(text.count)), *args(text.args))
            }
        }

        private fun args(list: List<Any>): Array<Any> = Array(list.size) { i -> list[i].let { if (it is UiText) resolve(it) else it } }

        private fun form(n: Int): String = if (locale.language == "uk") {
            when {
                n % 10 == 1 && n % 100 != 11 -> "one"
                n % 10 in 2..4 && n % 100 !in 12..14 -> "few"
                else -> "many"
            }
        } else if (n == 1) "one" else "other"

        companion object {
            private val stringNames: Map<Int, String> by lazy { names(R.string::class.java) }
            private val pluralNames: Map<Int, String> by lazy { runCatching { names(Class.forName("com.tvshot.launcher.R\$plurals")) }.getOrDefault(emptyMap()) }
            fun stringName(id: Int) = stringNames.getValue(id)
            fun pluralName(id: Int) = pluralNames.getValue(id)
            private fun names(cls: Class<*>) = cls.fields.filter { it.type == Int::class.javaPrimitiveType }.associate { it.getInt(null) to it.name }

            fun read(folder: String, locale: Locale): FilesImpl {
                val strings = HashMap<String, String>()
                val plurals = HashMap<String, Map<String, String>>()
                File("src/main/res/$folder").listFiles().orEmpty().filter { it.name.startsWith("strings") && it.name.endsWith(".xml") }.forEach { file ->
                    val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                    doc.getElementsByTagName("string").let { nodes ->
                        for (i in 0 until nodes.length) (nodes.item(i) as Element).let { strings[it.getAttribute("name")] = unescape(it.textContent) }
                    }
                    doc.getElementsByTagName("plurals").let { nodes ->
                        for (i in 0 until nodes.length) {
                            val e = nodes.item(i) as Element
                            val items = e.getElementsByTagName("item")
                            plurals[e.getAttribute("name")] = (0 until items.length).associate { j ->
                                (items.item(j) as Element).let { it.getAttribute("quantity") to unescape(it.textContent) }
                            }
                        }
                    }
                }
                return FilesImpl(locale, strings, plurals)
            }

            private fun unescape(s: String) = s.replace("\\'", "'").replace("\\\"", "\"").replace("\\n", "\n")
        }
    }
}
