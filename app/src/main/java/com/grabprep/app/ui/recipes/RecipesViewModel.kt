package com.grabprep.app.ui.recipes

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.billing.BillingRepository
import com.grabprep.app.billing.FreeTier
import com.grabprep.app.billing.UnlockStatus
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.matching.RecipeFilter
import com.grabprep.matching.RecipeMatch
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the Recipes tab shows: the matches this user can see, and the unlock offer if any. */
data class RecipesUiState(
    /** False until the recipe collection has loaded (a fraction of a second after launch). */
    val loaded: Boolean = true,
    val matches: List<RecipeMatch> = emptyList(),
    /** Matches beyond the [RecipesViewModel.MAX_SHOWN] shown to unlocked users. */
    val notShownCount: Int = 0,
    /** Matches the free version hides; the unlock would show them. */
    val hiddenCount: Int = 0,
    val unlockStatus: UnlockStatus = UnlockStatus.Locked,
    /** The unlock price as Google Play shows it, or null before it loads. */
    val price: String? = null,
    val testUnlocked: Boolean = false,
)

/** Recipes ranked against what's in the kitchen, updated whenever the kitchen changes. */
class RecipesViewModel(
    pantryRepository: PantryRepository,
    catalog: Deferred<RecipeCatalog>,
    private val billing: BillingRepository,
) : ViewModel() {
    private val ranked = combine(pantryRepository.items, flow { emit(catalog.await()) }) { items, catalog ->
        // Real food first: drinks, sweets and sauces stay out of the list (filters for them come next).
        val filter = RecipeFilter()
        catalog.matcher.rank(items.map { it.name }).filter { filter.accepts(it.recipe) }
    }.flowOn(Dispatchers.Default)

    val state: StateFlow<RecipesUiState> = combine(ranked, billing.status, billing.price) { all, status, price ->
        val limited = FreeTier.limit(all, unlocked = status == UnlockStatus.Unlocked)
        // The best matches are all anyone scrolls through; a list of thousands helps nobody.
        val shown = limited.visible.take(MAX_SHOWN)
        RecipesUiState(
            matches = shown,
            notShownCount = limited.visible.size - shown.size,
            hiddenCount = limited.hiddenCount,
            unlockStatus = status,
            price = price,
            testUnlocked = billing.testUnlocked,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipesUiState(loaded = false))

    val notice: StateFlow<String?> = billing.notice

    fun buy(activity: Activity) = billing.buy(activity)

    fun restore() = billing.restore()

    fun resetTestUnlock() = billing.resetTestUnlock()

    fun clearNotice() = billing.clearNotice()

    companion object {
        const val MAX_SHOWN = 200

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GrabPrepApp
                RecipesViewModel(app.pantryRepository, app.recipeCatalog, app.billing)
            }
        }
    }
}
