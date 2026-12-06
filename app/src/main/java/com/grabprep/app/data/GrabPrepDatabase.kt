package com.grabprep.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** The on-device database. Everything stays on the phone; there is no server or account. */
@Database(entities = [PantryItem::class], version = 1, exportSchema = true)
abstract class GrabPrepDatabase : RoomDatabase() {
    abstract fun pantryItemDao(): PantryItemDao

    companion object {
        const val NAME = "grabprep.db"

        fun build(context: Context): GrabPrepDatabase =
            Room.databaseBuilder(context.applicationContext, GrabPrepDatabase::class.java, NAME)
                .build()
    }
}
