package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val strings = LocalStrings.current
    val isEnabled by viewModel.isEqEnabled.collectAsState()
    val currentPreset by viewModel.eqPreset.collectAsState()
    val bandCount by viewModel.eqBandCount.collectAsState()
    val centerFreqs by viewModel.eqCenterFreqs.collectAsState()
    val customBandLevels by viewModel.eqCustomBandLevels.collectAsState()

    var isDropdownExpanded by remember { mutableStateOf(false) }

    // プリセット名の取得（仮定としてハードコード。本来はAudioEffectManagerから取得したいが、UI側でも管理可能）
    val presets = listOf("Normal", "Classical", "Dance", "Flat", "Folk", "Heavy Metal", "Hip Hop", "Jazz", "Pop", "Rock")
    val selectedPresetName = when {
        currentPreset == -1 -> strings.presetCustom
        currentPreset in presets.indices -> presets[currentPreset]
        else -> "Unknown"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepTealGlow())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = MetroSpacing.pageMargin, end = MetroSpacing.pageMargin, bottom = MetroSpacing.pageMargin)
        ) {
            DetailHeader(strings.equalizer, onBack)
            Spacer(modifier = Modifier.height(MetroSpacing.headingGap))

            // ON/OFF Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.enableEqualizer,
                    color = Color.White,
                    style = MoriginalTheme.typography.itemTitle
                )
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { viewModel.saveEqEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MoriginalTheme.colors.accent,
                        uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                        uncheckedTrackColor = Color.White.copy(alpha = 0.15f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Preset Dropdown
            Text(
                text = strings.preset,
                color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                style = MoriginalTheme.typography.itemSubtitle
            )
            Box(modifier = Modifier.padding(vertical = 8.dp)) {
                Surface(
                    onClick = { isDropdownExpanded = true },
                    color = Color.White.copy(alpha = 0.08f),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = selectedPresetName,
                        color = MoriginalTheme.colors.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        style = MoriginalTheme.typography.itemTitle
                    )
                }
                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false },
                    modifier = Modifier.background(Color(0xFF222222))
                ) {
                    presets.forEachIndexed { index, name ->
                        DropdownMenuItem(
                            text = { Text(name, color = if (currentPreset == index) MoriginalTheme.colors.accent else Color.White) },
                            onClick = {
                                viewModel.saveEqPreset(index)
                                isDropdownExpanded = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(strings.presetCustom, color = if (currentPreset == -1) MoriginalTheme.colors.accent else Color.White) },
                        onClick = {
                            viewModel.saveEqPreset(-1)
                            isDropdownExpanded = false
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // bands ヘッダー + リセット
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.bands,
                    color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                    style = MoriginalTheme.typography.itemSubtitle
                )
                Text(
                    text = strings.reset,
                    color = MoriginalTheme.colors.accent,
                    style = MoriginalTheme.typography.itemSubtitle,
                    modifier = Modifier
                        .clickable { viewModel.resetEqualizer() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Vertical Sliders for Bands
            if (bandCount > 0) {
                // ラベル行の高さ。スライダーの長さはこの分を差し引いて画面の高さいっぱいに伸ばす。
                val labelHeight = 28.dp

                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalAlignment = Alignment.Top
                ) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxHeight().weight(1f)
                    ) {
                        val trackLength = (maxHeight - labelHeight).coerceAtLeast(120.dp)

                        // 目盛（dB）: +15 / +7 / 0 / -7 / -15
                        Row(modifier = Modifier.fillMaxWidth().height(trackLength)) {
                            Column(
                                modifier = Modifier.width(28.dp).fillMaxHeight(),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf("+15", "+7", "0", "-7", "-15").forEach { label ->
                                    Text(
                                        text = label,
                                        color = Color.White.copy(alpha = if (label == "0") 0.5f else 0.3f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.W300
                                    )
                                }
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val steps = 5
                                repeat(steps) { i ->
                                    // ラベルの文字の中心に線を合わせる
                                    val y = (size.height - 8f) * i / (steps - 1) + 4f
                                    drawLine(
                                        color = Color.White.copy(alpha = if (i == 2) 0.22f else 0.07f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1f
                                    )
                                }
                            }
                        }

                        // スライダー本体
                        Row(modifier = Modifier.fillMaxSize().padding(start = 28.dp)) {
                            LazyRow(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Top
                            ) {
                                items(bandCount) { bandIndex ->
                                    val freq = centerFreqs.getOrNull(bandIndex) ?: 0
                                    val rawLevel = customBandLevels[bandIndex] ?: 0
                                    // Level range is typically -1500 to 1500 (milliBel)
                                    // Normalize to 0f..1f for slider
                                    val sliderValue = ((rawLevel + 1500f) / 3000f).coerceIn(0f, 1f)

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxHeight().width(52.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(trackLength),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            // 横向きのSliderを-90度回して縦にする。
                                            // 回転は描画だけを変えるので、長さは requiredWidth で明示的に与える。
                                            Slider(
                                                value = sliderValue,
                                                onValueChange = { newValue ->
                                                    val newLevel = (newValue * 3000f - 1500f).toInt()
                                                    viewModel.updateEqBandLevel(bandIndex, newLevel)
                                                },
                                                modifier = Modifier
                                                    .requiredWidth(trackLength)
                                                    .rotate(-90f),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color.White,
                                                    activeTrackColor = MoriginalTheme.colors.accent,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                                                )
                                            )
                                        }

                                        // Frequency Label
                                        Box(
                                            modifier = Modifier.height(labelHeight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = formatFreq(freq),
                                                color = Color.White.copy(alpha = 0.8f),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.W300
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatFreq(hz: Int): String {
    return if (hz >= 1000) {
        "${hz / 1000}k"
    } else {
        "$hz"
    }
}
