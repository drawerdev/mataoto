package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import io.github.drawerdev.musicplayer.core.player.audio.AudioOutputs
import io.github.drawerdev.musicplayer.device.MusicHome
import io.github.drawerdev.musicplayer.device.QuietMode
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.ui.AppLanguage
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel
import io.github.drawerdev.musicplayer.ui.ReportLink
import io.github.drawerdev.musicplayer.ui.SecretColorMark
import io.github.drawerdev.musicplayer.ui.SecretColors
import io.github.drawerdev.musicplayer.ui.XperiaDevice
import androidx.navigation.NavController

@Composable
fun SettingsScreen(viewModel: MainViewModel, navController: NavController, header: (@Composable () -> Unit)? = null) {
    val strings = LocalStrings.current
    val currentAccentColor by viewModel.accentColor.collectAsState()
    val secretUnlocked by viewModel.secretColorsUnlocked.collectAsState()
    val hideShortAudio by viewModel.hideShortAudio.collectAsState()
    val availableFolders by viewModel.availableFolders.collectAsState()
    val selectedFolders by viewModel.selectedScanFolders.collectAsState()

    val presetColors = listOf(
        Color(0xFF00BCD4), // Cyan 500
        Color(0xFF0ABAB5), // Tiffany Blue
        Color(0xFF81D8D0), // Tiffany Blue（淡い方。デフォルト）
        Color(0xFF2196F3), // Blue
        Color(0xFF9C27B0), // Purple
        Color(0xFFE91E63), // Pink
        Color(0xFFF44336), // Red
        Color(0xFFFF9800), // Orange
        Color(0xFF4CAF50), // Green
        Color(0xFFFFEB3B), // Yellow
        Color(0xFFFFFFFF), // White
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            // 背景は HomeScreen 側のアルバムアート／黒に任せる（ここで塗ると背景が隠れる）
            // ステータスバーのインセットは HomeScreen のヘッダー側で適用済み。
            // ここで重ねると設定タブだけ上端がずれるので適用しない。
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = MetroSpacing.pageMargin, top = if (header != null) 0.dp else 40.dp, end = MetroSpacing.pageMargin, bottom = miniPlayerClearance()),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        header?.let { item(key = "header") { it() } }
        // --- 音楽プレイヤーとして使う（music home と専用機向けの振る舞い） ---
        item {
            PlayerDeviceSection(viewModel)
        }

        // --- Accent Color ---
        item {
            SettingsHeading(strings.accentColor, followedByRow = false)
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(end = 24.dp)
            ) {
                items(presetColors) { color ->
                    val isSelected = currentAccentColor == color
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(color)
                            .then(
                                if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                                else Modifier
                            )
                            .clickable { viewModel.saveAccentColor(color) }
                    )
                }
            }
        }

        // 隠しカラー（歴代 Xperia の本体色）。Xperia では最初から、それ以外は版の表示の 10 回タップで出る。
        // 画面には Xperia の名前・機種名を出さない。この機種・この端末の色は先頭に並べ、下に小さな点を付ける
        if (XperiaDevice.isXperia || secretUnlocked) {
            item {
                Text(
                    text = strings.secretColors,
                    color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                    style = MoriginalTheme.typography.itemSubtitle,
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(end = 24.dp)
                ) {
                    items(XperiaDevice.orderedColors) { secret ->
                        val isSelected = currentAccentColor == secret.color
                        val mark = XperiaDevice.markOf(secret)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(secret.color)
                                    .then(
                                        if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { viewModel.saveAccentColor(secret.color) }
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (mark) {
                                            SecretColorMark.THIS_DEVICE -> Color.White
                                            SecretColorMark.THIS_MODEL -> Color.White.copy(alpha = 0.4f)
                                            SecretColorMark.NONE -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
                val selected = SecretColors.firstOrNull { it.color == currentAccentColor }
                val label = selected?.let {
                    when (XperiaDevice.markOf(it)) {
                        SecretColorMark.THIS_DEVICE -> "${it.name} · ${strings.thisDeviceColor}"
                        SecretColorMark.THIS_MODEL -> "${it.name} · ${strings.thisModelColor}"
                        SecretColorMark.NONE -> it.name
                    }
                }
                Text(
                    text = label ?: "",
                    color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                    style = MoriginalTheme.typography.itemSubtitle,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // --- Scan Settings ---
        item {
            SettingsHeading(strings.scanSettings)
        }

        // Hide short audio toggle
        item {
            SettingsToggleRow(
                label = strings.hideShortAudio,
                description = strings.hideShortAudioDesc,
                checked = hideShortAudio,
                onCheckedChange = { viewModel.saveHideShortAudio(it) }
            )
        }

        // --- Scan Folders ---
        item {
            SettingsHeading(strings.scanFolders, followedByRow = false)

            if (availableFolders.isEmpty()) {
                Text(
                    text = strings.scanningDevice,
                    color = Color.White.copy(alpha = MetroSpacing.tertiaryAlpha),
                    style = MoriginalTheme.typography.itemSubtitle
                )
            }
        }

        // フォルダチェックリスト
        items(availableFolders) { folderPath ->
            // null（未設定）の場合は全てチェックが入っている状態として扱う
            val isChecked = selectedFolders?.contains(folderPath) ?: true
            
            // 表示用にパスを短く整形（/storage/emulated/0/ を除去）
            val displayPath = folderPath
                .replace("/storage/emulated/0/", "")
                .replace("/storage/emulated/0", "Internal Storage") // ルートの場合のケア

            FolderCheckRow(
                folderName = displayPath,
                checked = isChecked,
                onCheckedChange = { viewModel.toggleScanFolder(folderPath) }
            )
        }

        // --- Reload Library ---
        item {
            val isScanning by viewModel.isScanning.collectAsState()
            SettingsNavRow(
                label = strings.reloadLibrary,
                description = if (isScanning) strings.scanning else strings.reloadLibraryDesc,
                enabled = !isScanning,
                onClick = { viewModel.reloadLibrary() }
            )
        }

        // --- Appearance ---
        item {
            val backgroundArtEnabled by viewModel.backgroundArtEnabled.collectAsState()
            val intervalSec by viewModel.backgroundArtIntervalSec.collectAsState()
            val blur by viewModel.backgroundArtBlur.collectAsState()
            val brightness by viewModel.backgroundArtBrightness.collectAsState()

            SettingsHeading(strings.display)
            SettingsToggleRow(
                label = strings.backgroundArt,
                description = strings.backgroundArtDesc,
                checked = backgroundArtEnabled,
                onCheckedChange = { viewModel.saveBackgroundArtEnabled(it) }
            )

            if (backgroundArtEnabled) {
                // 切り替え間隔
                Text(
                    text = strings.backgroundArtInterval,
                    color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                    style = MoriginalTheme.typography.itemSubtitle,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 10, 20, 60).forEach { sec ->
                        ChoiceChip(
                            label = "$sec${strings.seconds}",
                            selected = intervalSec == sec,
                            onClick = { viewModel.saveBackgroundArtIntervalSec(sec) }
                        )
                    }
                }

                // ぼかし
                SettingsSlider(
                    label = strings.backgroundArtBlur,
                    value = blur,
                    onValueSettled = { viewModel.saveBackgroundArtBlur(it) }
                )

                // 明るさ
                SettingsSlider(
                    label = strings.backgroundArtBrightness,
                    value = brightness,
                    onValueSettled = { viewModel.saveBackgroundArtBrightness(it) }
                )
            }
        }

        // --- Album Grid ---
        item {
            val albumColumns by viewModel.albumGridColumns.collectAsState()
            SettingsItemLabel(strings.albumGrid, strings.albumGridDesc)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = MetroSpacing.rowPadding)) {
                listOf(2, 3, 4).forEach { columns ->
                    ChoiceChip(
                        label = "$columns",
                        selected = albumColumns == columns,
                        onClick = { viewModel.saveAlbumGridColumns(columns) }
                    )
                }
            }
        }

        // --- Artist Grid ---
        item {
            val artistColumns by viewModel.artistGridColumns.collectAsState()
            SettingsItemLabel(strings.artistGrid, strings.artistGridDesc)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = MetroSpacing.rowPadding)) {
                listOf(2, 3, 4).forEach { columns ->
                    ChoiceChip(
                        label = "$columns",
                        selected = artistColumns == columns,
                        onClick = { viewModel.saveArtistGridColumns(columns) }
                    )
                }
            }
        }

        // --- Animations ---
        item {
            val animationsEnabled by viewModel.animationsEnabled.collectAsState()
            SettingsToggleRow(
                label = strings.animations,
                description = strings.animationsDesc,
                checked = animationsEnabled,
                onCheckedChange = { viewModel.saveAnimationsEnabled(it) }
            )
        }

        // --- Disc rotation ---
        item {
            val discRotationEnabled by viewModel.discRotationEnabled.collectAsState()
            SettingsToggleRow(
                label = strings.discRotation,
                description = strings.discRotationDesc,
                checked = discRotationEnabled,
                onCheckedChange = { viewModel.saveDiscRotationEnabled(it) }
            )
        }

        // --- Mini player disc size ---
        item {
            val miniDiscStep by viewModel.miniPlayerDiscSize.collectAsState()
            SettingsItemLabel(strings.miniDiscSize, strings.miniDiscSizeDesc)
            // 英語では 1 行に入らないので折り返す
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = MetroSpacing.rowPadding)
            ) {
                strings.miniDiscSizes.forEachIndexed { step, name ->
                    ChoiceChip(
                        label = name,
                        selected = miniDiscStep == step,
                        onClick = { viewModel.saveMiniPlayerDiscSize(step) }
                    )
                }
            }
        }

        // --- Show device info on start ---
        item {
            val showDeviceInfo by viewModel.showDeviceInfo.collectAsState()
            SettingsToggleRow(
                label = strings.showDeviceInfo,
                description = strings.showDeviceInfoDesc,
                checked = showDeviceInfo,
                onCheckedChange = { viewModel.saveShowDeviceInfo(it) }
            )
        }

        // --- Language ---
        item {
            val currentLanguage by viewModel.language.collectAsState()
            SettingsHeading(strings.language, followedByRow = false)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceChip(
                    label = "English",
                    selected = currentLanguage == AppLanguage.ENGLISH,
                    onClick = { viewModel.saveLanguage(AppLanguage.ENGLISH) }
                )
                ChoiceChip(
                    label = "日本語",
                    selected = currentLanguage == AppLanguage.JAPANESE,
                    onClick = { viewModel.saveLanguage(AppLanguage.JAPANESE) }
                )
            }
        }

        // --- Audio Settings ---
        item {
            SettingsHeading(strings.audioSettings)
        }

        item {
            SettingsNavRow(
                label = strings.equalizer,
                description = strings.equalizerDesc,
                onClick = { navController.navigate("equalizer") }
            )
        }

        // 出力先と出力サンプルレート
        item {
            OutputInfo()
        }

        // ライセンス（同梱フォントとライブラリ）
        item {
            SettingsHeading(strings.about)
            val context = LocalContext.current
            fun openUrl(url: String) {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, strings.noBrowser, Toast.LENGTH_LONG).show()
                }
            }
            SettingsNavRow(
                label = strings.website,
                description = strings.websiteDesc,
                onClick = { openUrl(strings.websiteUrl) }
            )
            SettingsNavRow(
                label = strings.report,
                description = strings.reportDesc,
                onClick = {
                    openUrl(
                        ReportLink.build(
                            manufacturer = Build.MANUFACTURER,
                            model = Build.MODEL,
                            androidVersion = Build.VERSION.RELEASE,
                            appVersion = appVersionName(context)
                        )
                    )
                }
            )
            SettingsNavRow(
                label = strings.licenses,
                description = strings.licensesDesc,
                onClick = { navController.navigate("licenses") }
            )
        }

        // 版の表示。10 回タップで隠しカラーを出す（Android の「ビルド番号」と同じ遊び）
        item {
            VersionRow(
                label = strings.appVersion,
                onUnlock = {
                    val wasShown = XperiaDevice.isXperia || secretUnlocked
                    if (!wasShown) viewModel.unlockSecretColors()
                    wasShown
                }
            )
        }
    }
}

@Composable
private fun PlayerDeviceSection(viewModel: MainViewModel) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val homeModeEnabled by viewModel.homeModeEnabled.collectAsState()
    val isDefaultHome by viewModel.isDefaultHome.collectAsState()
    val lockScreenPlayer by viewModel.lockScreenPlayer.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val quietModeEnabled by viewModel.quietModeEnabled.collectAsState()
    val headphonesOnly by viewModel.headphonesOnly.collectAsState()
    val resumeEnabled by viewModel.resumeEnabled.collectAsState()

    // OS のホーム選択画面から戻ったら状態を取り直す
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshSystemState()
    }
    fun openHomeChooser(intent: Intent) {
        try {
            homeLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            runCatching { homeLauncher.launch(MusicHome.fallbackSettingsIntent()) }
        }
    }

    SettingsHeading(strings.playerDevice, first = true)

    SettingsToggleRow(
        label = strings.musicHome,
        description = when {
            !homeModeEnabled -> strings.musicHomeDesc
            isDefaultHome -> strings.musicHomeIsDefault
            else -> strings.musicHomeNotDefault
        },
        checked = homeModeEnabled,
        onCheckedChange = { on ->
            if (on) {
                viewModel.setHomeModeEnabled(true)
                openHomeChooser(MusicHome.chooseHomeIntent(context))
            } else {
                val wasDefault = isDefaultHome
                viewModel.setHomeModeEnabled(false)
                // 元のホームを選び直してもらう
                if (wasDefault) openHomeChooser(MusicHome.homeSettingsIntent())
            }
        }
    )
    if (homeModeEnabled && !isDefaultHome) {
        Text(
            text = strings.chooseHomeApp,
            color = MoriginalTheme.colors.accent,
            style = MoriginalTheme.typography.itemTitle,
            modifier = Modifier
                .clickable { openHomeChooser(MusicHome.chooseHomeIntent(context)) }
                .padding(vertical = 10.dp)
        )
    }

    SettingsToggleRow(
        label = strings.lockScreenPlayer,
        description = strings.lockScreenPlayerDesc,
        checked = lockScreenPlayer,
        onCheckedChange = { viewModel.saveLockScreenPlayer(it) }
    )
    SettingsToggleRow(
        label = strings.keepScreenOn,
        description = strings.keepScreenOnDesc,
        checked = keepScreenOn,
        onCheckedChange = { viewModel.saveKeepScreenOn(it) }
    )
    SettingsToggleRow(
        label = strings.quietMode,
        description = strings.quietModeDesc,
        checked = quietModeEnabled,
        onCheckedChange = { on ->
            if (!viewModel.setQuietMode(on)) {
                // 通知ポリシーへのアクセス権が無い。設定画面で許可してもらう
                Toast.makeText(context, strings.quietModeNeedsAccess, Toast.LENGTH_LONG).show()
                runCatching { context.startActivity(QuietMode.accessSettingsIntent()) }
            }
        }
    )
    SettingsToggleRow(
        label = strings.headphonesOnly,
        description = strings.headphonesOnlyDesc,
        checked = headphonesOnly,
        onCheckedChange = { viewModel.saveHeadphonesOnly(it) }
    )
    SettingsToggleRow(
        label = strings.resumePlayback,
        description = strings.resumePlaybackDesc,
        checked = resumeEnabled,
        onCheckedChange = { viewModel.saveResumeEnabled(it) }
    )

    // スリープタイマー
    val sleepEndAt by viewModel.sleepTimerEndAt.collectAsState()
    val sleepEndOfTrack by viewModel.sleepTimerEndOfTrack.collectAsState()
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepEndAt) {
        while (sleepEndAt > 0L) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    Text(
        text = strings.sleepTimer,
        color = Color.White,
        style = MoriginalTheme.typography.itemTitle,
        modifier = Modifier.padding(top = MetroSpacing.rowPadding, bottom = 8.dp)
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        ChoiceChip(
            label = strings.sleepOff,
            selected = sleepEndAt <= now && !sleepEndOfTrack,
            onClick = { viewModel.setSleepTimerMinutes(0) }
        )
        // 選んだ分数は保存していないので、残り時間が収まるいちばん短い選択肢を光らせる
        val sleepOptions = listOf(15, 30, 60)
        val activeMinutes = if (!sleepEndOfTrack && sleepEndAt > now) {
            sleepOptions.firstOrNull { sleepEndAt - now <= it * 60_000L }
        } else null
        sleepOptions.forEach { minutes ->
            ChoiceChip(
                label = "$minutes${strings.minutes}",
                selected = minutes == activeMinutes,
                onClick = { viewModel.setSleepTimerMinutes(minutes) }
            )
        }
        ChoiceChip(
            label = strings.sleepEndOfTrack,
            selected = sleepEndOfTrack,
            onClick = { viewModel.setSleepTimerEndOfTrack() }
        )
    }
    val remaining = when {
        sleepEndOfTrack -> strings.sleepAtEndOfTrack
        sleepEndAt > now -> {
            val sec = (sleepEndAt - now) / 1000
            "${strings.sleepRemaining} %d:%02d".format(sec / 60, sec % 60)
        }
        else -> null
    }
    if (remaining != null) {
        Text(
            text = remaining,
            color = MoriginalTheme.colors.accent,
            style = MoriginalTheme.typography.itemSubtitle,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** いまの出力先（外部出力があればそれ、無ければスピーカー）と出力サンプルレート。 */
@Composable
private fun OutputInfo() {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var kinds by remember { mutableStateOf(AudioOutputs.currentKinds(context)) }
    DisposableEffect(Unit) {
        val stop = AudioOutputs.watch(context) { kinds = AudioOutputs.currentKinds(context) }
        onDispose { stop() }
    }
    var sampleRate by remember { mutableStateOf(AudioOutputs.outputSampleRate(context)) }
    // ページは捨てずに持つので、開くたびに読み直す
    OnPageVisibility { visible -> if (visible) sampleRate = AudioOutputs.outputSampleRate(context) }

    val external = kinds - AudioOutputs.Kind.SPEAKER
    val active = if (external.isNotEmpty()) external else setOf(AudioOutputs.Kind.SPEAKER)
    val label = active.joinToString(" / ") { kind ->
        when (kind) {
            AudioOutputs.Kind.SPEAKER -> strings.outputSpeaker
            AudioOutputs.Kind.WIRED -> strings.outputWired
            AudioOutputs.Kind.BLUETOOTH -> strings.outputBluetooth
            AudioOutputs.Kind.USB -> strings.outputUsb
            AudioOutputs.Kind.OTHER -> strings.outputOther
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    InfoRow(strings.outputDevice, label)
    InfoRow(strings.outputSampleRate, sampleRate?.let { "$it Hz" } ?: "—")
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha), style = MoriginalTheme.typography.itemSubtitle)
        Text(text = value, color = Color.White, style = MoriginalTheme.typography.itemSubtitle)
    }
}

@Composable
private fun SettingsSlider(
    label: String,
    value: Int,
    onValueSettled: (Int) -> Unit
) {
    // ドラッグ中はローカルStateで追従させ、指を離したときだけ保存する
    // （1ドラッグでDataStoreに何十回も書き込まないため）
    var localValue by remember(value) { mutableStateOf(value.toFloat()) }

    Spacer(modifier = Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
            style = MoriginalTheme.typography.itemSubtitle
        )
        Text(
            text = "${localValue.toInt()}",
            color = Color.White.copy(alpha = MetroSpacing.tertiaryAlpha),
            style = MoriginalTheme.typography.itemSubtitle
        )
    }
    Slider(
        value = localValue,
        onValueChange = { localValue = it },
        onValueChangeFinished = { onValueSettled(localValue.toInt()) },
        valueRange = 0f..100f,
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = MoriginalTheme.colors.accent,
            inactiveTrackColor = Color.White.copy(alpha = 0.1f)
        )
    )
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(
                if (selected) MoriginalTheme.colors.accent.copy(alpha = 0.25f)
                else Color.White.copy(alpha = 0.06f)
            )
            .then(
                if (selected) Modifier.border(1.dp, MoriginalTheme.colors.accent)
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp,
            fontWeight = FontWeight.W400
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = MetroSpacing.rowPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsItemText(label = label, description = description, modifier = Modifier.weight(1f).padding(end = 16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MoriginalTheme.colors.accent,
                uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.15f)
            )
        )
    }
}

@Composable
private fun FolderCheckRow(
    folderName: String,
    checked: Boolean,
    onCheckedChange: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onCheckedChange() },
            colors = CheckboxDefaults.colors(
                checkedColor = MoriginalTheme.colors.accent,
                uncheckedColor = Color.White.copy(alpha = 0.4f),
                checkmarkColor = Color.White
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = folderName,
            color = if (checked) Color.White else Color.White.copy(alpha = MetroSpacing.tertiaryAlpha),
            style = MoriginalTheme.typography.itemTitle
        )
    }
}

/** 版の表示。続けて 10 回タップすると onUnlock を呼ぶ（戻り値: もう出ていたか）。 */
@Composable
private fun VersionRow(label: String, onUnlock: () -> Boolean) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val versionName = remember { appVersionName(context) }
    var taps by remember { mutableStateOf(0) }
    var lastTapAt by remember { mutableStateOf(0L) }
    var toast by remember { mutableStateOf<Toast?>(null) }
    fun show(text: String) {
        toast?.cancel()
        toast = Toast.makeText(context, text, Toast.LENGTH_SHORT).also { it.show() }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                val now = System.currentTimeMillis()
                // 間があいたら数え直す
                taps = if (now - lastTapAt > 1500) 1 else taps + 1
                lastTapAt = now
                val remaining = 10 - taps
                when {
                    remaining <= 0 -> {
                        taps = 0
                        show(if (onUnlock()) strings.secretColorsAlready else strings.secretColorsUnlocked)
                    }
                    remaining <= 4 -> show(strings.tapsToSecret.format(remaining))
                }
            }
            .padding(vertical = MetroSpacing.rowPadding)
    ) {
        SettingsItemText(label = label, description = versionName)
    }
}

/**
 * 設定の見出し（player device、accent color など）。上に前のまとまりとの間をあけ、下に行との間をあける。
 * 先頭の見出しだけ first = true にして、ページ名との間をあけすぎない。
 * 下の行は上下に rowPadding を持つので、見出しの下はそのぶん引いておく。
 */
@Composable
private fun SettingsHeading(text: String, first: Boolean = false, followedByRow: Boolean = true) {
    Text(
        text = text,
        color = Color.White,
        style = MoriginalTheme.typography.sectionTitle,
        modifier = Modifier.padding(
            top = if (first) 0.dp else MetroSpacing.sectionGap,
            // 行（上下に rowPadding を持つ）が続くときはそのぶん引く。色の丸や選択肢が続くときは headingGap をそのままあける
            bottom = if (followedByRow) MetroSpacing.headingGap - MetroSpacing.rowPadding else MetroSpacing.headingGap
        )
    )
}

/** 設定の項目の名前と説明。どの行もこの形にそろえる。 */
@Composable
private fun SettingsItemText(
    label: String,
    description: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = if (enabled) Color.White else Color.White.copy(alpha = MetroSpacing.tertiaryAlpha),
            style = MoriginalTheme.typography.itemTitle
        )
        if (!description.isNullOrEmpty()) {
            Text(
                text = description,
                color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                style = MoriginalTheme.typography.itemSubtitle,
                modifier = Modifier.padding(top = MetroSpacing.lineGap)
            )
        }
    }
}

/** 押すと別の画面を開く・処理を始める行（equalizer、licenses、reload など）。 */
@Composable
private fun SettingsNavRow(
    label: String,
    description: String?,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    SettingsItemText(
        label = label,
        description = description,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = MetroSpacing.rowPadding)
    )
}

/** 下に選択肢（ChoiceChip）が並ぶ項目の名前と説明（album grid など）。 */
@Composable
private fun SettingsItemLabel(label: String, description: String) {
    SettingsItemText(
        label = label,
        description = description,
        modifier = Modifier.padding(top = MetroSpacing.rowPadding, bottom = 8.dp)
    )
}

private fun appVersionName(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
