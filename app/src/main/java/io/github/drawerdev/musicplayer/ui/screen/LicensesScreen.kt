package io.github.drawerdev.musicplayer.ui.screen

import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.drawerdev.musicplayer.R
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.ui.LocalStrings

/** 同梱しているフォント・ライブラリと、そのライセンス。依存を足したらここにも足す。 */
private data class LicensedComponent(val name: String, val owner: String, val license: String, @param:RawRes val text: Int)

private const val APACHE_2_0 = "Apache License 2.0"

private val components = listOf(
    LicensedComponent("Open Sans", "The Open Sans Project Authors", "SIL Open Font License 1.1", R.raw.license_ofl),
    LicensedComponent("AndroidX (Core, Activity, Lifecycle, Navigation, DataStore)", "The Android Open Source Project", APACHE_2_0, R.raw.license_apache_2_0),
    LicensedComponent("Jetpack Compose (UI, Material 3, Material Icons)", "The Android Open Source Project", APACHE_2_0, R.raw.license_apache_2_0),
    LicensedComponent("AndroidX Media3 (ExoPlayer, Session)", "The Android Open Source Project", APACHE_2_0, R.raw.license_apache_2_0),
    LicensedComponent("Kotlin Standard Library, kotlinx.coroutines", "JetBrains s.r.o. and Kotlin Programming Language contributors", APACHE_2_0, R.raw.license_apache_2_0),
    LicensedComponent("Coil", "Coil Contributors", APACHE_2_0, R.raw.license_apache_2_0),
    LicensedComponent("OkHttp, Okio (used by Coil)", "Square, Inc.", APACHE_2_0, R.raw.license_apache_2_0),
)

/** 設定の「ライセンス」から開く画面。名前・権利者・ライセンス名を並べ、押すと全文を出す。 */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val strings = LocalStrings.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(deepTealGlow())
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = MetroSpacing.pageMargin, end = MetroSpacing.pageMargin, bottom = 32.dp)
    ) {
        item {
            DetailHeader(strings.licenses, onBack)
            Text(
                text = strings.licensesDesc,
                color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                style = MoriginalTheme.typography.itemSubtitle,
                modifier = Modifier.padding(bottom = MetroSpacing.headingGap)
            )
        }
        items(components) { component -> LicenseRow(component) }
    }
}

@Composable
private fun LicenseRow(component: LicensedComponent) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val fullText by remember(expanded) {
        mutableStateOf(
            if (expanded) context.resources.openRawResource(component.text).bufferedReader().use { it.readText() } else ""
        )
    }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = MetroSpacing.rowPadding)) {
        Text(text = component.name, color = Color.White, style = MoriginalTheme.typography.itemTitle)
        Text(text = component.owner, color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha), style = MoriginalTheme.typography.itemSubtitle, modifier = Modifier.padding(top = MetroSpacing.lineGap))
        Text(
            text = "${component.license} — ${if (expanded) strings.hideLicenseText else strings.showLicenseText}",
            color = MoriginalTheme.colors.accent,
            fontSize = 13.sp,
            modifier = Modifier
                .clickable { expanded = !expanded }
                .padding(vertical = 6.dp)
        )
        if (expanded) {
            Text(
                text = fullText,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
