package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

@Composable
fun ApexHudTheme(
    accentTheme: HudAccentTheme = HudAccentTheme.ELECTRIC_CYAN,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = accentTheme.primary,
        onPrimary = HudVoid,
        primaryContainer = accentTheme.dim,
        onPrimaryContainer = HudTextPrimary,
        secondary = HudEmerald,
        onSecondary = HudVoid,
        tertiary = HudAmber,
        onTertiary = HudVoid,
        error = HudCrimson,
        onError = HudTextPrimary,
        background = HudVoid,
        onBackground = HudTextPrimary,
        surface = HudPanel,
        onSurface = HudTextPrimary,
        surfaceVariant = HudPanelElevated,
        onSurfaceVariant = HudTextSecondary,
        outline = HudBorder,
        outlineVariant = HudBorder.copy(alpha = 0.5f),
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HudTypography,
        content = content,
    )
}
