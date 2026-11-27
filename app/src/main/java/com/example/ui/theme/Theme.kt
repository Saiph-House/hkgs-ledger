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

private val HkgsDarkColorScheme = darkColorScheme(
    primary = ForgeGold,
    onPrimary = OnForgeGold,
    primaryContainer = ForgeGoldContainer,
    onPrimaryContainer = ForgeGoldBright,
    secondary = SteelBlue,
    onSecondary = OnSteelBlue,
    secondaryContainer = SteelBlueContainer,
    onSecondaryContainer = ParchmentText,
    tertiary = PillarGainAccent,
    onTertiary = Color(0xFF0A2416),
    tertiaryContainer = PillarGainContainer,
    onTertiaryContainer = Color(0xFFA9E8C2),
    background = ObsidianDeep,
    onBackground = ParchmentText,
    surface = ObsidianSurface,
    onSurface = ParchmentText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = Color(0xFF332D41),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = ErrorCrimson,
    onError = Color(0xFF2B080A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFB4B4)
)

private val HkgsLightColorScheme = lightColorScheme(
    primary = LightForgeGold,
    onPrimary = Color.White,
    primaryContainer = LightForgeGoldContainer,
    onPrimaryContainer = Color(0xFF3A2302),
    secondary = Color(0xFF345B7A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E6F4),
    onSecondaryContainer = Color(0xFF102A40),
    tertiary = Color(0xFF2B7A4B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD0EEDD),
    onTertiaryContainer = Color(0xFF0B351C),
    background = LightParchmentBg,
    onBackground = LightInkPrimary,
    surface = LightParchmentSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightParchmentCard,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightParchmentSurface,
    surfaceContainer = LightParchmentCard,
    surfaceContainerHigh = Color(0xFFE3D7C2),
    surfaceContainerHighest = Color(0xFFD9CBB2),
    outline = LightOutline,
    outlineVariant = Color(0xFFDDD2BF),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

val HkgsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HkgsLedgerTheme(
    darkTheme: Boolean = true, // Rich Obsidian War-Table Chronicle aesthetic by default
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HkgsDarkColorScheme else HkgsLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = HkgsShapes,
        content = content
    )
}
