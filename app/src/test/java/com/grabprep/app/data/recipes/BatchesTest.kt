package com.grabprep.app.data.recipes

import org.junit.Assert.assertEquals
import org.junit.Test

class BatchesTest {
    private fun handOuts(count: Int): List<Pair<Int, Boolean>> {
        val items = (1..count).iterator()
        val seen = mutableListOf<Pair<Int, Boolean>>()
        readInBatches(first = 2, batch = 3, next = { if (items.hasNext()) items.next() else null }) { soFar, complete ->
            assertEquals((1..soFar.size).toList(), soFar)
            seen += soFar.size to complete
        }
        return seen
    }

    @Test
    fun theFirstFewComeFirstThenBatchesThenEverything() {
        assertEquals(listOf(2 to false, 5 to false, 8 to false, 9 to true), handOuts(9))
    }

    @Test
    fun aBatchEndingOnTheLastItemIsHandedOutOnce() {
        assertEquals(listOf(2 to false, 5 to true), handOuts(5))
    }

    @Test
    fun fewerThanTheFirstBatchComesAllAtOnce() {
        assertEquals(listOf(1 to true), handOuts(1))
        assertEquals(listOf(0 to true), handOuts(0))
    }
}
