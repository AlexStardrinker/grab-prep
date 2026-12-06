package com.grabprep.matching

import java.io.File
import java.sql.DriverManager

/** The real bundled recipes (title, meal, foods), read from the app's recipes.db for whole-collection tests. */
object BundledRecipesFixture {
    data class Row(val id: String, val title: String, val meal: MealType, val foods: List<String>)

    val rows: List<Row> by lazy {
        val db = listOf(File("../app/src/main/assets/recipes.db"), File("app/src/main/assets/recipes.db")).first { it.exists() }
        DriverManager.getConnection("jdbc:sqlite:${db.absolutePath}").use { c ->
            c.createStatement().executeQuery("SELECT id, title, meal, foods FROM recipe ORDER BY id").use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            Row(
                                id = rs.getLong(1).toString(),
                                title = rs.getString(2),
                                meal = MealType.entries.firstOrNull { it.name.equals(rs.getString(3), ignoreCase = true) } ?: MealType.MAIN,
                                foods = rs.getString(4).split('|').filter { it.isNotBlank() },
                            ),
                        )
                    }
                }
            }
        }
    }
}
