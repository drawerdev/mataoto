package io.github.drawerdev.musicplayer.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme

@Composable
fun MetroBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MoriginalTheme.colors
    
    // Deep Teal theme uses a dark gradient. Metro standard themes use solid colors.
    val backgroundModifier = if (colors.backgroundGradientEnd != null) {
        Modifier.background(
            brush = Brush.verticalGradient(
                colors = listOf(colors.background, colors.backgroundGradientEnd)
            )
        )
    } else {
        Modifier.background(color = colors.background)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backgroundModifier),
        content = content
    )
}
