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
import com.grabprep.matching.RecipeMatch
import com.grabprep.matching.RecipeMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the Recipes tab shows: the matches this user can see, and the unlock offer if any. */
data class RecipesUiState(
    val matches: List<RecipeMatch> = emptyList(),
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
    matcher: RecipeMatcher,
    private val billing: BillingRepository,
) : ViewModel() {
    private val ranked = pantryRepository.items
        .map { items -> matcher.rank(items.map { it.name }) }
        .flowOn(Dispatchers.Default)

    val state: StateFlow<RecipesUiState> = combine(ranked, billing.status, billing.price) { all, status, price ->
        val limited = FreeTier.limit(all, unlocked = status == UnlockStatus.Unlocked)
        RecipesUiState(
            matches = limited.visible,
            hiddenCount = limited.hiddenCount,
            unlockStatus = status,
            price = price,
            testUnlocked = billing.testUnlocked,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipesUiState())

    val notice: StateFlow<String?> = billing.notice

    fun buy(activity: Activity) = billing.buy(activity)

    fun restore() = billing.restore()

    fun resetTestUnlock() = billing.resetTestUnlock()

    fun clearNotice() = billing.clearNotice()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GrabPrepApp
                RecipesViewModel(app.pantryRepository, app.recipeMatcher, app.billing)
            }
        }
    }
}
