package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val FrameCraftDarkColorScheme = darkColorScheme(
    primary = AmberAccent,
    onPrimary = CharcoalBg,
    primaryContainer = AmberAccentContainer,
    onPrimaryContainer = AmberAccentLight,
    secondary = IvoryText,
    onSecondary = CharcoalBg,
    secondaryContainer = CharcoalSurfaceHigh,
    onSecondaryContainer = IvoryText,
    tertiary = LevelGreen,
    onTertiary = CharcoalBg,
    background = CharcoalBg,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = CharcoalSurfaceHigh,
    onSurfaceVariant = MutedText,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = CharcoalBg,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalSurfaceHigh,
    surfaceContainerHighest = CharcoalSurfaceHighest,
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutlineSubtle,
    error = AlertRed,
    onError = PureBlack
)

val FrameCraftShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FrameCraftTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = false
                insetsController.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = FrameCraftDarkColorScheme,
        typography = Typography,
        shapes = FrameCraftShapes,
        content = content
    )
}
