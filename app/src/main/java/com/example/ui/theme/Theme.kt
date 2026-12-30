package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PulseWaveDarkColorScheme = darkColorScheme(
    primary = SpotifyEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = SpotifyEmeraldDark,
    onPrimaryContainer = SpotifyEmeraldSoft,
    secondary = SaffronGold,
    onSecondary = ObsidianBg,
    secondaryContainer = SaffronGoldDark,
    onSecondaryContainer = SaffronGold,
    tertiary = MintOffline,
    onTertiary = ObsidianBg,
    tertiaryContainer = MintOfflineDark,
    onTertiaryContainer = MintOffline,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = SubtleOutline,
    outlineVariant = SubtleOutline,
    error = DangerCrimson,
    onError = IvoryText,
    errorContainer = DangerCrimsonDark,
    onErrorContainer = DangerCrimson,
)

private val PulseWaveShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PulseWaveTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PulseWaveDarkColorScheme,
        typography = Typography,
        shapes = PulseWaveShapes,
        content = content,
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    PulseWaveTheme(content = content)
}
