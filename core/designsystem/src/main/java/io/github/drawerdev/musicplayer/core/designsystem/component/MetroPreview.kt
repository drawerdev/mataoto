package io.github.drawerdev.musicplayer.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroThemeType
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme

@Composable
fun MetroUITestScreen() {
    MetroBackground {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(32.dp))
            MetroPageTitle(text = "moriginal app")
            MetroSectionTitle(text = "recent plays")
            MetroBodyText(text = "Swipe to see all your favorite tracks.")
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetroTile(
                    onClick = { },
                    modifier = Modifier.size(150.dp)
                ) {
                    Text("Now Playing", color = MoriginalTheme.colors.primaryText)
                }
                
                MetroTile(
                    onClick = { },
                    modifier = Modifier.size(150.dp)
                ) {
                    Text("Library", color = MoriginalTheme.colors.primaryText)
                }
            }
        }
    }
}

// Android Studio Previews below:

@Preview(showBackground = true, name = "1. Deep Teal theme")
@Composable
fun MetroPreviewDeepTeal() {
    MoriginalTheme(themeType = MetroThemeType.DEEP_TEAL) {
        MetroUITestScreen()
    }
}

@Preview(showBackground = true, name = "2. Dark Theme")
@Composable
fun MetroPreviewDark() {
    MoriginalTheme(themeType = MetroThemeType.DARK) {
        MetroUITestScreen()
    }
}

@Preview(showBackground = true, name = "3. Light Theme")
@Composable
fun MetroPreviewLight() {
    MoriginalTheme(themeType = MetroThemeType.LIGHT) {
        MetroUITestScreen()
    }
}
