package com.tvshot.launcher.core.i18n

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * [DateNames] built from the real `strings_date.xml` files, so JVM tests check the same text the box
 * shows. The files hold no Android escapes or references, so plain XML parsing is enough.
 */
object TestDateNames {
    val uk: DateNames by lazy { read("values-uk", Locale.forLanguageTag("uk")) }
    val en: DateNames by lazy { read("values", Locale.US) }

    private fun read(folder: String, locale: Locale): DateNames {
        val file = File("src/main/res/$folder/strings_date.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val strings = doc.getElementsByTagName("string").let { nodes ->
            (0 until nodes.length).associate { i ->
                val e = nodes.item(i) as Element
                e.getAttribute("name") to e.textContent
            }
        }
        val arrays = doc.getElementsByTagName("string-array").let { nodes ->
            (0 until nodes.length).associate { i ->
                val e = nodes.item(i) as Element
                val items = e.getElementsByTagName("item")
                e.getAttribute("name") to (0 until items.length).map { items.item(it).textContent }
            }
        }
        return DateNames(
            weekdays = arrays.getValue("date_weekdays"),
            weekdaysShort = arrays.getValue("date_weekdays_short"),
            monthsInDate = arrays.getValue("date_months_in_date"),
            monthsShort = arrays.getValue("date_months_short"),
            monthsStandalone = arrays.getValue("date_months_standalone"),
            longPattern = strings.getValue("date_long"),
            shortPattern = strings.getValue("date_short"),
            numericPattern = strings.getValue("date_numeric"),
            fullNumericPattern = strings.getValue("date_full_numeric"),
            monthYearPattern = strings.getValue("date_month_year"),
            dayMonthTimePattern = strings.getValue("date_day_month_time"),
            locale = locale,
        )
    }
}
