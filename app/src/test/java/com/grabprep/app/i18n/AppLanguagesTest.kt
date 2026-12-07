package com.grabprep.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.util.Locale

class AppLanguagesTest {
    @Test
    fun germanGetsTheWholeApp() {
        val de = Locale.forLanguageTag("de-DE")
        assertEquals(de, AppLanguages.screenLocale(de))
        assertEquals(de, AppLanguages.foodLocale(de))
        assertEquals("de", AppLanguages.recipeLanguage(de))
    }

    @Test
    fun otherLanguagesGetTitlesAndFoodNames() {
        for (tag in listOf("pt-BR", "es-MX", "fr-FR", "it-IT", "ja-JP")) {
            val phone = Locale.forLanguageTag(tag)
            assertEquals(tag, Locale.ENGLISH, AppLanguages.screenLocale(phone))
            assertEquals(tag, phone, AppLanguages.foodLocale(phone))
            assertEquals(tag, phone.language, AppLanguages.recipeLanguage(phone))
        }
    }

    @Test
    fun unknownLanguagesGetEnglish() {
        val ko = Locale.forLanguageTag("ko-KR")
        assertEquals(Locale.ENGLISH, AppLanguages.screenLocale(ko))
        assertEquals(Locale.ENGLISH, AppLanguages.foodLocale(ko))
        assertNull(AppLanguages.recipeLanguage(ko))
    }

    @Test
    fun screensExistOnlyForFullLanguages() {
        for (language in AppLanguages.TITLES_ONLY) {
            assertFalse(language, File("src/main/res/values-$language").exists())
        }
        for (language in AppLanguages.FULL) {
            assert(File("src/main/res/values-$language/strings.xml").exists()) { language }
        }
    }
}
