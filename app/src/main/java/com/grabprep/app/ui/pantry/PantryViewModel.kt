package com.grabprep.app.ui.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.data.PantryItem
import com.grabprep.app.data.PantryRepository
import com.grabprep.matching.IngredientSearch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PantryViewModel(
    private val repository: PantryRepository,
    private val search: IngredientSearch,
) : ViewModel() {
    val items: StateFlow<List<PantryItem>> = repository.items
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** One-tap foods to add: the ones most recipes use, minus what's already in the kitchen. */
    val quickPicks: StateFlow<List<String>> = repository.items
        .map { items -> search.quickPicks(limit = QUICK_PICK_COUNT, exclude = items.map { it.name }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), search.quickPicks(limit = QUICK_PICK_COUNT))

    /** Foods matching what the user is typing, minus what's already in the kitchen. */
    fun suggestions(query: String): List<String> =
        search.suggest(query, limit = SUGGESTION_COUNT, exclude = items.value.map { it.name })

    fun add(name: String) {
        viewModelScope.launch { repository.add(name) }
    }

    fun remove(item: PantryItem) {
        viewModelScope.launch { repository.remove(item) }
    }

    companion object {
        private const val QUICK_PICK_COUNT = 12
        private const val SUGGESTION_COUNT = 6

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GrabPrepApp
                PantryViewModel(app.pantryRepository, app.ingredientSearch)
            }
        }
    }
}
