package io.github.drawerdev.musicplayer.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme

// Custom Modifier for WP7 Tilt effect
fun Modifier.metroTilt(
    interactionSource: MutableInteractionSource
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    
    // Scale down slightly when pressed, return to normal when released
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "MetroTiltScale"
    )
    
    this.scale(scale)
}

@Composable
fun MetroTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MoriginalTheme.colors.tileBackground,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    
    Box(
        modifier = modifier
            .metroTilt(interactionSource)
            // indication = null completely disables the Android standard Ripple
            .clickable(
                interactionSource = interactionSource,
                indication = null, 
                onClick = onClick
            )
            .background(backgroundColor)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}
