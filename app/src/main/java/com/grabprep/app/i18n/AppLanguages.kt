package com.grabprep.app.i18n

import java.util.Locale

/**
 * Which phone languages get what. German gets the whole app: screens, food names and full
 * recipes. The other languages only get translated recipe titles; their screens, food names and
 * recipe steps stay in English, so what people read on a recipe matches the English steps.
 */
object AppLanguages {
    /** Languages with the whole app translated. Their screens live in res/values-xx. */
    val FULL = setOf("de")

    /** Languages where only the recipe titles are translated. */
    val TITLES_ONLY = setOf("pt", "es", "fr", "it", "ja")

    /** The locale for screens and food names: the phone's when fully translated, else English. */
    fun screenLocale(phone: Locale): Locale = if (phone.language in FULL) phone else Locale.ENGLISH

    /** The language of the recipe-text file to load ("de", "pt"...), or null for English. */
    fun recipeLanguage(phone: Locale): String? =
        phone.language.takeIf { it in FULL || it in TITLES_ONLY }
}
