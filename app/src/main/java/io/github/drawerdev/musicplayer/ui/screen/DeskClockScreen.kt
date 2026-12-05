package io.github.drawerdev.musicplayer.ui.screen

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.setKeepScreenOn
import io.github.drawerdev.musicplayer.ui.JapaneseStrings
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 机に置いて眺めるための卓上時計モード（案B：Zune HD / Metro ポスター風ハーフディスク構成）。
 *
 * - 開いている間は常に画面を点灯（FLAG_KEEP_SCREEN_ON）
 * - 縦画面：左寄せの大型2段時計（時 / 分＋秒）と曲情報・操作行、下端からせり出す大径回転CD
 * - 横画面：左側に大型時計＋曲情報＋操作・シークライン、右端から半分覗く大径回転CD
 * - 放置時は戻る矢印や操作ボタンの輝度を落として卓上インテリアとしての没入感を保つ
 */
@Composable
fun DeskClockScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val strings = LocalStrings.current
    val japanese = strings === JapaneseStrings

    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val isPlaying by viewModel.musicController.isPlaying.collectAsState()
    val currentPosition by viewModel.musicController.currentPosition.collectAsState()
    val duration by viewModel.musicController.duration.collectAsState()
    val discRotationEnabled by viewModel.discRotationEnabled.collectAsState()
    val showDeviceInfo by viewModel.showDeviceInfo.collectAsState()
    val songs by viewModel.sortedSongs.collectAsState()

    // 置き時計を開いている間は常に画面をつけたままにする
    DisposableEffect(activity) {
        activity?.setKeepScreenOn(true)
        onDispose { activity?.setKeepScreenOn(false) }
    }

    // 1秒ごとに時刻を更新（秒表示を正確に刻む）
    var now by remember { mutableStateOf(Date()) }
    var battery by remember { mutableStateOf(readClockBattery(context)) }
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            now = Date()
            if (tick % 10 == 0) {
                battery = readClockBattery(context)
            }
            tick++
            delay(1_000L - (System.currentTimeMillis() % 1_000L))
        }
    }

    // 画面タッチから4秒後に操作UIの透明度を下げてアンビエント表示にする
    var wakeTrigger by remember { mutableIntStateOf(0) }
    var hudAwake by remember { mutableStateOf(true) }
    LaunchedEffect(wakeTrigger) {
        hudAwake = true
        delay(4_000L)
        hudAwake = false
    }
    val chromeAlpha by animateFloatAsState(
        targetValue = if (hudAwake) 0.85f else 0.20f,
        animationSpec = tween(durationMillis = 600),
        label = "deskClockChromeAlpha"
    )
    val controlsAlpha by animateFloatAsState(
        targetValue = if (hudAwake) 1f else 0.50f,
        animationSpec = tween(durationMillis = 600),
        label = "deskClockControlsAlpha"
    )

    val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    val timeText = SimpleDateFormat(if (is24Hour) "H:mm" else "h:mm", Locale.getDefault()).format(now)
    val hourText = SimpleDateFormat(if (is24Hour) "HH" else "hh", Locale.getDefault()).format(now)
    val minuteText = SimpleDateFormat("mm", Locale.getDefault()).format(now)
    val secondText = SimpleDateFormat(":ss", Locale.getDefault()).format(now)
    val amPmText = if (!is24Hour) SimpleDateFormat("a", Locale.ENGLISH).format(now).lowercase() else ""

    val dateText = if (japanese) {
        SimpleDateFormat("yyyy.MM.dd EEEE", Locale.JAPANESE).format(now)
    } else {
        SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(now).uppercase()
    }

    val metadata = currentMediaItem?.mediaMetadata
    val title = metadata?.title?.toString() ?: strings.nothingPlaying
    val artist = metadata?.artist?.toString().orEmpty()
    val album = metadata?.albumTitle?.toString().orEmpty()
    val subTitle = when {
        artist.isNotEmpty() && album.isNotEmpty() -> "$artist — $album"
        artist.isNotEmpty() -> artist
        else -> ""
    }
    val artworkUri = metadata?.artworkUri
    val progress = if (duration > 0L) (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f

    val accent = MoriginalTheme.colors.accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepTealGlow())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                wakeTrigger++
            }
    ) {
        BackgroundAlbumArt(
            viewModel = viewModel,
            modifier = Modifier.matchParentSize()
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isLandscape = maxWidth > maxHeight

            // 背後にうっすら流れる Zune 流の巨大透かし文字（アーティスト名または MATAOTO）
            val watermark = (if (artist.isNotEmpty()) artist else "MATAOTO").uppercase()
            Text(
                text = watermark,
                fontSize = if (isLandscape) 92.sp else 80.sp,
                fontWeight = FontWeight.W100,
                color = accent.copy(alpha = 0.08f),
                fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-12).dp, y = if (isLandscape) 16.dp else 28.dp)
            )

            if (isLandscape) {
                // =========================================================================
                // 【横画面（Landscape）】右端から大径CDが半分覗き、左側に巨大な文字と操作が並ぶ
                // =========================================================================
                val discSize = (maxHeight * 1.08f).coerceIn(240.dp, 420.dp)
                val discPeekOffset = discSize * 0.30f

                // ① 右端から半分覗く大径CD
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = discPeekOffset)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            wakeTrigger++
                            if (currentMediaItem != null) onOpenPlayer()
                            else viewModel.playAll(songs, shuffle = true)
                        }
                ) {
                    CompactDiscPlayer(
                        artworkUri = artworkUri,
                        title = title,
                        isPlaying = isPlaying,
                        spin = discRotationEnabled,
                        discSize = discSize,
                        modifier = Modifier.requiredSize(discSize)
                    )
                }

                // 文字の可読性を守る左→右の暗幕グラデーション
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color.Black.copy(alpha = 0.48f),
                                0.58f to Color.Black.copy(alpha = 0.22f),
                                1.0f to Color.Transparent
                            )
                        )
                )

                // ② 左側ポスターカラム（日付・巨大時計・曲名・シーク・操作）
                val leftColumnWidth = (maxWidth - (discSize - discPeekOffset) + 20.dp).coerceAtLeast(maxWidth * 0.60f)
                val clockSizeSp = (maxHeight.value * 0.31f).coerceIn(76f, 112f).sp

                Column(
                    modifier = Modifier
                        .width(leftColumnWidth)
                        .fillMaxHeight()
                        .padding(start = 28.dp, end = 12.dp, top = 14.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // 上段：戻るボタン＋日付・電池残量・機種名
                    DeskClockTopBar(
                        dateText = dateText,
                        battery = battery,
                        showDeviceInfo = showDeviceInfo,
                        chromeAlpha = chromeAlpha,
                        onBack = onBack
                    )

                    // 中段：巨大時計（H:mm + :ss）※折り返しを防止
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .offset(x = (-4).dp)
                            .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    ) {
                        Text(
                            text = timeText,
                            color = Color.White.copy(alpha = 0.96f),
                            fontSize = clockSizeSp,
                            fontWeight = FontWeight.W300,
                            letterSpacing = (-5).sp,
                            fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.trimTop(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.padding(bottom = 12.dp)) {
                            if (amPmText.isNotEmpty()) {
                                Text(
                                    text = amPmText,
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.W300,
                                    letterSpacing = 1.sp,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = secondText,
                                color = accent.copy(alpha = 0.88f),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.W200,
                                fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    // 下段：曲名・アーティスト・操作＋極細プログレスライン
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    wakeTrigger++
                                    if (currentMediaItem != null) onOpenPlayer()
                                    else viewModel.playAll(songs, shuffle = true)
                                }
                        ) {
                            Text(
                                text = title,
                                color = Color.White,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subTitle.isNotEmpty()) {
                                Text(
                                    text = subTitle,
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.W300,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(controlsAlpha),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DeskClockTransportButtons(
                                isPlaying = isPlaying,
                                hasTrack = currentMediaItem != null,
                                onPrev = {
                                    wakeTrigger++
                                    viewModel.musicController.skipToPrevious()
                                },
                                onPlayPause = {
                                    wakeTrigger++
                                    if (currentMediaItem == null) viewModel.playAll(songs, shuffle = true)
                                    else if (isPlaying) viewModel.musicController.pause()
                                    else viewModel.musicController.play()
                                },
                                onNext = {
                                    wakeTrigger++
                                    viewModel.musicController.skipToNext()
                                }
                            )

                            Spacer(modifier = Modifier.width(18.dp))

                            DeskClockProgressLine(
                                progress = progress,
                                currentPosition = currentPosition,
                                duration = duration,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                // =========================================================================
                // 【縦画面（Portrait）】左寄せ巨大2段時計（時 / 分）＋下端からせり出す大径CD
                // =========================================================================
                val discSize = (maxWidth * 1.02f).coerceIn(260.dp, 380.dp)
                val discOffsetY = discSize * 0.46f
                val visibleDiscHeight = discSize - discOffsetY
                val stackClockSp = (maxHeight.value * 0.162f).coerceIn(72f, 96f).sp

                // ① 下端からせり出す大径回転CD
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = discOffsetY)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            wakeTrigger++
                            if (currentMediaItem != null) onOpenPlayer()
                            else viewModel.playAll(songs, shuffle = true)
                        }
                ) {
                    CompactDiscPlayer(
                        artworkUri = artworkUri,
                        title = title,
                        isPlaying = isPlaying,
                        spin = discRotationEnabled,
                        discSize = discSize,
                        modifier = Modifier.requiredSize(discSize)
                    )
                }

                // 上部〜中段の可読性を保つ縦グラデーション
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.38f),
                                0.62f to Color.Black.copy(alpha = 0.22f),
                                1.0f to Color.Transparent
                            )
                        )
                )

                // ② 上部〜中段：日付・2段組の巨大時計・曲情報・操作＋シーク行
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 28.dp,
                            end = 28.dp,
                            top = 12.dp,
                            bottom = (visibleDiscHeight + 14.dp).coerceAtLeast(160.dp)
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // 上段：戻るボタン＋日付・電池残量
                    DeskClockTopBar(
                        dateText = dateText,
                        battery = battery,
                        showDeviceInfo = showDeviceInfo,
                        chromeAlpha = chromeAlpha,
                        onBack = onBack
                    )

                    // 中段：Zune / Windows Phone 流の縦2段スタック時計（HH / mm + :ss）
                    Column(
                        modifier = Modifier.offset(x = (-4).dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = hourText,
                            color = Color.White.copy(alpha = 0.96f),
                            fontSize = stackClockSp,
                            fontWeight = FontWeight.W300,
                            letterSpacing = (-5).sp,
                            fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.trimTop(22.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.offset(y = (-16).dp)
                        ) {
                            Text(
                                text = minuteText,
                                color = Color.White.copy(alpha = 0.96f),
                                fontSize = stackClockSp,
                                fontWeight = FontWeight.W300,
                                letterSpacing = (-5).sp,
                                fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.trimTop(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                                if (amPmText.isNotEmpty()) {
                                    Text(
                                        text = amPmText,
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.W300,
                                        letterSpacing = 1.sp,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = secondText,
                                    color = accent.copy(alpha = 0.88f),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.W200,
                                    fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // 下段（CDのすぐ上）：曲名・アーティスト・操作ボタン＋シークライン
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    wakeTrigger++
                                    if (currentMediaItem != null) onOpenPlayer()
                                    else viewModel.playAll(songs, shuffle = true)
                                }
                        ) {
                            Text(
                                text = title,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subTitle.isNotEmpty()) {
                                Text(
                                    text = subTitle,
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.W300,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(controlsAlpha),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DeskClockTransportButtons(
                                isPlaying = isPlaying,
                                hasTrack = currentMediaItem != null,
                                onPrev = {
                                    wakeTrigger++
                                    viewModel.musicController.skipToPrevious()
                                },
                                onPlayPause = {
                                    wakeTrigger++
                                    if (currentMediaItem == null) viewModel.playAll(songs, shuffle = true)
                                    else if (isPlaying) viewModel.musicController.pause()
                                    else viewModel.musicController.play()
                                },
                                onNext = {
                                    wakeTrigger++
                                    viewModel.musicController.skipToNext()
                                }
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            DeskClockProgressLine(
                                progress = progress,
                                currentPosition = currentPosition,
                                duration = duration,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeskClockTopBar(
    dateText: String,
    battery: Pair<Int, Boolean>?,
    showDeviceInfo: Boolean,
    chromeAlpha: Float,
    onBack: () -> Unit
) {
    val accent = MoriginalTheme.colors.accent
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            // 「←」は、ほかの表示のように時間で薄くしない。薄いときと濃いときで、押したときの光り方が変わって見えていた。
            // どの下の層の画面とも同じく、いつも同じ濃さで出す
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .offset(x = (-10).dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = LocalStrings.current.back,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = dateText,
                color = accent.copy(alpha = 0.9f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showDeviceInfo) {
                Text(
                    text = "${Build.MODEL}  ·  ",
                    color = Color.White.copy(alpha = 0.38f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.W300,
                    maxLines = 1,
                    softWrap = false
                )
            }
            battery?.let { (level, charging) ->
                Text(
                    text = if (charging) "$level% CHG" else "$level%",
                    color = if (charging) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.W300,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun DeskClockTransportButtons(
    isPlaying: Boolean,
    hasTrack: Boolean,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onPrev,
            enabled = hasTrack,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = "Previous",
                tint = Color.White.copy(alpha = if (hasTrack) 0.85f else 0.35f),
                modifier = Modifier.size(24.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MoriginalTheme.colors.accent)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "Play/Pause",
                tint = Color.Black,
                modifier = Modifier.size(22.dp)
            )
        }
        IconButton(
            onClick = onNext,
            enabled = hasTrack,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = "Next",
                tint = Color.White.copy(alpha = if (hasTrack) 0.85f else 0.35f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun DeskClockProgressLine(
    progress: Float,
    currentPosition: Long,
    duration: Long,
    modifier: Modifier = Modifier
) {
    val accent = MoriginalTheme.colors.accent
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .background(accent)
            )
        }
        if (duration > 0L) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "${formatClockDuration(currentPosition)} / ${formatClockDuration(duration)}",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                fontWeight = FontWeight.W300,
                fontFamily = MoriginalTheme.typography.caption.fontFamily,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun formatClockDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}

private fun readClockBattery(context: android.content.Context): Pair<Int, Boolean>? {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return (level * 100 / scale) to charging
}
