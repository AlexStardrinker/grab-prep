package com.grabprep.app.data.recipes

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import com.grabprep.matching.MealType
import com.grabprep.matching.Recipe
import java.io.File

/**
 * The offline recipe collection shipped in assets/recipes.db (built by tools/recipes/build.py).
 *
 * SQLite can't read a file inside the APK, so the database is copied to app storage the first
 * time it's needed and again after each app update. It is opened read-only.
 */
class BundledRecipes(private val context: Context) {
    private val db: SQLiteDatabase by lazy { open() }

    /** All recipes as the matcher needs them (id, title, food names), plus the alias table. */
    fun loadCatalog(): RecipeCatalog {
        val recipes = ArrayList<Recipe>(16_000)
        db.rawQuery("SELECT id, title, foods, meal, minutes, step_count FROM recipe", null).use { c ->
            while (c.moveToNext()) {
                recipes += Recipe(
                    id = c.getLong(0).toString(),
                    title = c.getString(1),
                    ingredients = RecipeRows.parseFoods(c.getString(2)),
                    meal = MealType.fromCode(c.getString(3)),
                    minutes = if (c.isNull(4)) null else c.getInt(4),
                    stepCount = c.getInt(5),
                )
            }
        }
        val aliases = HashMap<String, String>()
        db.rawQuery("SELECT alias, food FROM alias", null).use { c ->
            while (c.moveToNext()) aliases[c.getString(0)] = c.getString(1)
        }
        return RecipeCatalog(recipes, aliases)
    }

    fun detail(id: String): RecipeDetail? {
        val rowId = id.toLongOrNull() ?: return null
        val sql = """
            SELECT r.title, r.author, r.url, r.ingredients, r.steps, s.id, s.name, s.licence, s.licence_url, r.foods, r.minutes
            FROM recipe r JOIN source s ON s.id = r.source WHERE r.id = ?
        """.trimIndent()
        return db.rawQuery(sql, arrayOf(rowId.toString())).use { c ->
            if (!c.moveToFirst()) return@use null
            RecipeDetail(
                id = id,
                title = c.getString(0),
                author = c.getString(1),
                url = c.getString(2),
                ingredients = RecipeRows.parseIngredientLines(c.getString(3)),
                steps = RecipeRows.parseSteps(c.getString(4)),
                source = RecipeSource(c.getString(5), c.getString(6), c.getString(7), c.getString(8)),
                foods = RecipeRows.parseFoods(c.getString(9)).map { it.name },
                minutes = if (c.isNull(10)) null else c.getInt(10),
            )
        }
    }

    /** Recipe count per source, for the credits screen. */
    fun countsBySource(): Map<String, Int> =
        db.rawQuery("SELECT source, COUNT(*) FROM recipe GROUP BY source", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), c.getInt(1)) }
        }

    private fun open(): SQLiteDatabase {
        val file = File(context.noBackupFilesDir, DB_NAME)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val installedAt = appUpdateTime()
        if (!file.exists() || prefs.getLong(KEY_COPIED_FOR, -1L) != installedAt) {
            val tmp = File(context.noBackupFilesDir, "$DB_NAME.tmp")
            context.assets.open(DB_NAME).use { input -> tmp.outputStream().use { input.copyTo(it) } }
            if (!tmp.renameTo(file)) {
                file.delete()
                check(tmp.renameTo(file)) { "Could not install the recipe database" }
            }
            prefs.edit().putLong(KEY_COPIED_FOR, installedAt).apply()
        }
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
    }

    private fun appUpdateTime(): Long {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        return info.lastUpdateTime
    }

    private companion object {
        const val DB_NAME = "recipes.db"
        const val PREFS = "bundled_recipes"
        const val KEY_COPIED_FOR = "copied_for_update_time"
    }
}
