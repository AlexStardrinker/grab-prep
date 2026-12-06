package com.grabprep.app.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.data.PantryRepository
import com.grabprep.matching.RecipeMatch
import com.grabprep.matching.RecipeMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Recipes ranked against what's in the kitchen, updated whenever the kitchen changes. */
class RecipesViewModel(
    pantryRepository: PantryRepository,
    matcher: RecipeMatcher,
) : ViewModel() {
    val matches: StateFlow<List<RecipeMatch>> = pantryRepository.items
        .map { items -> matcher.rank(items.map { it.name }) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GrabPrepApp
                RecipesViewModel(app.pantryRepository, app.recipeMatcher)
            }
        }
    }
}
