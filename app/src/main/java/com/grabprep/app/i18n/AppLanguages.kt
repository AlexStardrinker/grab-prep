package com.grabprep.app.i18n

import java.util.Locale

/**
 * Which phone languages get what. German gets the whole app: screens, food names and full
 * recipes. The other languages get translated recipe titles and food names; their screens and
 * recipe steps stay in English. Every language other than English reads recipes in metric amounts
 * and Celsius (recipe-text/metric.db) wherever a recipe has no whole translation.
 */
object AppLanguages {
    /** Languages with the whole app translated. Their screens live in res/values-xx. */
    val FULL = setOf("de")

    /** Languages where only recipe titles and food names are translated. */
    val TITLES_ONLY = setOf("pt", "es", "fr", "it", "ja")

    /** The locale for screens: the phone's when fully translated, else English. */
    fun screenLocale(phone: Locale): Locale = if (phone.language in FULL) phone else Locale.ENGLISH

    /** The locale for food names: the phone's whenever we have them in its language, else English. */
    fun foodLocale(phone: Locale): Locale =
        if (phone.language in FULL || phone.language in TITLES_ONLY) phone else Locale.ENGLISH

    /** The language of the recipe-text file to load ("de", "pt"...), or null for English. */
    fun recipeLanguage(phone: Locale): String? =
        phone.language.takeIf { it in FULL || it in TITLES_ONLY }
}
