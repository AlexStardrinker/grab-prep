package com.grabprep.app.i18n

import com.grabprep.matching.Shelves
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class FoodNamesTest {
    private val tsv = File("src/main/assets/food-names.tsv").readText()
    private fun names(tag: String) = FoodNames.parse(tsv, Locale.forLanguageTag(tag))

    @Test
    fun everyFoodHasAllLanguages() {
        val rows = tsv.lines().filter { it.isNotBlank() }
        val header = rows.first().split('\t')
        assertEquals(listOf("en", "pt", "es", "de", "fr", "it", "ja"), header)
        rows.drop(1).forEach { row ->
            val cells = row.split('\t')
            assertEquals("columns in: $row", header.size, cells.size)
            cells.forEach { assertTrue("empty cell in: $row", it.isNotBlank()) }
        }
    }

    @Test
    fun everyFoodTheRecipesUseIsTranslated() {
        // Canonical food names, first column of tools/recipes/vocab.txt.
        val vocab = File("../tools/recipes/vocab.txt").readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.substringBefore('|').trim() }
            .filter { it != "-" }
        val translated = tsv.lines().drop(1).filter { it.isNotBlank() }.map { it.substringBefore('\t') }.toSet()
        assertEquals(emptyList<String>(), vocab.filterNot { it in translated })
        val setup = Shelves.quickSetup.values.flatten()
        assertEquals(emptyList<String>(), setup.filterNot { it in translated })
    }

    @Test
    fun showsAndReadsFoodNames() {
        val pt = names("pt-BR")
        assertEquals("pt", pt.language)
        assertEquals("espinafre", pt.show("spinach"))
        assertEquals("homemade jam", pt.show("homemade jam"))
        assertEquals("spinach", pt.toEnglish("Espinafre"))
        assertEquals("lime", pt.toEnglish("limao"))
        assertEquals("tofu caseiro", pt.toEnglish("tofu caseiro"))
        assertEquals("chicken com rice", pt.toEnglishQuery("frango com arroz"))
        assertEquals("green onion", pt.toEnglishQuery("cebolinha"))
    }

    @Test
    fun otherLanguages() {
        assertEquals("Butter", names("de-DE").show("butter"))
        assertEquals("eggs", names("fr-FR").toEnglish("oeufs"))
        assertEquals("卵", names("ja-JP").show("eggs"))
        assertEquals("eggs", names("ja-JP").toEnglish("たまご"))
        assertEquals("espinaca", names("es-MX").show("spinach"))
        assertEquals("spinaci", names("it-IT").show("spinach"))
    }

    @Test
    fun unknownLanguageStaysEnglish() {
        val ko = names("ko-KR")
        assertNull(ko.language)
        assertEquals("spinach", ko.show("spinach"))
        assertEquals("spinach", names("en-US").show("spinach"))
    }
}
