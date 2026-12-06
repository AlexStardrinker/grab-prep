package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientNormalizerTest {
    private val n = IngredientNormalizer()

    @Test fun pluralsMatchSingulars() {
        assertEquals("tomato", n.key("Tomatoes"))
        assertEquals("berry", n.key("berries"))
        assertEquals("peach", n.key("peaches"))
        assertEquals("green bean", n.key("Green  beans"))
        assertEquals("egg", n.key("eggs"))
        assertEquals("bay leaf", n.key("bay leaves"))
    }

    @Test fun wordsThatEndInSAreKept() {
        assertEquals("hummus", n.key("hummus"))
        assertEquals("couscous", n.key("couscous"))
        assertEquals("asparagus", n.key("Asparagus"))
        assertEquals("swiss cheese", n.key("Swiss cheese"))
    }

    @Test fun preparationWordsAreIgnored() {
        assertEquals("onion", n.key("finely chopped onion"))
        assertEquals("garlic", n.key("Fresh garlic"))
        assertEquals("tomato", n.key("canned tomatoes"))
    }

    @Test fun aliasesMapToOneName() {
        assertEquals("green onion", n.key("Scallions"))
        assertEquals("green onion", n.key("spring onions"))
        assertEquals("zucchini", n.key("courgette"))
        assertEquals("flour", n.key("all-purpose flour"))
        assertEquals("chickpea", n.key("garbanzo beans"))
    }

    @Test fun blankGivesEmptyKey() {
        assertEquals("", n.key("   "))
        assertEquals("", n.key("chopped"))
    }
}

class AliasTableTest {
    private val n = IngredientNormalizer.withAliasTable(
        aliasTable = mapOf(
            "spring onion" to "green onion",
            "lemon juice" to "lemon",
            "egg yolk" to "eggs",
            "cheese" to "cheddar cheese",
        ),
        recipeFoods = listOf("green onion", "lemon", "eggs", "cheese", "cheddar cheese"),
    )

    @Test fun bundledAliasesPointAtRecipeFoods() {
        assertEquals("green onion", n.key("Spring onions"))
        assertEquals("lemon", n.key("lemon juice"))
        assertEquals("egg", n.key("egg yolks"))
    }

    @Test fun aRecipeFoodIsNeverRedirected() {
        assertEquals("cheese", n.key("cheese"))
    }

    @Test fun defaultAliasesStillWork() {
        assertEquals("zucchini", n.key("courgettes"))
    }
}
