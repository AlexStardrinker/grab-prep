package com.grabprep.app.ui.saved

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.grabprep.app.R
import com.grabprep.app.ui.components.EmptyState
import com.grabprep.app.ui.components.ScreenTitle

/** Saved recipes. Hearts on the recipe page come in a later step; until then this explains what's coming. */
@Composable
fun SavedScreen(onGoToCook: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        ScreenTitle("Saved")
        EmptyState(
            icon = R.drawable.ic_heart_outline,
            title = "Keep the recipes you love",
            body = "Saving recipes arrives in the next update. Then a tap on the heart on any recipe keeps it here, on your phone.",
            actionLabel = "Find something to cook",
            onAction = onGoToCook,
        )
    }
}
