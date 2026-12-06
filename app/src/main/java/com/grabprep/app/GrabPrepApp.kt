package com.grabprep.app

import android.app.Application
import com.grabprep.app.data.GrabPrepDatabase
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.BundledRecipes
import com.grabprep.app.data.recipes.RecipeCatalog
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

    /** The recipe collection, loaded once off the main thread (about 15,000 recipes). */
    val recipeCatalog: Deferred<RecipeCatalog> by lazy {
        appScope.async(Dispatchers.IO) { bundledRecipes.loadCatalog() }
    }

    override fun onCreate() {
        super.onCreate()
        recipeCatalog.start()
    }
}
