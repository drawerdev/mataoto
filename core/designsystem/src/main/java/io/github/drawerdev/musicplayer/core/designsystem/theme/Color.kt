package io.github.drawerdev.musicplayer.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// Pure Metro Colors
val MetroBlack = Color(0xFF000000)
val MetroWhite = Color(0xFFFFFFFF)

// Accents (WP7 inspired)
val MetroTeal = Color(0xFF008080)
val MetroBlue = Color(0xFF1BA1E2)
val MetroRed = Color(0xFFE51400)
val MetroGreen = Color(0xFF339933)
val MetroOrange = Color(0xFFF09609)
val MetroMagenta = Color(0xFFFF0097)

// Text Colors
val MetroDarkGray = Color(0xFF333333)
val MetroLightGray = Color(0xFFCCCCCC)
val MetroMidGray = Color(0xFF888888)

// Semantic colors schema for CompositionLocal
data class MetroColors(
    val background: Color,
    val backgroundGradientEnd: Color? = null, // Used for Deep Teal gradient
    val surface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val tileBackground: Color,
    val isDark: Boolean
)

// 1. Deep Teal theme (Teal x Dark Gradient)
val DeepTealColors = MetroColors(
    background = Color(0xFF001515), // Very dark teal (gradient start)
    backgroundGradientEnd = MetroBlack, // Fades to pure black
    surface = Color(0xFF002222),
    primaryText = MetroWhite,
    secondaryText = MetroLightGray,
    accent = MetroTeal,
    tileBackground = MetroTeal,
    isDark = true
)

// 2. Dark Theme (Metro Standard Solid Dark)
val DarkMetroColors = MetroColors(
    background = MetroBlack,
    backgroundGradientEnd = null,
    surface = MetroBlack,
    primaryText = MetroWhite,
    secondaryText = MetroMidGray,
    accent = MetroBlue,
    tileBackground = MetroBlue,
    isDark = true
)

// 3. Light Theme (Metro Standard Solid Light)
val LightMetroColors = MetroColors(
    background = MetroWhite,
    backgroundGradientEnd = null,
    surface = MetroWhite,
    primaryText = MetroBlack,
    secondaryText = MetroDarkGray,
    accent = MetroBlue,
    tileBackground = MetroBlue,
    isDark = false
)
