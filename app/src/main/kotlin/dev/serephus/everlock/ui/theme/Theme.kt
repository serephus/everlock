package dev.serephus.everlock.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.serephus.everlock.data.ThemeMode

private val EverforestDarkScheme = darkColorScheme(
    primary = Everforest.Green,
    onPrimary = Everforest.DarkBg0,
    primaryContainer = Everforest.DarkBg4,
    onPrimaryContainer = Everforest.DarkFg,
    secondary = Everforest.Aqua,
    onSecondary = Everforest.DarkBg0,
    secondaryContainer = Everforest.DarkBg3,
    onSecondaryContainer = Everforest.DarkFg,
    tertiary = Everforest.Purple,
    onTertiary = Everforest.DarkBg0,
    tertiaryContainer = Everforest.DarkBg4,
    onTertiaryContainer = Everforest.DarkFg,
    error = Everforest.Red,
    onError = Everforest.DarkBg0,
    errorContainer = Everforest.DarkBg3,
    onErrorContainer = Everforest.Red,
    background = Everforest.DarkBg0,
    onBackground = Everforest.DarkFg,
    surface = Everforest.DarkBg0,
    onSurface = Everforest.DarkFg,
    surfaceVariant = Everforest.DarkBg3,
    onSurfaceVariant = Everforest.DarkGrey2,
    surfaceTint = Everforest.Green,
    inverseSurface = Everforest.DarkFg,
    inverseOnSurface = Everforest.DarkBg0,
    inversePrimary = Everforest.Green,
    outline = Everforest.DarkGrey0,
    outlineVariant = Everforest.DarkBg4,
    scrim = Everforest.DarkBg0,
    surfaceBright = Everforest.DarkBg3,
    surfaceDim = Everforest.DarkBg0,
    surfaceContainerLowest = Everforest.DarkBg0,
    surfaceContainerLow = Everforest.DarkBg1,
    surfaceContainer = Everforest.DarkBg2,
    surfaceContainerHigh = Everforest.DarkBg3,
    surfaceContainerHighest = Everforest.DarkBg4,
)

private val EverforestLightScheme = lightColorScheme(
    primary = Everforest.LightGreen,
    onPrimary = Everforest.LightBg0,
    primaryContainer = Everforest.LightBg3,
    onPrimaryContainer = Everforest.LightFg,
    secondary = Everforest.LightAqua,
    onSecondary = Everforest.LightBg0,
    secondaryContainer = Everforest.LightBg2,
    onSecondaryContainer = Everforest.LightFg,
    tertiary = Everforest.LightPurple,
    onTertiary = Everforest.LightBg0,
    tertiaryContainer = Everforest.LightBg3,
    onTertiaryContainer = Everforest.LightFg,
    error = Everforest.LightRed,
    onError = Everforest.LightBg0,
    errorContainer = Everforest.LightBg2,
    onErrorContainer = Everforest.LightRed,
    background = Everforest.LightBg0,
    onBackground = Everforest.LightFg,
    surface = Everforest.LightBg0,
    onSurface = Everforest.LightFg,
    surfaceVariant = Everforest.LightBg2,
    onSurfaceVariant = Everforest.LightGrey2,
    surfaceTint = Everforest.LightGreen,
    inverseSurface = Everforest.LightFg,
    inverseOnSurface = Everforest.LightBg0,
    inversePrimary = Everforest.LightGreen,
    outline = Everforest.LightGrey0,
    outlineVariant = Everforest.LightBg3,
    scrim = Everforest.LightFg,
    surfaceBright = Everforest.LightBg0,
    surfaceDim = Everforest.LightBg3,
    surfaceContainerLowest = Everforest.LightBg0,
    surfaceContainerLow = Everforest.LightBg1,
    surfaceContainer = Everforest.LightBg2,
    surfaceContainerHigh = Everforest.LightBg3,
    surfaceContainerHighest = Everforest.LightBg4,
)

private val EverlockShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun EverlockTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

    val colorScheme = if (darkTheme) EverforestDarkScheme else EverforestLightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EverlockTypography,
        shapes = EverlockShapes,
        content = content,
    )
}
