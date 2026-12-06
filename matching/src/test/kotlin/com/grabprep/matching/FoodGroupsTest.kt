package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Test

class FoodGroupsTest {
    @Test fun knownFoodsGetTheirGroup() {
        assertEquals(FoodGroup.EGGS, FoodGroups.of("eggs"))
        assertEquals(FoodGroup.DAIRY, FoodGroups.of("cheddar cheese"))
        assertEquals(FoodGroup.GRAINS, FoodGroups.of("brown rice"))
        assertEquals(FoodGroup.GREENS, FoodGroups.of("spinach"))
        assertEquals(FoodGroup.MEAT, FoodGroups.of("chicken"))
        assertEquals(FoodGroup.SPICES, FoodGroups.of("cumin"))
        assertEquals(FoodGroup.BEANS_NUTS, FoodGroups.of("walnuts"))
        assertEquals(FoodGroup.SAUCES, FoodGroups.of("balsamic vinegar"))
        assertEquals(FoodGroup.FRUIT, FoodGroups.of("lemon"))
    }

    @Test fun optionalMarkerAndCaseAreIgnored() {
        assertEquals(FoodGroup.DAIRY, FoodGroups.of("Parmesan?"))
    }

    @Test fun unknownFoodsCountAsVegetables() {
        assertEquals(FoodGroup.VEGETABLES, FoodGroups.of("onion"))
        assertEquals(FoodGroup.VEGETABLES, FoodGroups.of("dragon root"))
    }

    @Test fun plateSkipsStaplesAndPutsTheMainGroupFirst() {
        val plate = FoodGroups.plate(listOf("rice", "pork", "eggs", "green onion", "oil", "salt", "noodles"))
        assertEquals(FoodGroup.GRAINS, plate.first())
        assertEquals(4, plate.size)
        assertEquals(false, FoodGroup.BASICS in plate)
    }

    @Test fun plateOfOnlyStaplesStillHasOneSlice() {
        assertEquals(listOf(FoodGroup.BASICS), FoodGroups.plate(listOf("water", "salt")))
    }

    @Test fun plateIsCapped() {
        val plate = FoodGroups.plate(listOf("rice", "beef", "eggs", "milk", "spinach", "lemon", "cumin", "sugar"), max = 3)
        assertEquals(3, plate.size)
    }
}
