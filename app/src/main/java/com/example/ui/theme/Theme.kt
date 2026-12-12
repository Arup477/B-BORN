package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BBornoDarkColorScheme = darkColorScheme(
    primary = CoralTerracotta,
    onPrimary = OnCoralTerracotta,
    primaryContainer = DarkCrimsonContainer,
    onPrimaryContainer = SoftTerracotta,
    secondary = GoldenAlpona,
    onSecondary = OnGoldenAlpona,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = SaffronAmber,
    tertiary = SoftTeal,
    onTertiary = OnSoftTeal,
    background = KajolNight,
    onBackground = IvoryInk,
    surface = KajolSurface,
    onSurface = IvoryInk,
    surfaceVariant = KajolCard,
    onSurfaceVariant = MutedIvory,
    outline = SubtleBorderDark,
)

private val BBornoLightColorScheme = lightColorScheme(
    primary = SindoorCrimson,
    onPrimary = ShantiniketanIvory,
    primaryContainer = SoftTerracotta,
    onPrimaryContainer = OnSoftTerracotta,
    secondary = AntiqueGold,
    onSecondary = ShantiniketanIvory,
    secondaryContainer = SaffronAmber,
    onSecondaryContainer = OnSaffronAmber,
    tertiary = HooghlyTeal,
    onTertiary = ShantiniketanIvory,
    tertiaryContainer = SoftTeal,
    onTertiaryContainer = OnSoftTeal,
    background = ShantiniketanIvory,
    onBackground = CharcoalInk,
    surface = ParchmentSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmCardSurface,
    onSurfaceVariant = MutedInk,
    outline = SubtleBorderLight,
)

val BBornoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun BBornoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BBornoDarkColorScheme else BBornoLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BBornoTypography,
        shapes = BBornoShapes,
        content = content,
    )
}
