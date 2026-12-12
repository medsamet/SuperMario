package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArcadeDarkColorScheme = darkColorScheme(
    primary = ArcadeRed,
    onPrimary = WarmWhite,
    primaryContainer = ArcadeRedDark,
    onPrimaryContainer = WarmWhite,
    secondary = CoinGold,
    onSecondary = DeepSlate,
    secondaryContainer = CoinGoldDark,
    onSecondaryContainer = DeepSlate,
    tertiary = PipeEmerald,
    onTertiary = WarmWhite,
    tertiaryContainer = PipeEmeraldDark,
    onTertiaryContainer = WarmWhite,
    background = DeepSlate,
    onBackground = WarmWhite,
    surface = SurfaceDark,
    onSurface = WarmWhite,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = MutedSlate,
    outline = BorderPixel,
    error = LavaOrange,
    onError = WarmWhite
)

@Composable
fun PixelPlungeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArcadeDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
