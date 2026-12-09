package com.grabprep.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.grabprep.app.data.LanguageSetting
import com.grabprep.app.i18n.AppLanguages
import com.grabprep.app.i18n.LocalFoodNames
import com.grabprep.app.i18n.LocalRecipeTexts
import com.grabprep.app.i18n.RecipeTexts
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.grabprep.app.ui.cook.CookModeScreen
import com.grabprep.app.ui.credits.CreditsScreen
import com.grabprep.app.ui.pantry.PantryScreen
import com.grabprep.app.ui.privacy.PrivacyPolicyScreen
import com.grabprep.app.ui.recipe.RecipeDetailScreen
import com.grabprep.app.ui.recipes.RecipesScreen
import com.grabprep.app.ui.saved.SavedScreen
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.app.ui.tutorial.TutorialScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    // The language picked in settings (if any) replaces the phone's for everything this screen shows.
    override fun attachBaseContext(newBase: android.content.Context) = super.attachBaseContext(LanguageSetting.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always light, so the status and navigation bar icons are dark, even when the phone is in dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(LIGHT_NAV_SCRIM, DARK_NAV_SCRIM),
        )
        setContent {
            // Food names in the phone's language when we have them, English otherwise (see AppLanguages).
            val locale = LocalConfiguration.current.locales[0]
            val app = application as GrabPrepApp
            val foodNames = app.foodNames(AppLanguages.foodLocale(locale))
            // Recipe titles (and, for German, whole recipes) in the phone's language, with metric
            // amounts and Celsius in the rest; English until loaded.
            val recipeLanguage = AppLanguages.recipeLanguage(locale)
            val recipeTexts by produceState(RecipeTexts.English, recipeLanguage) {
                value = withContext(Dispatchers.IO) { app.bundledRecipes.texts(recipeLanguage) }
            }
            CompositionLocalProvider(LocalFoodNames provides foodNames, LocalRecipeTexts provides recipeTexts) {
                GrabPrepTheme {
                    // A short how-to the first time the app is opened.
                    val tutorialSeen by app.tutorial.seen.collectAsStateWithLifecycle()
                    if (tutorialSeen) {
                        GrabPrepAppContent(onShowTutorial = app.tutorial::show)
                    } else {
                        TutorialScreen(onDone = app.tutorial::markSeen)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Picks up purchases made or cleared while the app was in the background, and refunds.
        (application as GrabPrepApp).billing.refresh()
    }
}

/** Android's own see-through colours behind three-button navigation. */
private val LIGHT_NAV_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
private val DARK_NAV_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)

/** The three tabs of the bottom bar. */
enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    Cook(R.string.tab_cook, R.drawable.ic_cook),
    Kitchen(R.string.tab_kitchen, R.drawable.ic_kitchen),
    Saved(R.string.tab_saved, R.drawable.ic_heart_outline),
}

/** Recipe page, credits and privacy policy open over the tabs; kept as plain state since there are only a few such screens. */
private const val NO_RECIPE = ""

@Composable
private fun GrabPrepAppContent(onShowTutorial: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.Cook) }
    var openRecipeId by rememberSaveable { mutableStateOf(NO_RECIPE) }
    var showCredits by rememberSaveable { mutableStateOf(false) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var cooking by rememberSaveable { mutableStateOf(false) }
    // Keeps each tab's scroll position and typed text while a recipe or another tab is on screen.
    val tabStates = rememberSaveableStateHolder()

    val closeTop: () -> Unit = {
        when {
            showPrivacy -> showPrivacy = false
            showCredits -> showCredits = false
            cooking -> cooking = false
            else -> openRecipeId = NO_RECIPE
        }
    }
    val onTop = showCredits || openRecipeId != NO_RECIPE
    BackHandler(enabled = onTop) { closeTop() }
    // Back from another tab goes to Cook tonight before leaving the app.
    BackHandler(enabled = !onTop && tab != Tab.Cook) { tab = Tab.Cook }

    if (cooking && openRecipeId != NO_RECIPE) {
        // Cook mode fills the whole screen, with its own dark background.
        CookModeScreen(openRecipeId, onClose = closeTop)
        return
    }
    Scaffold(
        bottomBar = { if (!onTop) BottomBar(tab, onSelect = { tab = it }) },
    ) { padding ->
        val content = Modifier.fillMaxSize().padding(padding)
        when {
            showPrivacy -> PrivacyPolicyScreen(onBack = closeTop, modifier = content)
            showCredits -> CreditsScreen(
                onBack = closeTop,
                onOpenPrivacyPolicy = { showPrivacy = true },
                onShowTutorial = onShowTutorial,
                modifier = content,
            )
            openRecipeId != NO_RECIPE -> RecipeDetailScreen(
                openRecipeId,
                onBack = closeTop,
                onStartCooking = { cooking = true },
                modifier = content,
            )
            else -> tabStates.SaveableStateProvider(tab) {
                when (tab) {
                    Tab.Cook -> RecipesScreen(
                        onOpenRecipe = { openRecipeId = it },
                        onOpenCredits = { showCredits = true },
                        onGoToKitchen = { tab = Tab.Kitchen },
                        modifier = content,
                    )
                    Tab.Kitchen -> PantryScreen(content)
                    Tab.Saved -> SavedScreen(onOpenRecipe = { openRecipeId = it }, onGoToCook = { tab = Tab.Cook }, modifier = content)
                }
            }
        }
    }
}

@Composable
private fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelect(tab) },
                    icon = {
                        val icon = if (tab == Tab.Saved && isSelected) R.drawable.ic_heart else tab.icon
                        Icon(painterResource(icon), contentDescription = null)
                    },
                    label = { Text(stringResource(tab.label)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}
