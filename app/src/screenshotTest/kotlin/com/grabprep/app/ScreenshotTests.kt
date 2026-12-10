package com.grabprep.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.grabprep.app.ui.art.DishPicturePreview
import com.grabprep.app.ui.credits.CreditsPreview
import com.grabprep.app.ui.pantry.PantryContentPreview
import com.grabprep.app.ui.privacy.PolicyPreview
import com.grabprep.app.ui.recipe.RecipeDetailPreview
import com.grabprep.app.ui.recipes.RecipesContentPreview

// Reference images live in app/src/screenshotTestDebug/reference. After a change you meant to make to
// how a screen looks, update them with: gradlew updateDebugScreenshotTest

@PreviewTest @Preview(showBackground = true) @Composable fun CookTonight() = RecipesContentPreview()
@PreviewTest @Preview(showBackground = true) @Composable fun CookTonightLongCategory() = RecipesContentPreview(com.grabprep.app.ui.recipes.MealChip.Basics)
@PreviewTest @Preview(showBackground = true) @Composable fun MyKitchen() = PantryContentPreview()
@PreviewTest @Preview(showBackground = true) @Composable fun RecipePage() = RecipeDetailPreview()
@PreviewTest @Preview(showBackground = true) @Composable fun Credits() = CreditsPreview()
@PreviewTest @Preview(showBackground = true) @Composable fun PrivacyPolicy() = PolicyPreview()
@PreviewTest @Preview(showBackground = true) @Composable fun DishArt() = DishPicturePreview()
