package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ExtendedColors(
    val border: Color,
    val skeleton: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val tealTint: Color,
    val tealText: Color,
    val amber: Color,
    val amberDark: Color,
    val amberTint: Color,
    val success: Color,
    val successTint: Color,
    val warning: Color,
    val error: Color,
    val errorTint: Color,
    val info: Color,
    val infoTint: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = ExtendedColors(
    border = LightBorder,
    skeleton = LightSkeleton,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textDisabled = LightTextDisabled,
    tealTint = TealTint,
    tealText = TealDark,
    amber = AmberAccent,
    amberDark = AmberDark,
    amberTint = AmberTint,
    success = SemanticSuccess,
    successTint = SemanticSuccessTint,
    warning = SemanticWarning,
    error = SemanticError,
    errorTint = SemanticErrorTint,
    info = SemanticInfo,
    infoTint = SemanticInfoTint,
    isDark = false,
)

private val DarkExtendedColors = ExtendedColors(
    border = DarkBorder,
    skeleton = DarkSkeleton,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textDisabled = DarkTextDisabled,
    tealTint = TealTintDark,
    tealText = TealLight,
    amber = AmberAccent,
    amberDark = AmberAccent,
    amberTint = AmberTintDark,
    success = SemanticSuccess,
    successTint = SemanticSuccessTintDark,
    warning = SemanticWarning,
    error = SemanticError,
    errorTint = SemanticErrorTintDark,
    info = SemanticInfo,
    infoTint = SemanticInfoTintDark,
    isDark = true,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealTint,
    onPrimaryContainer = TealDark,
    secondary = AmberAccent,
    onSecondary = LightTextPrimary,
    secondaryContainer = AmberTint,
    onSecondaryContainer = AmberDark,
    tertiary = SemanticInfo,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorTint,
    onErrorContainer = SemanticError,
)

private val DarkColors = darkColorScheme(
    primary = TealLight,
    onPrimary = DarkBackground,
    primaryContainer = TealTintDark,
    onPrimaryContainer = TealLight,
    secondary = AmberAccent,
    onSecondary = DarkBackground,
    secondaryContainer = AmberTintDark,
    onSecondaryContainer = AmberAccent,
    tertiary = SemanticInfo,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorTintDark,
    onErrorContainer = Color(0xFFFCA5A5),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(Radii.button),
    medium = RoundedCornerShape(Radii.card),
    large = RoundedCornerShape(Radii.card),
    extraLarge = RoundedCornerShape(Radii.pill),
)

object AppTheme {
    val colors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}

@Composable
fun SehatSaathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useDevanagari: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyFor(useDevanagari),
            shapes = AppShapes,
            content = content,
        )
    }
}
