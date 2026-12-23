package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SaagaGreen,
    onPrimary = Color.White,
    primaryContainer = SaagaGreenContainer,
    onPrimaryContainer = OnSaagaGreenContainer,
    secondary = HaladiTurmeric,
    onSecondary = Color.White,
    secondaryContainer = HaladiContainer,
    onSecondaryContainer = OnHaladiContainer,
    tertiary = TerracottaClay,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = RiceCream,
    onBackground = InkEspresso,
    surface = RiceCream,
    onSurface = InkEspresso,
    surfaceVariant = ToastedSand,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = SurfaceCardLight,
    surfaceContainerLow = Color(0xFFFAF4EB),
    surfaceContainer = ToastedSand,
    surfaceContainerHigh = SandVariant,
    surfaceContainerHighest = Color(0xFFDFD2BC),
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle,
    error = TerracottaClay,
    onError = Color.White,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSaagaPrimary,
    onPrimary = DarkOnSaagaPrimary,
    primaryContainer = DarkSaagaContainer,
    onPrimaryContainer = DarkOnSaagaContainer,
    secondary = DarkHaladiSecondary,
    onSecondary = DarkOnHaladiSecondary,
    secondaryContainer = DarkHaladiContainer,
    onSecondaryContainer = DarkOnHaladiContainer,
    tertiary = DarkTerracottaTertiary,
    onTertiary = Color(0xFF3E0F08),
    tertiaryContainer = DarkTerracottaContainer,
    onTertiaryContainer = DarkOnTerracottaContainer,
    background = DarkBackground,
    onBackground = DarkInkCream,
    surface = DarkBackground,
    onSurface = DarkInkCream,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = Color(0xFF12100D),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceHigh,
    surfaceContainerHigh = DarkSurfaceHighest,
    surfaceContainerHighest = Color(0xFF42392F),
    outline = DarkOutline,
    outlineVariant = Color(0xFF383129),
    error = DarkTerracottaTertiary,
    onError = Color(0xFF3E0F08),
    errorContainer = DarkTerracottaContainer,
    onErrorContainer = DarkOnTerracottaContainer
)

val OdiBiteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OdiBiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = OdiBiteTypography,
        shapes = OdiBiteShapes,
        content = content
    )
}
