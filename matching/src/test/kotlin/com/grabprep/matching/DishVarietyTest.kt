package com.grabprep.matching

import org.junit.Assert.assertTrue
import org.junit.Test

/** Across the whole bundled collection, recipes should rarely share the exact same picture. */
class DishVarietyTest {
    @Test
    fun fewRecipesShareAPicture() {
        val rows = BundledRecipesFixture.rows
        val groups = rows.groupBy { r -> DishPlanner.plan(r.title, r.meal, r.foods) }
        val sizes = groups.values.map { it.size }.sortedDescending()
        println("STATS recipes=${rows.size} distinctPictures=${groups.size} inSharedPictures=${sizes.filter { it > 1 }.sum()}")
        println("STATS top sizes=${sizes.take(25)}")
        groups.entries.sortedByDescending { it.value.size }.take(10).forEach { (plan, rs) ->
            println("STATS ${rs.size} $plan e.g. ${rs.take(4).map { it.title }}")
        }
        println("STATS kinds=${rows.groupingBy { DishPlanner.plan(it.title, it.meal, it.foods).kind }.eachCount()}")
        assertTrue("one picture is shared by ${sizes.first()} recipes", sizes.first() <= 40)
        assertTrue("only ${groups.size} different pictures", groups.size >= rows.size * 3 / 4)
    }
}
