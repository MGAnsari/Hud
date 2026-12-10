package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Precision Cockpit HUD Palette (High Contrast for Day/Night Automotive Glass)
val HudVoid = Color(0xFF06090F)
val HudPanel = Color(0xFF0E1522)
val HudPanelElevated = Color(0xFF152033)
val HudBorder = Color(0xFF23324D)

val HudCyan = Color(0xFF00E5FF)
val HudCyanDim = Color(0xFF007A99)
val HudCyanGlow = Color(0x3300E5FF)

val HudEmerald = Color(0xFF00E676)
val HudEmeraldDim = Color(0x2600E676)

val HudAmber = Color(0xFFFFB300)
val HudAmberDim = Color(0x26FFB300)

val HudCrimson = Color(0xFFFF3D57)
val HudCrimsonDim = Color(0x2EFF3D57)

val HudTextPrimary = Color(0xFFF1F6FC)
val HudTextSecondary = Color(0xFF8FA6C4)
val HudTextMuted = Color(0xFF566B87)

enum class HudAccentTheme(
    val label: String,
    val primary: Color,
    val dim: Color,
    val glow: Color,
) {
    ELECTRIC_CYAN("Electric Cyan", HudCyan, HudCyanDim, HudCyanGlow),
    EMERALD_SPORT("Emerald Sport", Color(0xFF00E676), Color(0xFF008744), Color(0x3300E676)),
    AMBER_GT("Amber GT", Color(0xFFFFB300), Color(0xFF996B00), Color(0x33FFB300)),
    CRIMSON_TRACK("Crimson Track", Color(0xFFFF4D6D), Color(0xFF992439), Color(0x33FF4D6D)),
}
