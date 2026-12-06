package com.grabprep.app.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.matching.RecipeMatch
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** What the Recipes tab shows. */
sealed interface RecipesState {
    data object Loading : RecipesState
    data class Ready(val matches: List<RecipeMatch>, val totalMatches: Int) : RecipesState
}

/** Recipes ranked against what's in the kitchen, updated whenever the kitchen changes. */
class RecipesViewModel(
    pantryRepository: PantryRepository,
    catalog: Deferred<RecipeCatalog>,
) : ViewModel() {
    val state: StateFlow<RecipesState> = combine(pantryRepository.items, flow { emit(catalog.await()) }) { items, catalog ->
        val ranked = catalog.matcher.rank(items.map { it.name })
        // The best matches are all anyone scrolls through; a list of thousands helps nobody.
        RecipesState.Ready(ranked.take(MAX_SHOWN), ranked.size)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipesState.Loading)

    companion object {
        const val MAX_SHOWN = 200

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GrabPrepApp
                RecipesViewModel(app.pantryRepository, app.recipeCatalog)
            }
        }
    }
}
