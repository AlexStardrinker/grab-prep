package com.grabprep.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val GrabPrepShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * The app's own colours in light and dark mode. Wallpaper-based (dynamic) colour is off on
 * purpose: the food colours are the app's look.
 */
@Composable
fun GrabPrepTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalExtraColors provides if (darkTheme) DarkExtraColors else LightExtraColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = GrabPrepTypography,
            shapes = GrabPrepShapes,
            content = content,
        )
    }
}

/** Shorthand: `GrabPrepTheme.extra.have`. */
object GrabPrepTheme {
    val extra: ExtraColors
        @Composable @ReadOnlyComposable
        get() = LocalExtraColors.current
}
