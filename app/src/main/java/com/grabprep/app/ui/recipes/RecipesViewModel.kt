package com.grabprep.app.ui.recipes

import android.app.Activity
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.R
import com.grabprep.app.i18n.FoodNames
import com.grabprep.app.i18n.RecipeTexts
import com.grabprep.app.billing.BillingRepository
import com.grabprep.app.billing.FreeTier
import com.grabprep.app.billing.UnlockStatus
import com.grabprep.app.data.PantryRepository
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.matching.BuyOneThing
import com.grabprep.matching.DailyPick
import com.grabprep.matching.KitchenInsights
import com.grabprep.matching.MatchOptions
import com.grabprep.matching.MealSlot
import com.grabprep.matching.MealTime
import com.grabprep.matching.MealType
import com.grabprep.matching.RecipeFilter
import com.grabprep.matching.RecipeMatch
import com.grabprep.matching.RecipeSearch
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The meal chips on Cook tonight. One is always selected; Dinner is the default. */
enum class MealChip(
    @param:StringRes val label: Int,
    /** "24 dishes you can make now" (after the big number). */
    @param:PluralsRes val cookable: Int,
    /** "21 more dinners in the full app". */
    @param:PluralsRes val hidden: Int,
    /** "Show more dinners (5 left)". */
    @param:PluralsRes val showMore: Int,
    /** "No dishes match your kitchen yet", the quick version, and "No dishes use up kale yet". */
    @param:StringRes val none: Int,
    @param:StringRes val noneQuick: Int,
    @param:StringRes val noneUseUp: Int,
    val meals: Set<MealType>,
    /** Only recipes marked as a good lunch (they also stay under Dinner). */
    val lunchOnly: Boolean = false,
) {
    Dinner(
        R.string.meal_dinner, R.plurals.cookable_dinner, R.plurals.hidden_dinner, R.plurals.show_more_dinner,
        R.string.none_dinner, R.string.none_quick_dinner, R.string.none_use_up_dinner, RecipeFilter.DINNER,
    ),
    Lunch(
        R.string.meal_lunch, R.plurals.cookable_lunch, R.plurals.hidden_lunch, R.plurals.show_more_lunch,
        R.string.none_lunch, R.string.none_quick_lunch, R.string.none_use_up_lunch, RecipeFilter.DINNER, lunchOnly = true,
    ),
    Breakfast(
        R.string.meal_breakfast, R.plurals.cookable_breakfast, R.plurals.hidden_breakfast, R.plurals.show_more_breakfast,
        R.string.none_breakfast, R.string.none_quick_breakfast, R.string.none_use_up_breakfast, setOf(MealType.BREAKFAST),
    ),
    Sweet(
        R.string.meal_sweet, R.plurals.cookable_sweet, R.plurals.hidden_sweet, R.plurals.show_more_sweet,
        R.string.none_sweet, R.string.none_quick_sweet, R.string.none_use_up_sweet, setOf(MealType.SWEET),
    ),
    Drinks(
        R.string.meal_drinks, R.plurals.cookable_drinks, R.plurals.hidden_drinks, R.plurals.show_more_drinks,
        R.string.none_drinks, R.string.none_quick_drinks, R.string.none_use_up_drinks, setOf(MealType.DRINK),
    ),
    Basics(
        R.string.meal_basics, R.plurals.cookable_basics, R.plurals.hidden_basics, R.plurals.show_more_basics,
        R.string.none_basics, R.string.none_quick_basics, R.string.none_use_up_basics, setOf(MealType.BASICS),
    ),
}

private val MealChip.freeCategory: FreeTier.Category
    get() = when (this) {
        MealChip.Dinner -> FreeTier.Category.DINNER
        MealChip.Lunch -> FreeTier.Category.LUNCH
        MealChip.Breakfast -> FreeTier.Category.BREAKFAST
        MealChip.Sweet -> FreeTier.Category.SWEET
        MealChip.Drinks -> FreeTier.Category.DRINKS
        MealChip.Basics -> FreeTier.Category.BASICS
    }

/** What the user has picked above the list. */
data class CookControls(
    val meal: MealChip = MealChip.Dinner,
    val quick: Boolean = false,
    /** A kitchen food to use up, or null. */
    val useUp: String? = null,
    /** How many matches to show; grows with "Show more". */
    val shownLimit: Int = RecipesViewModel.PAGE,
    /** What's typed in the search box (after a short pause). Blank = not searching. */
    val query: String = "",
) {
    val searching: Boolean get() = query.isNotBlank()

    /** "21 more recipes in the full app" while searching, otherwise the meal chip's word ("dinners"). */
    @get:PluralsRes
    val hiddenText: Int get() = if (searching) R.plurals.hidden_recipes else meal.hidden

    /** "Show more recipes (5 left)" while searching, otherwise "Show more dinners (5 left)". */
    @get:PluralsRes
    val showMoreText: Int get() = if (searching) R.plurals.show_more_recipes else meal.showMore
}

/** The one dish suggested for this time of day, from the whole collection. Opening it needs the unlock. */
data class DailyDish(val slot: MealSlot, val match: RecipeMatch)

/** What Cook tonight shows: the matches this user can see, the summary, and the unlock offer if any. */
data class RecipesUiState(
    /** False until the first recipes have loaded (a fraction of a second after launch). */
    val loaded: Boolean = true,
    /** False while more recipes are still coming in; the lists and counts grow until then. */
    val complete: Boolean = true,
    /** True while the meal of the day waits for the whole collection. */
    val dailyPending: Boolean = false,
    val controls: CookControls = CookControls(),
    val kitchenFoods: List<String> = emptyList(),
    val daily: DailyDish? = null,
    /** Dishes in the current filter needing nothing you don't have. */
    val cookableNow: Int = 0,
    val matches: List<RecipeMatch> = emptyList(),
    /** Ids among [matches] that open only with the unlock (search results for a free user). */
    val locked: Set<String> = emptySet(),
    /** Matches beyond the ones shown; "Show more" reveals them. */
    val notShownCount: Int = 0,
    /** Matches the free version hides; the unlock would show them. */
    val hiddenCount: Int = 0,
    val buyOneThing: BuyOneThing? = null,
    val unlockStatus: UnlockStatus = UnlockStatus.Locked,
    /** The unlock price as Google Play shows it, or null before it loads. */
    val price: String? = null,
    val testUnlocked: Boolean = false,
)

/** Recipes ranked against what's in the kitchen, updated whenever the kitchen or the filters change. */
@OptIn(FlowPreview::class)
class RecipesViewModel(
    pantryRepository: PantryRepository,
    catalog: StateFlow<RecipeCatalog?>,
    private val billing: BillingRepository,
) : ViewModel() {
    private val controls = MutableStateFlow(CookControls())
    private val typed = MutableStateFlow("")

    private class Ranked(
        /** The search these matches answer. */
        val query: String,
        val kitchen: List<String>,
        val matches: List<RecipeMatch>,
        val cookableNow: Int,
        val buy: BuyOneThing?,
        /** True for search results, which are all listed whether or not they open. */
        val searched: Boolean,
        /** The recipes a free user can see in a meal's list and open from a search. */
        val free: Collection<String>,
        val complete: Boolean,
    )

    private class Daily(val pending: Boolean, val dish: DailyDish?)

    private data class RankKey(
        /** Each batch of recipes brings a new catalog, which has to be ranked again. */
        val catalog: RecipeCatalog,
        val kitchen: List<String>,
        val avoid: List<String>,
        val useUp: String?,
        val hideUnused: Boolean,
    )

    /**
     * Ranking all the recipes is the slow part; changing a chip or the search text reuses it.
     * The whole-kitchen ranking has its own place: the daily dish and the free picks need it too.
     */
    private val everydayRank = LastResult<RankKey, List<RecipeMatch>>()
    private val otherRank = LastResult<RankKey, List<RecipeMatch>>()

    private fun rank(key: RankKey): List<RecipeMatch> {
        val cache = if (key.useUp == null && key.hideUnused) everydayRank else otherRank
        return cache.get(key) {
            val options = MatchOptions(hideRecipesUsingNothing = key.hideUnused)
            key.catalog.matcher.rank(key.kitchen, options, useUp = key.useUp, avoid = key.avoid)
        }
    }

    private val ranked = combine(
        pantryRepository.items,
        pantryRepository.avoided,
        catalog.filterNotNull(),
        // "Show more" only shows more of the same list, so it doesn't rank again.
        controls.map { it.copy(shownLimit = PAGE) }.distinctUntilChanged(),
    ) { items, avoided, catalog, c ->
        // Foods marked "ran out" stay on the fridge door but don't count.
        val kitchen = items.filterNot { it.ranOut }.map { it.name }
        // A food to use up that has since left the kitchen no longer applies.
        val useUp = c.useUp?.takeIf { food -> kitchen.any { it.equals(food, ignoreCase = true) } }
        val avoid = avoided.map { it.name }
        val filter = RecipeFilter(meals = c.meal.meals, lunchOnly = c.meal.lunchOnly, maxMinutes = if (c.quick) QUICK_MINUTES else null)
        // The kitchen's matches without "quick" or "use this up": the free recipes come from these.
        val base: List<RecipeMatch>
        fun everyday() = rank(RankKey(catalog, kitchen, avoid, useUp = null, hideUnused = true))
        val matches = if (c.searching) {
            // A search looks through every recipe, whatever the meal chip, ranked by what you have,
            // with recipes named after the search first.
            val words = RecipeSearch.words(foodNames.toEnglishQuery(c.query))
            val all = rank(RankKey(catalog, kitchen, avoid, useUp, hideUnused = false))
            base = if (useUp == null) all.filter { it.usedCount > 0 } else everyday()
            all.filter {
                (!c.quick || (it.recipe.minutes ?: Int.MAX_VALUE) <= QUICK_MINUTES) &&
                    (RecipeSearch.matches(it.recipe, words) || recipeTexts.titleMatches(it.recipe, c.query))
            }
                .sortedByDescending { RecipeSearch.titleHit(it.recipe, words) || recipeTexts.titleMatches(it.recipe, c.query) }
        } else {
            val ranked = rank(RankKey(catalog, kitchen, avoid, useUp, hideUnused = true))
            base = if (useUp == null) ranked else everyday()
            ranked.filter { filter.accepts(it.recipe) }
        }
        val picks = FreeTier.picks(base)
        // Any of the free recipes opens from a search; a meal's list shows only that meal's ones.
        val free = if (c.searching) picks.values.flatten() else picks.getValue(c.meal.freeCategory)
        Ranked(
            query = c.query,
            kitchen = kitchen,
            matches = matches,
            cookableNow = KitchenInsights.cookableNow(matches),
            buy = if (useUp == null) KitchenInsights.buyOneThing(matches, catalog.matcher.foodNormalizer) else null,
            searched = c.searching,
            free = free,
            complete = catalog.complete,
        )
    }.flowOn(Dispatchers.Default)

    private val mealTime = MutableStateFlow(MealTime.at(LocalDateTime.now()))

    /** The chips, "use this up" and the free limit don't apply: it has its own pick of everything. */
    private val daily = combine(
        pantryRepository.items,
        pantryRepository.avoided,
        catalog.filterNotNull(),
        mealTime,
    ) { items, avoided, catalog, time ->
        // Picked once everything is in, so the suggestion doesn't change while it is being read.
        if (!catalog.complete) return@combine Daily(pending = true, dish = null)
        val kitchen = items.filterNot { it.ranOut }.map { it.name }
        // Usually the same ranking the list below needs, so the two share it.
        val ranked = rank(RankKey(catalog, kitchen, avoided.map { it.name }, useUp = null, hideUnused = true))
        Daily(pending = false, dish = DailyPick.pick(ranked, time)?.let { DailyDish(time.slot, it) })
    }.flowOn(Dispatchers.Default)

    val state: StateFlow<RecipesUiState> = combine(ranked, daily, controls, billing.status, billing.price) { r, daily, c, status, price ->
        val unlocked = status == UnlockStatus.Unlocked
        val limited = FreeTier.limit(r.matches, r.free, unlocked || r.searched) { it.recipe.id }
        val shown = limited.visible.take(c.shownLimit)
        RecipesUiState(
            // Until a new search is ready, keep the heading that goes with the list on screen.
            controls = c.copy(query = r.query),
            kitchenFoods = r.kitchen,
            daily = daily.dish,
            // The list may be complete a moment before the pick is.
            dailyPending = daily.pending,
            complete = r.complete,
            cookableNow = r.cookableNow,
            matches = shown,
            locked = if (unlocked) emptySet() else shown.map { it.recipe.id }.filterNot { it in r.free }.toSet(),
            notShownCount = limited.visible.size - shown.size,
            hiddenCount = limited.hiddenCount,
            buyOneThing = r.buy,
            unlockStatus = status,
            price = price,
            testUnlocked = billing.testUnlocked,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipesUiState(loaded = false))

    val notice: StateFlow<Int?> = billing.notice

    /** Called while the screen is in front, so the suggestion follows the clock. */
    fun checkTime() {
        mealTime.value = MealTime.at(LocalDateTime.now())
    }

    /** Called on every keystroke; the list follows once typing pauses. */
    fun search(text: String) {
        typed.value = text
    }

    /** Food names in the app's language, so a search for "frango" finds chicken recipes. */
    var foodNames: FoodNames = FoodNames.English

    /** Translated recipe titles, so a search in the app's language finds them; set by the screen. */
    var recipeTexts: RecipeTexts = RecipeTexts.English

    init {
        viewModelScope.launch {
            typed.debounce { if (it.isBlank()) 0L else SEARCH_PAUSE_MS }.collect { q ->
                controls.update { if (it.query == q.trim()) it else it.copy(query = q.trim(), shownLimit = PAGE) }
            }
        }
    }

    fun selectMeal(meal: MealChip) = controls.update { it.copy(meal = meal, shownLimit = PAGE) }

    fun toggleQuick() = controls.update { it.copy(quick = !it.quick, shownLimit = PAGE) }

    fun useUp(food: String?) = controls.update { it.copy(useUp = food, shownLimit = PAGE) }

    fun showMore() = controls.update { it.copy(shownLimit = it.shownLimit + PAGE) }

    fun buy(activity: Activity) = billing.buy(activity)

    fun restore() = billing.restore()

    fun resetTestUnlock() = billing.resetTestUnlock()

    fun clearNotice() = billing.clearNotice()

    companion object {
        /** A short list: the best few are what anyone reads. "Show more" adds another page. */
        const val PAGE = 20
        const val QUICK_MINUTES = 30
        const val SEARCH_PAUSE_MS = 250L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GrabPrepApp
                RecipesViewModel(app.pantryRepository, app.recipeCatalog, app.billing)
            }
        }
    }
}
