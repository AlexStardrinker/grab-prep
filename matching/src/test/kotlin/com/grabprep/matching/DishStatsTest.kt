package com.grabprep.matching

import org.junit.Test

/** Temporary: prints how many recipes share the same picture today. */
class DishStatsTest {
    @Test
    fun printDuplicateGroups() {
        val rows = BundledRecipesFixture.rows
        val groups = rows.groupBy { r -> DishPlanner.plan(r.title, r.meal, r.foods) }
        val sizes = groups.values.map { it.size }.sortedDescending()
        println("STATS recipes=${rows.size} distinctPlans=${groups.size} inSharedPictures=${sizes.filter { it > 1 }.sum()}")
        println("STATS top sizes=${sizes.take(40)}")
        println("STATS groups>8=${sizes.count { it > 8 }} >24=${sizes.count { it > 24 }} >48=${sizes.count { it > 48 }} >96=${sizes.count { it > 96 }}")
        groups.entries.sortedByDescending { it.value.size }.take(25).forEach { (plan, rs) ->
            println("STATS ${rs.size} $plan e.g. ${rs.take(4).map { it.title }}")
        }
        val byKind = rows.groupingBy { DishPlanner.kindOf(it.title, it.meal) }.eachCount()
        println("STATS kinds=$byKind")
        val toppingCounts = rows.groupingBy { DishPlanner.plan(it.title, it.meal, it.foods).toppings.size }.eachCount()
        println("STATS toppingCounts=$toppingCounts")
    }
}
