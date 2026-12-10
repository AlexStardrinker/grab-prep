package com.grabprep.app.ui.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.data.AvoidedFood
import com.grabprep.app.data.PantryItem
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.app.i18n.FoodNames
import com.grabprep.matching.IngredientSearch
import com.grabprep.matching.Shelf
import com.grabprep.matching.Shelves
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** My kitchen: foods grouped by shelf like magnets on a fridge door. */
data class KitchenUiState(
    /** False until the kitchen has been read from the phone, so quick setup doesn't flash up. */
    val loaded: Boolean = false,
    val shelves: Map<Shelf, List<PantryItem>> = emptyMap(),
    val avoided: List<AvoidedFood> = emptyList(),
) {
    val isEmpty: Boolean get() = shelves.values.all { it.isEmpty() }
}

class PantryViewModel(
    private val repository: PantryRepository,
    private val catalog: StateFlow<RecipeCatalog?>,
    /** Food names in the app's language; typed names are stored in English so recipes match. */
    private val foodNames: () -> FoodNames = { FoodNames.English },
) : ViewModel() {
    private val items: StateFlow<List<PantryItem>> = repository.items
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val state: StateFlow<KitchenUiState> = combine(repository.items, repository.avoided) { items, avoided ->
        KitchenUiState(
            loaded = true,
            shelves = Shelf.entries.associateWith { shelf -> items.filter { Shelves.of(it.name) == shelf } },
            avoided = avoided,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KitchenUiState())

    /** Type-ahead in the app's language, over the recipes loaded so far. */
    private fun typeAhead(): IngredientSearch? = catalog.value?.searchIn(foodNames())

    /** One-tap foods to add: the ones most recipes use, minus what's already on the door. */
    // From the whole collection only, so the buttons don't move around under a finger while it loads.
    private val search = catalog.filterNotNull().filter { it.complete }.map { it.search }

    val quickPicks: StateFlow<List<String>> = combine(repository.items, search) { items, search ->
        search.quickPicks(limit = QUICK_PICK_COUNT, exclude = items.map { it.name })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Every food that matches what the user is typing, best match first (all foods when nothing is
     * typed yet), minus what's already in the kitchen and not run out.
     */
    fun suggestions(query: String): List<String> {
        val search = typeAhead() ?: return emptyList()
        val exclude = items.value.filterNot { it.ranOut }.map { it.name }
        return if (query.isBlank()) search.all(exclude) else search.suggest(query, limit = Int.MAX_VALUE, exclude = exclude)
    }

    /** Same as [suggestions], for the foods-I-avoid field: minus what's already avoided. */
    fun avoidSuggestions(query: String): List<String> {
        val search = typeAhead() ?: return emptyList()
        val exclude = state.value.avoided.map { it.name }
        return if (query.isBlank()) search.all(exclude) else search.suggest(query, limit = Int.MAX_VALUE, exclude = exclude)
    }

    fun add(name: String) {
        viewModelScope.launch { repository.add(foodNames().toEnglish(name)) }
    }

    fun addAll(names: Collection<String>) {
        viewModelScope.launch { names.forEach { repository.add(it) } }
    }

    fun remove(item: PantryItem) {
        viewModelScope.launch { repository.remove(item) }
    }

    fun toggleRanOut(item: PantryItem) {
        viewModelScope.launch { repository.setRanOut(item, !item.ranOut) }
    }

    fun avoid(name: String) {
        viewModelScope.launch { repository.avoid(foodNames().toEnglish(name)) }
    }

    fun stopAvoiding(food: AvoidedFood) {
        viewModelScope.launch { repository.stopAvoiding(food) }
    }

    companion object {
        private const val QUICK_PICK_COUNT = 12
        private const val SUGGESTION_COUNT = 6

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GrabPrepApp
                PantryViewModel(app.pantryRepository, app.recipeCatalog, foodNames = { app.foodNames() })
            }
        }
    }
}
