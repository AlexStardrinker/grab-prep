package com.grabprep.app.data

import kotlinx.coroutines.flow.Flow

class PantryRepository(private val dao: PantryItemDao) {
    val items: Flow<List<PantryItem>> = dao.observeAll()

    /** Adds a food by name. Returns false when the name is blank or already in the pantry. */
    suspend fun add(rawName: String): Boolean {
        val name = normalizeName(rawName) ?: return false
        return dao.insert(PantryItem(name = name)) != -1L
    }

    suspend fun remove(item: PantryItem) = dao.delete(item)

    companion object {
        /** Trims and collapses whitespace; returns null for blank input. */
        fun normalizeName(raw: String): String? =
            raw.trim().replace(Regex("\\s+"), " ").takeIf { it.isNotEmpty() }
    }
}
