package com.grabprep.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One food the user has at home. */
@Entity(
    tableName = "pantry_items",
    indices = [Index(value = ["name"], unique = true)],
)
data class PantryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    @ColumnInfo(name = "added_at") val addedAt: Long = System.currentTimeMillis(),
    /** "Ran out": stays on the fridge door crossed out, so adding it back is one tap. Not used for matching. */
    @ColumnInfo(name = "ran_out", defaultValue = "0") val ranOut: Boolean = false,
)

/** A food the user never wants in a recipe ("foods I avoid"). */
@Entity(
    tableName = "avoided_foods",
    indices = [Index(value = ["name"], unique = true)],
)
data class AvoidedFood(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
)
