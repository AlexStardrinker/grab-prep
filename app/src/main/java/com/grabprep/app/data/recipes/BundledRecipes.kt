package com.grabprep.app.data.recipes

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.grabprep.app.i18n.RecipeTexts
import com.grabprep.matching.MealType
import com.grabprep.matching.Recipe

/**
 * The offline recipe collection shipped in assets/recipes.db (built by tools/recipes/build.py).
 *
 * SQLite can't read a file inside the APK, so the database is copied to app storage the first
 * time it's needed and again after each app update. It is opened read-only.
 */
class BundledRecipes(private val context: Context) {
    private val db: SQLiteDatabase by lazy { open() }

    /**
     * All recipes as the matcher needs them (id, title, food names), plus the alias table.
     * [onCatalog] gets a catalog of the first [FIRST_RECIPES] as soon as they are read, a bigger
     * one after every [BATCH] more, and last the complete one. Call it off the main thread.
     */
    fun loadCatalog(onCatalog: (RecipeCatalog) -> Unit) {
        val aliases = HashMap<String, String>()
        db.rawQuery("SELECT alias, food FROM alias", null).use { c ->
            while (c.moveToNext()) aliases[c.getString(0)] = c.getString(1)
        }
        db.rawQuery("SELECT id, title, foods, meal, minutes, step_count, lunch FROM recipe", null).use { c ->
            fun next(): Recipe? = if (!c.moveToNext()) null else Recipe(
                id = c.getLong(0).toString(),
                title = c.getString(1),
                ingredients = RecipeRows.parseFoods(c.getString(2)),
                meal = MealType.fromCode(c.getString(3)),
                minutes = if (c.isNull(4)) null else c.getInt(4),
                stepCount = c.getInt(5),
                lunch = c.getInt(6) != 0,
            )
            readInBatches(FIRST_RECIPES, BATCH, ::next) { recipes, complete ->
                onCatalog(RecipeCatalog(recipes, aliases, complete))
            }
        }
    }

    fun detail(id: String): RecipeDetail? {
        val rowId = id.toLongOrNull() ?: return null
        val sql = "SELECT title, ingredients, steps, foods, minutes, meal FROM recipe WHERE id = ?"
        return db.rawQuery(sql, arrayOf(rowId.toString())).use { c ->
            if (!c.moveToFirst()) return@use null
            RecipeDetail(
                id = id,
                title = c.getString(0),
                ingredients = RecipeRows.parseIngredientLines(c.getString(1)),
                steps = RecipeRows.parseSteps(c.getString(2)),
                foods = RecipeRows.parseFoods(c.getString(3)).map { it.name },
                minutes = if (c.isNull(4)) null else c.getInt(4),
                meal = MealType.fromCode(c.getString(5)),
            )
        }
    }

    private val descriptions: SQLiteDatabase? by lazy {
        if (context.assets.list("").orEmpty().contains(DESCRIPTIONS_DB)) {
            openAssetDatabase(context, DESCRIPTIONS_DB, "recipe_descriptions")
        } else null
    }

    /** The dish description, German for [language] "de" and English for everyone else. */
    fun description(id: String, language: String?): String? {
        val column = if (language == "de") "de" else "en"
        return descriptions?.rawQuery("SELECT $column FROM description WHERE id = ?", arrayOf(id))?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }

    private var textsCache: RecipeTexts? = null

    /**
     * Translated recipe titles and texts for [language] ("pt", "ja"), or English when there are
     * none. A recipe without a whole translation gets its English text in metric amounts and
     * Celsius (metric.db). Opens a database, so call it off the main thread.
     */
    @Synchronized
    fun texts(language: String?): RecipeTexts {
        textsCache?.let { if (it.language == language) return it }
        val asset = "${RecipeTexts.FOLDER}/$language.db"
        val shippedFiles = context.assets.list(RecipeTexts.FOLDER).orEmpty()
        val shipped = language != null && shippedFiles.contains("$language.db")
        if (!shipped) return RecipeTexts.English.also { textsCache = null }
        val textDb = openAssetDatabase(context, asset, "recipe_text_$language")
        val metricDb = if (shippedFiles.contains(METRIC_DB)) {
            openAssetDatabase(context, "${RecipeTexts.FOLDER}/$METRIC_DB", "recipe_text_metric")
        } else null
        val titles = HashMap<String, String>(16_000)
        textDb.rawQuery("SELECT id, title FROM text", null).use { c ->
            while (c.moveToNext()) titles[c.getLong(0).toString()] = c.getString(1)
        }
        val sql = "SELECT title, ingredients, steps FROM text WHERE id = ?"
        fun row(db: SQLiteDatabase?, id: String): RecipeTexts.Translated? =
            db?.rawQuery(sql, arrayOf(id))?.use { c ->
                if (!c.moveToFirst()) null
                else RecipeTexts.Translated(
                    title = c.getString(0),
                    ingredients = if (c.isNull(1)) null else c.getString(1),
                    steps = if (c.isNull(2)) null else c.getString(2),
                )
            }
        return RecipeTexts(language, titles) { id ->
            val translated = row(textDb, id)
            if (translated?.ingredients != null && translated.steps != null) {
                translated
            } else {
                // No whole translation: the English text in metric amounts, under the translated title.
                row(metricDb, id)?.let { m -> m.copy(title = translated?.title ?: titles[id] ?: m.title) }
                    ?: translated
            }
        }.also { textsCache = it }
    }

    private fun open(): SQLiteDatabase = openAssetDatabase(context, DB_NAME, PREFS)

    private companion object {
        const val DB_NAME = "recipes.db"
        const val PREFS = "bundled_recipes"
        const val METRIC_DB = "metric.db"
        const val DESCRIPTIONS_DB = "descriptions.db"
        const val FIRST_RECIPES = 100
        const val BATCH = 2_500
    }
}
