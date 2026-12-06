package com.grabprep.app.data.saved

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Recipes the user hearted, newest first. Only recipe ids are kept, on the phone, in a small
 * preferences file (the recipes themselves are in the bundled database).
 */
class SavedRecipes(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _ids = MutableStateFlow(load())
    val ids: StateFlow<List<String>> = _ids.asStateFlow()

    fun isSaved(id: String): Boolean = id in _ids.value

    fun toggle(id: String) {
        val now = System.currentTimeMillis()
        val entries = read().toMutableMap()
        if (entries.remove(id) == null) entries[id] = now
        prefs.edit().putStringSet(KEY, entries.map { (k, v) -> "$k:$v" }.toSet()).apply()
        _ids.value = order(entries)
    }

    private fun load(): List<String> = order(read())

    private fun read(): Map<String, Long> =
        prefs.getStringSet(KEY, emptySet()).orEmpty().mapNotNull { entry ->
            val id = entry.substringBefore(':')
            val at = entry.substringAfter(':', "0").toLongOrNull() ?: 0L
            if (id.isEmpty()) null else id to at
        }.toMap()

    private fun order(entries: Map<String, Long>): List<String> =
        entries.entries.sortedByDescending { it.value }.map { it.key }

    private companion object {
        const val PREFS = "saved_recipes"
        const val KEY = "ids"
    }
}
