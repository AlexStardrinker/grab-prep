package com.grabprep.app.data

import kotlinx.coroutines.flow.Flow

class PantryRepository(private val dao: PantryItemDao) {
    /** Everything on the fridge door, including foods marked "ran out". */
    val items: Flow<List<PantryItem>> = dao.observeAll()
    val avoided: Flow<List<AvoidedFood>> = dao.observeAvoided()

    /** Adds a food by name, or brings it back if it was marked "ran out". False when blank. */
    suspend fun add(rawName: String): Boolean {
        val name = normalizeName(rawName) ?: return false
        if (dao.insert(PantryItem(name = name)) == -1L) dao.restock(name)
        return true
    }

    suspend fun remove(item: PantryItem) = dao.delete(item)

    suspend fun setRanOut(item: PantryItem, ranOut: Boolean) = dao.setRanOut(item.id, ranOut)

    suspend fun avoid(rawName: String): Boolean {
        val name = normalizeName(rawName) ?: return false
        return dao.insertAvoided(AvoidedFood(name = name)) != -1L
    }

    suspend fun stopAvoiding(food: AvoidedFood) = dao.deleteAvoided(food)

    companion object {
        /** Trims and collapses whitespace; returns null for blank input. */
        fun normalizeName(raw: String): String? =
            raw.trim().replace(Regex("\\s+"), " ").takeIf { it.isNotEmpty() }
    }
}
