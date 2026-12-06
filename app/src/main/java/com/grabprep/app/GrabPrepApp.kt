package com.grabprep.app

import android.app.Application
import com.grabprep.app.billing.BillingRepository
import com.grabprep.app.billing.UnlockCache
import com.grabprep.app.data.GrabPrepDatabase
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.SampleRecipes
import com.grabprep.matching.IngredientSearch
import com.grabprep.matching.RecipeMatcher

/** Holds app-wide singletons. Kept as manual wiring until the app needs a DI library. */
class GrabPrepApp : Application() {
    val database: GrabPrepDatabase by lazy { GrabPrepDatabase.build(this) }
    val pantryRepository: PantryRepository by lazy { PantryRepository(database.pantryItemDao()) }

    // Built once from the recipe list and reused. Swap SampleRecipes for the real dataset later.
    val recipeMatcher: RecipeMatcher by lazy { RecipeMatcher(SampleRecipes.all) }
    val ingredientSearch: IngredientSearch by lazy { IngredientSearch(SampleRecipes.all) }

    // The one-time unlock. Checked with Google Play each time the app comes to the front.
    val billing: BillingRepository by lazy {
        BillingRepository(this, UnlockCache(this), testUnlockAllowed = BuildConfig.DEBUG)
    }
}
