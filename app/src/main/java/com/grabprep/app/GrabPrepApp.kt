package com.grabprep.app

import android.app.Application
import android.os.SystemClock
import android.util.Log
import com.grabprep.app.billing.BillingRepository
import com.grabprep.app.billing.UnlockCache
import com.grabprep.app.data.Appearance
import com.grabprep.app.data.GrabPrepDatabase
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.BundledRecipes
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.app.data.saved.SavedRecipes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.grabprep.app.i18n.AppLanguages
import com.grabprep.app.i18n.FoodNames
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Holds app-wide singletons. Kept as manual wiring until the app needs a DI library. */
class GrabPrepApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: GrabPrepDatabase by lazy { GrabPrepDatabase.build(this) }
    val pantryRepository: PantryRepository by lazy { PantryRepository(database.pantryItemDao()) }
    val bundledRecipes: BundledRecipes by lazy { BundledRecipes(this) }
    val savedRecipes: SavedRecipes by lazy { SavedRecipes(this) }
    val appearance: Appearance by lazy { Appearance(this) }

    private val catalog = MutableStateFlow<RecipeCatalog?>(null)

    /**
     * The recipe collection (about 10,000 recipes), loaded once off the main thread. Null at first,
     * then the first 100 recipes, then (once those are on screen) more in batches until
     * [RecipeCatalog.complete].
     */
    val recipeCatalog: StateFlow<RecipeCatalog?> = catalog

    private val firstScreen = CountDownLatch(1)

    /** Called once Cook tonight shows recipes; reading the rest would slow the app's start down. */
    fun firstRecipesShown() = firstScreen.countDown()

    private var foodNamesCache: FoodNames? = null
    private var foodNamesLocale: Locale? = null

    /** Food names in [locale]'s language, or English names when the app has none for it. */
    @Synchronized
    fun foodNames(locale: Locale = AppLanguages.foodLocale(resources.configuration.locales[0])): FoodNames {
        foodNamesCache?.let { if (foodNamesLocale == locale) return it }
        val tsv = assets.open(FoodNames.ASSET).bufferedReader().use { it.readText() }
        return FoodNames.parse(tsv, locale).also {
            foodNamesCache = it
            foodNamesLocale = locale
        }
    }

    // The one-time unlock. Checked with Google Play each time the app comes to the front.
    val billing: BillingRepository by lazy {
        BillingRepository(this, UnlockCache(this), testUnlockAllowed = BuildConfig.DEBUG)
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch(Dispatchers.IO) {
            val start = SystemClock.elapsedRealtime()
            bundledRecipes.loadCatalog {
                Log.i("Recipes", "${it.recipes.size} recipes ready after ${SystemClock.elapsedRealtime() - start} ms")
                catalog.value = it
                // Returns at once after the first time. The limit covers a start on another screen.
                if (!it.complete) firstScreen.await(FIRST_SCREEN_LIMIT_S, TimeUnit.SECONDS)
            }
        }
    }

    private companion object {
        const val FIRST_SCREEN_LIMIT_S = 5L
    }
}
