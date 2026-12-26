package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = YemeniCrimson,
    onPrimary = PureWhite,
    primaryContainer = YemeniCrimsonContainer,
    onPrimaryContainer = YemeniCrimsonDark,
    secondary = GoldenAmber,
    onSecondary = CharcoalInk,
    secondaryContainer = GoldenAmberContainer,
    onSecondaryContainer = GoldenAmberDark,
    tertiary = CharcoalSurface,
    onTertiary = PureWhite,
    background = WarmCanvas,
    onBackground = CharcoalInk,
    surface = HomeCardSurface,
    onSurface = CharcoalInk,
    surfaceVariant = ElevatedTint,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = HomeTopBarCream,
    surfaceContainer = HomeCardSurface,
    surfaceContainerHigh = HomeCardSurface,
    surfaceContainerHighest = ElevatedTint,
    outline = SoftBorder,
    outlineVariant = SoftBorder,
    error = StatusFail,
    onError = PureWhite,
    errorContainer = StatusFailBg,
    onErrorContainer = StatusFail,
)

private val DarkColorScheme = darkColorScheme(
    primary = YemeniCrimsonLight,
    onPrimary = PureWhite,
    primaryContainer = YemeniCrimsonDark,
    onPrimaryContainer = PureWhite,
    secondary = GoldenAmberLight,
    onSecondary = CharcoalInk,
    secondaryContainer = GoldenAmberDark,
    onSecondaryContainer = PureWhite,
    tertiary = SlateMuted,
    onTertiary = PureWhite,
    background = DarkCanvas,
    onBackground = PureWhite,
    surface = DarkSurface,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = SlateMuted,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = YemeniCrimsonLight,
    onError = PureWhite,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ProductionTeamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
