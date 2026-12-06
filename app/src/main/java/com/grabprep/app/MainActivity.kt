package com.grabprep.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.grabprep.app.ui.credits.CreditsScreen
import com.grabprep.app.ui.pantry.PantryScreen
import com.grabprep.app.ui.recipe.RecipeDetailScreen
import com.grabprep.app.ui.recipes.RecipesScreen
import com.grabprep.app.ui.theme.GrabPrepTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GrabPrepTheme {
                GrabPrepAppContent()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Picks up purchases made or cleared while the app was in the background, and refunds.
        (application as GrabPrepApp).billing.refresh()
    }
}

private val TABS = listOf("My kitchen", "Recipes")

/** Recipe page and credits open over the tabs; kept as plain state since the app has only two such screens. */
private const val NO_RECIPE = ""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GrabPrepAppContent() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var openRecipeId by rememberSaveable { mutableStateOf(NO_RECIPE) }
    var showCredits by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showCredits || openRecipeId != NO_RECIPE) {
        if (showCredits) showCredits = false else openRecipeId = NO_RECIPE
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Grab&Prep") },
                    navigationIcon = {
                        if (showCredits || openRecipeId != NO_RECIPE) {
                            TextButton(onClick = {
                                if (showCredits) showCredits = false else openRecipeId = NO_RECIPE
                            }) { Text("Back") }
                        }
                    },
                    actions = {
                        if (!showCredits) {
                            TextButton(onClick = { showCredits = true }) { Text("Credits") }
                        }
                    },
                )
                if (!showCredits && openRecipeId == NO_RECIPE) {
                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        TABS.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        val content = Modifier.padding(padding)
        when {
            showCredits -> CreditsScreen(content)
            openRecipeId != NO_RECIPE -> RecipeDetailScreen(openRecipeId, content)
            selectedTab == 0 -> PantryScreen(content)
            else -> RecipesScreen(onOpenRecipe = { openRecipeId = it }, modifier = content)
        }
    }
}
