package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val FloussiDarkColorScheme = darkColorScheme(
    primary = LimeIncome,
    onPrimary = InkOnLime,
    primaryContainer = LimeIncomeSoft,
    onPrimaryContainer = LimeIncome,
    secondary = TealVariable,
    onSecondary = InkOnLime,
    secondaryContainer = TealVariableSoft,
    onSecondaryContainer = TealVariable,
    tertiary = AmberSavings,
    onTertiary = InkOnLime,
    tertiaryContainer = AmberSavingsSoft,
    onTertiaryContainer = AmberSavings,
    error = CoralExpense,
    onError = ObsidianBg,
    errorContainer = CoralExpenseSoft,
    onErrorContainer = CoralExpense,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceElevated,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceContainerHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceElevated,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    outline = BorderStrong,
    outlineVariant = BorderSubtle,
)

private val FloussiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FloussiTheme(
    isRtl: Boolean = false,
    content: @Composable () -> Unit,
) {
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = FloussiDarkColorScheme,
            typography = floussiTypography(isArabic = isRtl),
            shapes = FloussiShapes,
            content = content,
        )
    }
}
