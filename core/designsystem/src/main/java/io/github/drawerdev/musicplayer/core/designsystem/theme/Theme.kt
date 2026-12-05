package io.github.drawerdev.musicplayer.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration

// Enum defining the user's selected base theme
enum class MetroThemeType {
    DEEP_TEAL, DARK, LIGHT, SYSTEM_DEFAULT
}

// CompositionLocals initialization
val LocalMetroColors = staticCompositionLocalOf { DeepTealColors }
val LocalMetroTypography = staticCompositionLocalOf { defaultMetroTypography }

/** 幅の狭い画面か（短い辺が 340dp 未満。320×480 の VFD 200 など）。向きでは変わらない（T-0007） */
val LocalCompactScreen = staticCompositionLocalOf { false }

/** 狭い画面とみなす短い辺の幅（dp）。これ以上の端末の見た目は変えない */
const val COMPACT_SCREEN_MAX_DP = 340

// Object interface to access the current theme values easily
object MoriginalTheme {
    val colors: MetroColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMetroColors.current

    val typography: MetroTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalMetroTypography.current

    /** 幅の狭い画面か。[LocalCompactScreen] を参照 */
    val isCompact: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalCompactScreen.current
}

// Custom Theme Composable that completely replaces MaterialTheme functionality
@Composable
fun MoriginalTheme(
    themeType: MetroThemeType = MetroThemeType.SYSTEM_DEFAULT,
    accentColorOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    
    // Determine the base theme
    val baseColors = when (themeType) {
        MetroThemeType.DEEP_TEAL -> DeepTealColors
        MetroThemeType.DARK -> DarkMetroColors
        MetroThemeType.LIGHT -> LightMetroColors
        MetroThemeType.SYSTEM_DEFAULT -> if (isSystemDark) DarkMetroColors else LightMetroColors
    }
    
    // Apply user's custom accent color if any
    val finalColors = if (accentColorOverride != null) {
        baseColors.copy(accent = accentColorOverride, tileBackground = accentColorOverride)
    } else {
        baseColors
    }

    // 画面側の Text は fontFamily を個別指定していないものが多く、
    // そのままではシステム標準フォントで描画されていた。
    // 既定の TextStyle に Open Sans を流し込み、アプリ全体の字面を統一する。
    val baseTextStyle = LocalTextStyle.current.copy(fontFamily = OpenSansFontFamily)

    // 幅の狭い画面では、余白と大きな見出しを一段小さくする（T-0007）
    val compact = LocalConfiguration.current.smallestScreenWidthDp < COMPACT_SCREEN_MAX_DP

    CompositionLocalProvider(
        LocalMetroColors provides finalColors,
        LocalMetroTypography provides if (compact) compactMetroTypography else defaultMetroTypography,
        LocalCompactScreen provides compact,
        LocalTextStyle provides baseTextStyle
    ) {
        content()
    }
}
