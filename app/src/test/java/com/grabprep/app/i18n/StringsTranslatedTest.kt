package com.grabprep.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every language has every string, with the same placeholders, so nothing shows up half in English or crashes. */
class StringsTranslatedTest {
    private val english = XmlTexts("en")
    private val placeholder = Regex("%(\\d+\\$)?[sd]")

    private fun placeholders(text: String): Set<String> =
        placeholder.findAll(text).map { m -> m.value.let { if (it.length == 2) "%1\$${it.last()}" else it } }.toSet()

    @Test
    fun everyLanguageHasEveryString() {
        val wanted = english.strings.keys - XmlTexts.untranslatable()
        for (language in XmlTexts.LANGUAGES.drop(1)) {
            val texts = XmlTexts(language)
            assertEquals("strings in $language", wanted.sorted(), texts.strings.keys.sorted())
            assertEquals("plurals in $language", english.plurals.keys.sorted(), texts.plurals.keys.sorted())
        }
    }

    @Test
    fun placeholdersMatchEnglish() {
        for (language in XmlTexts.LANGUAGES.drop(1)) {
            val texts = XmlTexts(language)
            texts.strings.forEach { (name, text) ->
                assertEquals("$language $name: $text", placeholders(english.strings.getValue(name)), placeholders(text))
            }
            texts.plurals.forEach { (name, items) ->
                val wanted = placeholders(english.plurals.getValue(name).getValue("other"))
                items.forEach { (quantity, text) ->
                    assertEquals("$language $name/$quantity: $text", wanted, placeholders(text))
                }
            }
        }
    }

    @Test
    fun pluralsHaveTheFormsEachLanguageNeeds() {
        val needed = mapOf(
            "en" to setOf("one", "other"), "de" to setOf("one", "other"), "ja" to setOf("other"),
            "pt" to setOf("one", "many", "other"), "es" to setOf("one", "many", "other"),
            "fr" to setOf("one", "many", "other"), "it" to setOf("one", "many", "other"),
        )
        for (language in XmlTexts.LANGUAGES) {
            XmlTexts(language).plurals.forEach { (name, items) ->
                assertEquals("$language $name", needed.getValue(language), items.keys)
            }
        }
    }

    @Test
    fun nothingIsLeftEmpty() {
        for (language in XmlTexts.LANGUAGES) {
            val texts = XmlTexts(language)
            texts.strings.forEach { (name, text) -> assertTrue("$language $name is empty", text.isNotBlank()) }
        }
    }
}
