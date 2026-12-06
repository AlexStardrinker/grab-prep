package com.grabprep.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.grabprep.app.ui.pantry.PantryScreen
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GrabPrepAppContent() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(title = { Text("Grab&Prep") })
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
        },
    ) { padding ->
        when (selectedTab) {
            0 -> PantryScreen(Modifier.padding(padding))
            else -> RecipesScreen(Modifier.padding(padding))
        }
    }
}
