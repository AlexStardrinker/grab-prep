package com.grabprep.app

import android.app.Application
import com.grabprep.app.data.GrabPrepDatabase
import com.grabprep.app.data.PantryRepository

/** Holds app-wide singletons. Kept as manual wiring until the app needs a DI library. */
class GrabPrepApp : Application() {
    val database: GrabPrepDatabase by lazy { GrabPrepDatabase.build(this) }
    val pantryRepository: PantryRepository by lazy { PantryRepository(database.pantryItemDao()) }
}
