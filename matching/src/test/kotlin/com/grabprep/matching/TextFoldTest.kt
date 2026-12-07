package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Test

class TextFoldTest {
    @Test
    fun dropsAccentsAndCase() {
        assertEquals("limao", TextFold.fold(" Limão "))
        assertEquals("creme fraiche", TextFold.fold("Crème   fraîche"))
        assertEquals("kase", TextFold.fold("Käse"))
    }

    @Test
    fun keepsJapaneseVoicingMarks() {
        assertEquals("ごま", TextFold.fold("ごま"))
        assertEquals("ガーリック", TextFold.fold("ガーリック"))
    }

    @Test
    fun searchInAnotherLanguage() {
        val recipes = listOf(
            Recipe("1", "Omelette", listOf(RecipeIngredient("eggs"), RecipeIngredient("spinach"))),
            Recipe("2", "Soup", listOf(RecipeIngredient("carrots"), RecipeIngredient("onion"))),
        )
        val search = IngredientSearch(
            recipes,
            aliases = mapOf("espinafre" to "spinach", "cenouras" to "carrots", "cebola" to "onion", "ovos" to "eggs"),
            matchEnglishNames = false,
        )
        assertEquals(listOf("spinach"), search.suggest("espin"))
        assertEquals(listOf("onion"), search.suggest("ceb"))
        // English names don't match when searching in Portuguese: "ca" would offer carrots ("cenouras").
        assertEquals(emptyList<String>(), search.suggest("ca"))
    }
}
