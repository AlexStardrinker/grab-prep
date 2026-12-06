package com.grabprep.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryItemDao {
    @Query("SELECT * FROM pantry_items ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<PantryItem>>

    /** Returns the new row id, or -1 if an item with the same name already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: PantryItem): Long

    @Delete
    suspend fun delete(item: PantryItem)

    @Query("UPDATE pantry_items SET ran_out = :ranOut WHERE id = :id")
    suspend fun setRanOut(id: Long, ranOut: Boolean)

    /** Adding a food that is crossed out as "ran out" brings it back. */
    @Query("UPDATE pantry_items SET ran_out = 0 WHERE name = :name")
    suspend fun restock(name: String)

    @Query("SELECT * FROM avoided_foods ORDER BY name COLLATE NOCASE")
    fun observeAvoided(): Flow<List<AvoidedFood>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAvoided(food: AvoidedFood): Long

    @Delete
    suspend fun deleteAvoided(food: AvoidedFood)
}
