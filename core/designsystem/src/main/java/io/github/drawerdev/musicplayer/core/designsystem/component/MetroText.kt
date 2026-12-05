package io.github.drawerdev.musicplayer.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme

@Composable
fun MetroPageTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MoriginalTheme.colors.primaryText,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 24.dp, vertical = 24.dp),
        style = MoriginalTheme.typography.pageTitle,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Visible // WP7 styled clipping
    )
}

@Composable
fun MetroSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MoriginalTheme.colors.primaryText
) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        style = MoriginalTheme.typography.sectionTitle,
        color = color
    )
}

@Composable
fun MetroBodyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MoriginalTheme.colors.secondaryText
) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        style = MoriginalTheme.typography.body,
        color = color
    )
}
