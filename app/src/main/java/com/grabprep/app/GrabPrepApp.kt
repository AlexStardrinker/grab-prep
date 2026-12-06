package com.grabprep.app

import android.app.Application
import com.grabprep.app.billing.BillingRepository
import com.grabprep.app.billing.UnlockCache
import com.grabprep.app.data.GrabPrepDatabase
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.BundledRecipes
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.app.data.saved.SavedRecipes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

/** Holds app-wide singletons. Kept as manual wiring until the app needs a DI library. */
class GrabPrepApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: GrabPrepDatabase by lazy { GrabPrepDatabase.build(this) }
    val pantryRepository: PantryRepository by lazy { PantryRepository(database.pantryItemDao()) }
    val bundledRecipes: BundledRecipes by lazy { BundledRecipes(this) }
    val savedRecipes: SavedRecipes by lazy { SavedRecipes(this) }

    /** The recipe collection, loaded once off the main thread (about 15,000 recipes). */
    val recipeCatalog: Deferred<RecipeCatalog> by lazy {
        appScope.async(Dispatchers.IO) { bundledRecipes.loadCatalog() }
    }

    // The one-time unlock. Checked with Google Play each time the app comes to the front.
    val billing: BillingRepository by lazy {
        BillingRepository(this, UnlockCache(this), testUnlockAllowed = BuildConfig.DEBUG)
    }

    override fun onCreate() {
        super.onCreate()
        recipeCatalog.start()
    }
}
