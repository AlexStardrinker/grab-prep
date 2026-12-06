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
