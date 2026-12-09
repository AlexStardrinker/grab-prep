package com.grabprep.app.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.grabprep.matching.FoodGroup

/**
 * The Grab&Prep palette: food colours on a clean page.
 * Tomato = actions, saffron = highlights, basil = "you have it", aubergine = ink, charcoal = cook mode,
 * eggshell = soft panels. Tomato and basil are deepened a little where they carry small text,
 * so text on them meets WCAG AA contrast (4.5:1).
 */
object Palette {
    val Tomato = Color(0xFFE2442F)
    val TomatoDeep = Color(0xFFC8361F)
    val Saffron = Color(0xFFF2B233)
    val Basil = Color(0xFF2F8A57)
    val BasilDeep = Color(0xFF226B42)
    val Aubergine = Color(0xFF2A1D2E)
    val Charcoal = Color(0xFF121212)
    val Eggshell = Color(0xFFF7EFE0)
}

internal val LightColors = lightColorScheme(
    primary = Palette.TomatoDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE2DC),
    onPrimaryContainer = Color(0xFF5C1408),
    secondary = Palette.Aubergine,
    onSecondary = Color.White,
    secondaryContainer = Palette.Aubergine,
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF7A5300),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFCEBC4),
    onTertiaryContainer = Color(0xFF3F2B00),
    background = Color.White,
    onBackground = Palette.Aubergine,
    surface = Color.White,
    onSurface = Palette.Aubergine,
    surfaceVariant = Palette.Eggshell,
    onSurfaceVariant = Color(0xFF65575D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDF9F3),
    surfaceContainer = Color(0xFFFBF5EC),
    surfaceContainerHigh = Palette.Eggshell,
    surfaceContainerHighest = Color(0xFFF1E6D3),
    outline = Color(0xFF8C7E84),
    outlineVariant = Color(0xFFEADFD2),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

/** Colours Material's scheme has no slot for. */
@Immutable
data class ExtraColors(
    /** "You have it": text and dots. */
    val have: Color,
    val haveContainer: Color,
    val onHaveContainer: Color,
    /** Saffron highlight panels ("buy one thing", the timer). */
    val highlight: Color,
    val onHighlight: Color,
    /** The eggshell panel behind summaries and hints. */
    val panel: Color,
    val onPanel: Color,
    /** The middle of a recipe plate. */
    val plateCentre: Color,
)

internal val LightExtraColors = ExtraColors(
    have = Palette.BasilDeep,
    haveContainer = Color(0xFFD7EFDF),
    onHaveContainer = Color(0xFF0F3A22),
    highlight = Palette.Saffron,
    onHighlight = Palette.Aubergine,
    panel = Palette.Eggshell,
    onPanel = Palette.Aubergine,
    plateCentre = Color(0xFFFFFBF4),
)

val LocalExtraColors = staticCompositionLocalOf { LightExtraColors }

/** Plate colours per food group, . */
fun FoodGroup.plateColor(): Color = when (this) {
    FoodGroup.GREENS -> Color(0xFF3E9B62)
    FoodGroup.VEGETABLES -> Color(0xFF93CFA1)
    FoodGroup.FRUIT -> Color(0xFFF29A5C)
    FoodGroup.DAIRY -> Color(0xFFF5E2B0)
    FoodGroup.EGGS -> Palette.Saffron
    FoodGroup.MEAT -> Color(0xFFB4472F)
    FoodGroup.FISH -> Color(0xFF6FA8C7)
    FoodGroup.GRAINS -> Color(0xFFE6C47E)
    FoodGroup.BEANS_NUTS -> Color(0xFFA97C52)
    FoodGroup.SPICES -> Color(0xFFD9822B)
    FoodGroup.SAUCES -> Palette.Tomato
    FoodGroup.SWEET -> Color(0xFFE88FB0)
    FoodGroup.DRINKS -> Color(0xFF8E6BB0)
    FoodGroup.BASICS -> Color(0xFFD8CFC4)
}
