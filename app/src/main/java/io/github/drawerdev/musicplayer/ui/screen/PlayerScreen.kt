package io.github.drawerdev.musicplayer.ui.screen

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.platform.LocalContext
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.setKeepScreenOn
import io.github.drawerdev.musicplayer.setShowOverLockScreen
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel

/**
 * Windows Phone / Zune のタイポグラフィと美しいCD（コンパクトディスク）デザインを融合させた
 * 全画面再生画面（Now Playing）。
 *
 * 円盤の全面にアルバムジャケットがプリントされ、CD特有の虹色ホログラフィック光沢と
 * 透明なセンターハブリングが回転する。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onOpenClock: () -> Unit = {}
) {
    val isPlaying by viewModel.musicController.isPlaying.collectAsState()
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val currentPosition by viewModel.musicController.currentPosition.collectAsState()
    val duration by viewModel.musicController.duration.collectAsState()
    val repeatMode by viewModel.musicController.repeatMode.collectAsState()

    val metadata = currentMediaItem?.mediaMetadata
    val title = metadata?.title?.toString() ?: "Unknown Title"
    val artist = metadata?.artist?.toString() ?: "Unknown Artist"
    val album = metadata?.albumTitle?.toString() ?: ""
    val artworkUri = metadata?.artworkUri

    val progressFraction = if (duration > 0) (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f

    val strings = LocalStrings.current
    val activity = LocalContext.current as? android.app.Activity
    val lockScreenPlayer by viewModel.lockScreenPlayer.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()

    // ロック画面の上に出すのは、この再生画面を表示している間だけ。
    // ほかの画面へ移ると外れ、ロックを解除しないと操作できなくなる。
    DisposableEffect(activity, lockScreenPlayer) {
        activity?.setShowOverLockScreen(lockScreenPlayer)
        onDispose { activity?.setShowOverLockScreen(false) }
    }
    DisposableEffect(activity, keepScreenOn) {
        activity?.setKeepScreenOn(keepScreenOn)
        onDispose { activity?.setKeepScreenOn(false) }
    }

    // スリープタイマーの残り時間（1 秒ごとに更新）
    val sleepEndAt by viewModel.sleepTimerEndAt.collectAsState()
    val sleepEndOfTrack by viewModel.sleepTimerEndOfTrack.collectAsState()
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepEndAt) {
        while (sleepEndAt > 0L) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    var isSleepMenuExpanded by remember { mutableStateOf(false) }
    val sleepLabel = when {
        sleepEndOfTrack -> strings.sleepAtEndOfTrack
        sleepEndAt > now -> "${strings.sleepRemaining} ${formatTime(sleepEndAt - now)}"
        else -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepTealGlow())
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 【① 背後の巨大Metroタイポグラフィ（Zune流儀: はみ出すアーティスト名）】
        Text(
            text = artist.uppercase(),
            fontSize = 80.sp,
            fontWeight = FontWeight.W100,
            color = MoriginalTheme.colors.accent.copy(alpha = 0.12f),
            fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-16).dp, y = 30.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 【ヘッダー】戻るボタン・NOW PLAYING・イコライザーボタン
            // 左右は 2 つずつのボタンなので、中央の見出しと重ならない。見出しは画面の中央に置く
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Row(modifier = Modifier.align(Alignment.CenterStart)) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    // 卓上の時計の画面。幅の狭い画面では見出しに触れるので、戻るボタンの側へ寄せる
                    IconButton(
                        onClick = onOpenClock,
                        modifier = if (MoriginalTheme.isCompact) Modifier.offset(x = (-8).dp) else Modifier
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = strings.deskClock,
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NOW PLAYING",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (MoriginalTheme.isCompact) 1.sp else 2.sp,
                        color = MoriginalTheme.colors.accent
                    )
                    if (sleepLabel != null) {
                        Text(
                            text = sleepLabel,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Row(modifier = Modifier.align(Alignment.CenterEnd)) {
                    // スリープタイマー
                    Box {
                        IconButton(onClick = { isSleepMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Filled.Bedtime,
                                contentDescription = strings.sleepTimer,
                                tint = if (sleepLabel != null) MoriginalTheme.colors.accent
                                else Color.White.copy(alpha = 0.8f)
                            )
                        }
                        DropdownMenu(
                            expanded = isSleepMenuExpanded,
                            onDismissRequest = { isSleepMenuExpanded = false },
                            modifier = Modifier.background(Color(0xFF222222))
                        ) {
                            // 動いている選択肢をアクセント色にする（残り時間が収まるいちばん短いもの）
                            val sleepOptions = listOf(15, 30, 60)
                            val activeMinutes = if (!sleepEndOfTrack && sleepEndAt > now) {
                                sleepOptions.firstOrNull { sleepEndAt - now <= it * 60_000L }
                            } else null
                            sleepOptions.forEach { minutes ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "$minutes ${strings.minutes}",
                                            color = if (minutes == activeMinutes) MoriginalTheme.colors.accent else Color.White
                                        )
                                    },
                                    onClick = { viewModel.setSleepTimerMinutes(minutes); isSleepMenuExpanded = false }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        strings.sleepEndOfTrack,
                                        color = if (sleepEndOfTrack) MoriginalTheme.colors.accent else Color.White
                                    )
                                },
                                onClick = { viewModel.setSleepTimerEndOfTrack(); isSleepMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.sleepOff, color = Color.White.copy(alpha = 0.7f)) },
                                onClick = { viewModel.setSleepTimerMinutes(0); isSleepMenuExpanded = false }
                            )
                        }
                    }
                    IconButton(onClick = onOpenEqualizer) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Equalizer",
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            val discRotationEnabled by viewModel.discRotationEnabled.collectAsState()
            val detailsAndControls: @Composable (Modifier) -> Unit = { colModifier ->
                Column(
                    modifier = colModifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 楽曲名
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // アーティスト名 & アルバム名
                    val subText = if (album.isNotEmpty()) "$artist — $album" else artist
                    Text(
                        text = subText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 16.dp)
                    )

                    // シークバー
                    Slider(
                        value = progressFraction,
                        onValueChange = { frac ->
                            val targetMs = (frac * duration).toLong()
                            viewModel.musicController.seekTo(targetMs)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        thumb = {},
                        colors = SliderDefaults.colors(
                            activeTrackColor = MoriginalTheme.colors.accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.15f)
                        )
                    )

                    // 再生時間表示 (01:23 / 04:56)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(currentPosition),
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.5f),
                            fontFamily = MoriginalTheme.typography.caption.fontFamily
                        )
                        Text(
                            text = formatTime(duration),
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.5f),
                            fontFamily = MoriginalTheme.typography.caption.fontFamily
                        )
                    }

                    // Metro操作ボタン群
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // シャッフル
                        IconButton(
                            onClick = {
                                val currentSongs = viewModel.songsState.value
                                viewModel.playAll(currentSongs, shuffle = true)
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = "Shuffle",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // 前の曲
                        IconButton(
                            onClick = { viewModel.musicController.skipToPrevious() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // 再生 / 一時停止（メインボタン・アクセント背景）
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .shadow(elevation = 12.dp, shape = CircleShape)
                                .clip(CircleShape)
                                .background(MoriginalTheme.colors.accent)
                                .clickable {
                                    if (isPlaying) viewModel.musicController.pause()
                                    else viewModel.musicController.play()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        // 次の曲
                        IconButton(
                            onClick = { viewModel.musicController.skipToNext() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // リピート切り替え
                        IconButton(
                            onClick = { viewModel.musicController.toggleRepeatMode() },
                            modifier = Modifier.size(44.dp)
                        ) {
                            val repeatIcon = when (repeatMode) {
                                Player.REPEAT_MODE_ONE -> Icons.Filled.RepeatOne
                                else -> Icons.Filled.Repeat
                            }
                            val repeatTint = if (repeatMode == Player.REPEAT_MODE_OFF)
                                Color.White.copy(alpha = 0.4f) else MoriginalTheme.colors.accent
                            Icon(
                                imageVector = repeatIcon,
                                contentDescription = "Repeat",
                                tint = repeatTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (maxWidth > maxHeight) {
                    // 横画面：左にCD、右に曲名・シークバー・操作ボタンを横並びにしてCDが潰れないようにする
                    val landscapeDiscSize = (maxHeight - 20.dp).coerceIn(140.dp, 260.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            CompactDiscPlayer(
                                artworkUri = artworkUri,
                                title = title,
                                isPlaying = isPlaying,
                                spin = discRotationEnabled,
                                discSize = landscapeDiscSize
                            )
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Box(
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            detailsAndControls(Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    // 縦画面：中央にCD、下部に曲名・シークバー・操作ボタン
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            // 円盤は空いている高さ・幅に収める（最大 276dp）。
                            // 固定の 276dp のままだと、320×480 では「←」や曲名に重なっていた（T-0007）
                            val portraitDiscSize = (minOf(maxWidth, maxHeight) - 16.dp).coerceIn(120.dp, 276.dp)
                            CompactDiscPlayer(
                                artworkUri = artworkUri,
                                title = title,
                                isPlaying = isPlaying,
                                spin = discRotationEnabled,
                                discSize = portraitDiscSize
                            )
                        }
                        detailsAndControls(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * アルバムアートが円盤の全面に広がる美しいCD（コンパクトディスク）盤面。
 * 虹色のホログラフィック光沢反射と、透明なセンターハブリング、スピンドル穴を持つ。
 */
@Composable
fun CompactDiscPlayer(
    artworkUri: Uri?,
    title: String,
    isPlaying: Boolean,
    spin: Boolean = true,
    discSize: Dp = 276.dp,
    modifier: Modifier = Modifier,
    periodMillis: Int = 8000,
    playingRing: Dp = 4.dp,
    idleRing: Dp = 1.dp, // 0.dp なら縁を描かない
    shadow: Dp = 20.dp
) {
    // CDの回転（再生中は periodMillis で1回転）。設定の「CD を回す」で切り替える
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying, spin) {
        if (isPlaying && spin) rotation.spinForever(periodMillis = periodMillis)
    }

    // 横画面など高さが狭い場所でも楕円に潰れないよう aspectRatio(1f) で正円を保ち、
    // 中心のハブ穴の大きさも外径に対する比率で決める
    BoxWithConstraints(
        modifier = modifier
            .size(discSize)
            .aspectRatio(1f)
            .shadow(elevation = shadow, shape = CircleShape)
            .clip(CircleShape)
            .background(Color(0xFF141414))
            // 回っていなくても再生中と分かるよう、再生中は縁をアクセント色にする
            .then(
                // 幅 0 の border は細い線になるので、付けない
                if ((if (isPlaying) playingRing else idleRing) > 0.dp) {
                    Modifier.border(
                        width = if (isPlaying) playingRing else idleRing,
                        color = if (isPlaying) MoriginalTheme.colors.accent else Color.White.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                } else Modifier
            )
            .graphicsLayer { rotationZ = rotation.value },
        contentAlignment = Alignment.Center
    ) {
        val diameter = minOf(maxWidth, maxHeight)
        val hubSize = diameter * 0.275f
        val mirrorSize = diameter * 0.167f
        val spindleSize = diameter * 0.08f
        val initialFontSize = (diameter.value * 0.26f).sp

        // ① 円盤全体に広がるアルバムアートワーク
        if (artworkUri != null) {
            AsyncImage(
                model = artworkUri,
                contentDescription = "CD Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MoriginalTheme.colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title.take(1).uppercase(),
                    fontSize = initialFontSize,
                    fontWeight = FontWeight.W100,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // ② CD特有の虹色ホログラフィック光沢反射（プリズムハイライト）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension / 2

            // CD特有の2対の扇状スペクトル反射（プリズムハイライト）
            val rainbowBrush = Brush.sweepGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0x2800FFFF), // Cyan
                    Color(0x25FF00FF), // Magenta
                    Color(0x20FFFF00), // Yellow
                    Color.Transparent,
                    Color.Transparent,
                    Color(0x2800FFFF), // Cyan
                    Color(0x25FF00FF), // Magenta
                    Color(0x20FFFF00), // Yellow
                    Color.Transparent
                ),
                center = center
            )
            drawCircle(brush = rainbowBrush, radius = radius, center = center)

            // 外周の極細シルバーリング
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = (radius - 1.5.dp.toPx()).coerceAtLeast(1f),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // ③ CDの透明センターハブ（透明なポリカーボネート樹脂リング）
        Box(
            modifier = Modifier
                .size(hubSize)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.82f))
                .border(width = 1.5.dp, color = Color.White.copy(alpha = 0.4f), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // クランピング・ミラーバンド（内側の金属反射リング）
            Box(
                modifier = Modifier
                    .size(mirrorSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF555555), Color(0xFF222222), Color(0xFF777777))
                        )
                    )
                    .border(width = 1.dp, color = Color.White.copy(alpha = 0.35f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // ④ センタースピンドル穴（中央の貫通穴）
                Box(
                    modifier = Modifier
                        .size(spindleSize)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(width = 1.dp, color = Color.White.copy(alpha = 0.5f), shape = CircleShape)
                )
            }
        }
    }
}

/**
 * 中心 ([cx], [cy]) に、一辺 [px] の正方形として置く。
 * 画面からはみ出す大きさでも、縮んだりずれたりしない。
 */
internal fun Modifier.centeredAt(cx: Float, cy: Float, px: Int): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints.fixed(px, px))
    layout(0, 0) { placeable.place((cx - px / 2f).roundToInt(), (cy - px / 2f).roundToInt()) }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0L)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
