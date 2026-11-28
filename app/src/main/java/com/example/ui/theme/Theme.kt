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

private fun lightSchemeFor(themeKey: String) = when (themeKey) {
    "NILE_GOLD" -> lightColorScheme(
        primary = Color(0xFFB45309),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = ModEmerald,
        onSecondary = Color.White,
        secondaryContainer = ModSurfaceVariantLight,
        onSecondaryContainer = ModObsidian,
        tertiary = ModEmeraldBright,
        onTertiary = Color.White,
        background = ModPureWhite,
        onBackground = ModObsidian,
        surface = ModPureWhite,
        onSurface = ModObsidian,
        surfaceVariant = Color(0xFFFAF7F0),
        onSurfaceVariant = ModInkMuted,
        outline = ModOutlineLight,
        error = ModCrimson,
        onError = Color.White
    )
    "OBSIDIAN_VIP" -> lightColorScheme(
        primary = ModObsidian,
        onPrimary = Color.White,
        primaryContainer = ModEmeraldSoft,
        onPrimaryContainer = ModObsidian,
        secondary = ModEmerald,
        onSecondary = Color.White,
        secondaryContainer = ModSurfaceVariantLight,
        onSecondaryContainer = ModObsidian,
        tertiary = ModNileGold,
        onTertiary = Color.White,
        background = ModPureWhite,
        onBackground = ModObsidian,
        surface = ModPureWhite,
        onSurface = ModObsidian,
        surfaceVariant = Color(0xFFF1F4F2),
        onSurfaceVariant = ModInkMuted,
        outline = ModOutlineLight,
        error = ModCrimson,
        onError = Color.White
    )
    "SAVANNA_MINT" -> lightColorScheme(
        primary = Color(0xFF047857),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFA7F3D0),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = ModObsidian,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE6F4EE),
        onSecondaryContainer = ModObsidian,
        tertiary = ModNileGold,
        onTertiary = Color.White,
        background = ModPureWhite,
        onBackground = ModObsidian,
        surface = ModPureWhite,
        onSurface = ModObsidian,
        surfaceVariant = Color(0xFFECFDF5),
        onSurfaceVariant = ModInkMuted,
        outline = ModOutlineLight,
        error = ModCrimson,
        onError = Color.White
    )
    else -> lightColorScheme(
        primary = ModEmerald,
        onPrimary = Color.White,
        primaryContainer = ModEmeraldSoft,
        onPrimaryContainer = ModEmeraldDeep,
        secondary = ModObsidian,
        onSecondary = Color.White,
        secondaryContainer = ModSurfaceVariantLight,
        onSecondaryContainer = ModObsidian,
        tertiary = ModNileGold,
        onTertiary = Color.White,
        background = ModPureWhite,
        onBackground = ModObsidian,
        surface = ModPureWhite,
        onSurface = ModObsidian,
        surfaceVariant = ModSurfaceLight,
        onSurfaceVariant = ModInkMuted,
        outline = ModOutlineLight,
        error = ModCrimson,
        onError = Color.White
    )
}

private fun darkSchemeFor(themeKey: String) = when (themeKey) {
    "NILE_GOLD" -> darkColorScheme(
        primary = Color(0xFFF59E0B),
        onPrimary = ModObsidian,
        primaryContainer = Color(0xFF78350F),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = ModEmeraldBright,
        onSecondary = ModObsidian,
        secondaryContainer = ModSlateDark,
        onSecondaryContainer = ModPureWhite,
        tertiary = ModEmeraldSoft,
        onTertiary = ModObsidian,
        background = ModObsidian,
        onBackground = ModPureWhite,
        surface = ModCharcoal,
        onSurface = ModPureWhite,
        surfaceVariant = ModSlateDark,
        onSurfaceVariant = ModInkLightMuted,
        outline = Color(0xFF3A3528),
        error = Color(0xFFF87171),
        onError = ModObsidian
    )
    else -> darkColorScheme(
        primary = ModEmeraldBright,
        onPrimary = ModObsidian,
        primaryContainer = ModEmeraldDeep,
        onPrimaryContainer = ModEmeraldSoft,
        secondary = ModEmeraldSoft,
        onSecondary = ModObsidian,
        secondaryContainer = ModSlateDark,
        onSecondaryContainer = ModPureWhite,
        tertiary = ModNileGold,
        onTertiary = ModObsidian,
        background = ModObsidian,
        onBackground = ModPureWhite,
        surface = ModCharcoal,
        onSurface = ModPureWhite,
        surfaceVariant = ModSlateDark,
        onSurfaceVariant = ModInkLightMuted,
        outline = Color(0xFF2D3B34),
        error = Color(0xFFF87171),
        onError = ModObsidian
    )
}

val ModShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun ModTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeKey: String = "EMERALD_CLASSIC",
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkSchemeFor(themeKey) else lightSchemeFor(themeKey)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ModTypography,
        shapes = ModShapes,
        content = content
    )
}
