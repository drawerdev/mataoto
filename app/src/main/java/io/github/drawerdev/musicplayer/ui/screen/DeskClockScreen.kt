package io.github.drawerdev.musicplayer.ui.screen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.setKeepScreenOn
import io.github.drawerdev.musicplayer.ui.JapaneseStrings
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val CONTROLS_HIDE_MILLIS = 4_000L
private const val NIGHT_BRIGHTNESS = 0.15f
private const val DIGIT_EM = 0.714f // Open Sans の数字の高さ

/** 画面に出している時刻。値が同じなら描き直さない。 */
private data class DeskTime(val minute: Long, val clock: String, val ampm: String, val date: String)

/**
 * 机に置いて眺めるための卓上画面。下（横向きは右）から大きな CD が昇り、その縁の弧が再生の進み。
 *
 * 操作は触ると 4 秒出る。夜の表示は黒地に暗い文字で、画面も暗くする。
 * 大きさと位置は [solveDeskGeometry] で計算する。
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
    // 再生位置は描画と経過時間の表示の中でだけ読む
    val position = viewModel.musicController.currentPosition.collectAsState()
    val duration = viewModel.musicController.duration.collectAsState()
    val discRotationEnabled by viewModel.discRotationEnabled.collectAsState()
    val songs by viewModel.sortedSongs.collectAsState()
    val night by viewModel.deskClockNight.collectAsState()

    // 置き時計を開いている間は常に画面をつけたままにする
    DisposableEffect(activity) {
        activity?.setKeepScreenOn(true)
        onDispose { activity?.setKeepScreenOn(false) }
    }

    // 夜の表示の間だけ画面を暗くし、やめるときは入る前の値に戻す
    DisposableEffect(activity, night) {
        val window = if (night) activity?.window else null
        val previous = window?.attributes?.screenBrightness
        window?.let { it.attributes = it.attributes.apply { screenBrightness = NIGHT_BRIGHTNESS } }
        onDispose {
            if (window != null && previous != null) {
                window.attributes = window.attributes.apply { screenBrightness = previous }
            }
        }
    }

    // 1 秒ごとに見る。分・時刻の形式・タイムゾーンが変わったときだけ描き直される
    var time by remember(japanese) { mutableStateOf(readDeskTime(context, japanese)) }
    var battery by remember { mutableStateOf(readClockBattery(context)) }
    LaunchedEffect(japanese) {
        var tick = 0
        while (true) {
            time = readDeskTime(context, japanese)
            if (tick % 10 == 0) battery = readClockBattery(context)
            tick++
            delay(1_000L - (System.currentTimeMillis() % 1_000L))
        }
    }

    // 画面読み上げのタッチガイドが有効な間は、操作をいつも出す
    val accessibility = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    var exploring by remember { mutableStateOf(accessibility?.isTouchExplorationEnabled == true) }
    DisposableEffect(accessibility) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { exploring = it }
        accessibility?.addTouchExplorationStateChangeListener(listener)
        exploring = accessibility?.isTouchExplorationEnabled == true
        onDispose { accessibility?.removeTouchExplorationStateChangeListener(listener) }
    }

    var awake by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var touches by remember { mutableIntStateOf(0) }
    LaunchedEffect(awake, pressed, touches) {
        if (awake && !pressed) {
            delay(CONTROLS_HIDE_MILLIS)
            awake = false
        }
    }
    val controls = awake || exploring
    val controlsAlpha = animateFloatAsState(
        targetValue = if (controls) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "deskClockControlsAlpha"
    )

    val item = currentMediaItem
    val hasSong = item != null
    val metadata = item?.mediaMetadata
    val title = metadata?.title?.toString() ?: strings.nothingPlaying
    val artist = metadata?.artist?.toString().orEmpty()

    val accent = MoriginalTheme.colors.accent
    val dayBackground: Brush = deepTealGlow()
    val dim = Color.White.copy(alpha = 0.3f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(if (night) Modifier.background(Color.Black) else Modifier.background(dayBackground))
            // 指が触れたかを見るだけ（消費しない）。離すたびに 4 秒を数え直す
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    do {
                        val down = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
                    } while (down)
                    pressed = false
                    touches++
                }
            },
        contentAlignment = AbsoluteAlignment.TopLeft
    ) {
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val insetLeft = WindowInsets.navigationBars.getLeft(density, layoutDirection)
        val insetRight = WindowInsets.navigationBars.getRight(density, layoutDirection)
        val insetBottom = WindowInsets.navigationBars.getBottom(density)
        val statusBar = WindowInsets.statusBars.getTop(density)
        val w = (constraints.maxWidth - insetLeft - insetRight).toFloat()
        val h = (constraints.maxHeight - insetBottom).toFloat()
        val x0 = insetLeft.toFloat()
        fun dp(value: Float) = value * density.density

        // 文字は px で決めて sp に直すので、端末の文字の拡大は二重にかからない
        val base = LocalTextStyle.current
        val regular = base.copy(fontWeight = FontWeight.Normal)
        val light = base.copy(fontWeight = FontWeight.W300)
        val clockStyle = light.copy(
            fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
            letterSpacing = (-0.045).em
        )
        fun TextStyle.sized(px: Float) = copy(fontSize = with(density) { px.toSp() })

        val measurer = rememberTextMeasurer()
        fun measure(text: String, style: TextStyle, px: Float) =
            measurer.measure(text, style.sized(px), softWrap = false, maxLines = 1)

        // 100px で測って、大きさの計算に渡す
        val clockEm = remember(clockStyle, density) { measure("00:00", clockStyle, 100f).size.width / 100f }
        val ampmEm = remember(regular, density) {
            max(measure("AM", regular, 100f).size.width, measure("PM", regular, 100f).size.width) / 100f
        }
        val lineEm = remember(light, density) { measure("Ag", light, 100f).size.height / 100f }
        val titleEm = remember(title, light, density) { measure(title, light, 100f).size.width / 100f }
        val input = DeskGeometryInput(
            w = w,
            h = h,
            density = density.density,
            scaledDensity = density.density * density.fontScale,
            statusBar = statusBar.toFloat(),
            margin = with(density) { MetroSpacing.pageMargin.toPx() },
            compact = MoriginalTheme.isCompact,
            ampm = time.ampm.isNotEmpty(),
            clockEm = clockEm,
            digitEm = DIGIT_EM,
            ampmEm = ampmEm,
            lineEm = lineEm,
            titleEm = titleEm
        )
        val g = remember(input) { solveDeskGeometry(input) }
        val m = input.margin

        val (shiftX, shiftY) = deskShiftDp(time.minute)
        // 背景のほかは、まとめてずらす
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(dp(shiftX.toFloat()).roundToInt(), dp(shiftY.toFloat()).roundToInt()) },
            contentAlignment = AbsoluteAlignment.TopLeft
        ) {
            if (!night) {
                val discPx = g.d.roundToInt()
                CompactDiscPlayer(
                    artworkUri = metadata?.artworkUri,
                    title = title,
                    isPlaying = isPlaying && hasSong,
                    spin = discRotationEnabled && hasSong,
                    discSize = with(density) { discPx.toDp() },
                    modifier = Modifier
                        .clearAndSetSemantics { }
                        .centeredAt(x0 + g.cx, g.cy, discPx),
                    playingRing = 0.dp,
                    idleRing = 0.dp
                )
            }

            // CD の縁の弧。縦は左から右、横は下から上へ満ちる
            val arcColor = when {
                night -> accent.copy(alpha = 0.45f)
                isPlaying -> accent
                else -> Color.White.copy(alpha = 0.35f)
            }
            val restColor = Color.White.copy(alpha = if (night) 0.07f else 0.14f)
            Canvas(Modifier.fillMaxSize()) {
                val total = duration.value
                val fraction =
                    if (hasSong && total > 0L) (position.value.toFloat() / total).coerceIn(0f, 1f) else 0f
                val start = (if (g.landscape) 180f else 270f) - g.halfAngle
                val sweep = g.halfAngle * 2f
                val done = sweep * fraction
                val topLeft = Offset(x0 + g.cx - g.r, g.cy - g.r)
                val arcSize = Size(g.r * 2f, g.r * 2f)
                val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Butt)
                drawArc(arcColor, start, done, false, topLeft, arcSize, style = stroke)
                drawArc(restColor, start + done, sweep - done, false, topLeft, arcSize, style = stroke)
            }

            // 日付と電池。操作が出ている間は、戻る矢印と月の印をよける
            var batteryText = battery?.let { "${it.first}%" }.orEmpty()
            var batteryWidth =
                if (batteryText.isEmpty()) 0f else measure(batteryText, regular, g.datePx).size.width.toFloat()
            var dateRight = g.dateRight
            if (controls) {
                // 横は日付の並びに月の印を置くので、その分をあける
                dateRight = if (g.landscape) g.dateRight - dp(40f) else min(dateRight, w - dp(48f))
            }
            val dateX = m + if (controls) dp(32f) else 0f
            var dateMax =
                max(0f, dateRight - dateX - batteryWidth - dp(if (g.landscape) 16f else 8f))
            val dateMeasured = measure(time.date, regular, g.datePx)
            // 小さい画面の横向きで日付が入らないときは、操作が出ている間だけ電池を隠す
            if (g.landscape && controls && dateMeasured.size.width > dateMax) {
                batteryText = ""
                batteryWidth = 0f
                dateMax = max(0f, dateRight - dateX)
            }
            var datePx = g.datePx
            if (dateMeasured.size.width > dateMax) {
                datePx = max(dp(10f), g.datePx * dateMax / dateMeasured.size.width)
            }
            val dateBaseline = g.dateTop + dateMeasured.firstBaseline
            val dateShownWidth = min(measure(time.date, regular, datePx).size.width.toFloat(), dateMax)
            val batteryX =
                if (g.landscape) dateX + dateShownWidth + dp(16f) else dateRight - batteryWidth
            Text(
                text = time.date,
                style = regular.sized(datePx),
                color = if (night) dim else accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .baselineAt(x0 + dateX, dateBaseline)
                    .widthIn(max = with(density) { dateMax.toDp() })
            )
            Text(
                text = batteryText,
                style = regular.sized(g.datePx),
                color = when {
                    night -> dim
                    battery?.second == true -> accent
                    else -> Color.White.copy(alpha = 0.55f)
                },
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.baselineAt(x0 + batteryX, dateBaseline)
            )

            // 時計。数字の下端（ベースライン）を clockBottom に合わせる
            val clockColor = Color.White.copy(alpha = if (night) 0.45f else 0.96f)
            Row(modifier = Modifier.baselineAt(x0 + m, g.clockBottom)) {
                Text(
                    text = time.clock,
                    style = clockStyle.sized(g.clockPx),
                    color = clockColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline()
                )
                if (time.ampm.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = time.ampm,
                        style = regular.sized(g.ampmPx),
                        color = clockColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }

            // 経過時間はアーティストの下。弧や画面の端に当たるときはアーティストの行の右端
            val timeStyle = regular.sized(13f * g.textScale)
            val total = duration.value
            val longest = "${formatDeskDuration(total)} / ${formatDeskDuration(total)}"
            val timeSize = measure(longest, regular, 13f * g.textScale)
            var timeLimit = h - dp(if (g.landscape) 4f else 0f)
            if (!g.landscape) {
                val dx = min(m + timeSize.size.width, g.cx) - g.cx
                timeLimit = g.cy - sqrt(max(0f, g.r * g.r - dx * dx)) - dp(4f)
            }
            val timeOnArtistRow = g.artistBottom + timeSize.size.height > timeLimit
            val artistMax = if (timeOnArtistRow && controls && hasSong) {
                max(0f, g.textWidth - timeSize.size.width - dp(8f))
            } else {
                g.textWidth
            }

            // 曲名とアーティスト。押すと再生画面（曲が無いときはシャッフル再生）
            Box(
                modifier = Modifier
                    .topLeftAt(x0 + m, g.titleTop)
                    .size(
                        with(density) { g.textWidth.coerceAtLeast(0f).toDp() },
                        with(density) { (g.artistBottom - g.titleTop).coerceAtLeast(0f).toDp() }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = if (hasSong) strings.openNowPlaying else strings.play
                    ) {
                        if (hasSong) onOpenPlayer()
                        else viewModel.playAll(songs, shuffle = true)
                    },
                contentAlignment = AbsoluteAlignment.TopLeft
            ) {
                Text(
                    text = title,
                    style = light.sized(g.titlePx),
                    color = if (night) dim else Color.White,
                    maxLines = g.titleLines,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = artist,
                    style = regular.sized(g.artistPx),
                    color = if (night) dim else Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .topLeftAt(0f, g.artistTop - g.titleTop)
                        .widthIn(max = with(density) { artistMax.toDp() })
                )
            }

            // 操作
            if (controls || controlsAlpha.value > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = controlsAlpha.value },
                    contentAlignment = AbsoluteAlignment.TopLeft
                ) {
                    if (hasSong) {
                        ElapsedTime(
                            position = position,
                            duration = duration,
                            style = timeStyle,
                            color = if (night) dim else Color.White.copy(alpha = 0.6f),
                            modifier = if (timeOnArtistRow) {
                                // アーティストの行とベースラインをそろえる
                                Modifier.baselineAt(
                                    x0 + m + g.textWidth - timeSize.size.width,
                                    g.artistTop + measure("Ag", regular, g.artistPx).firstBaseline
                                )
                            } else {
                                Modifier.topLeftAt(x0 + m, g.artistBottom)
                            }
                        )
                    }

                    val small = dp(40f).roundToInt()
                    val large = dp(64f).roundToInt()
                    val rowY = max(dp(20f), (g.dateTop + g.dateBottom) * 0.5f)
                    DeskButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        label = strings.back,
                        iconSize = 24,
                        onClick = onBack,
                        modifier = Modifier.centeredAt(x0 + m + dp(10f), rowY, small)
                    )
                    DeskButton(
                        icon = Icons.Filled.DarkMode,
                        label = strings.nightMode,
                        iconSize = 24,
                        tint = if (night) accent else Color.White,
                        onClick = { viewModel.saveDeskClockNight(!night) },
                        // 横は日付・電池の右隣り
                        modifier = Modifier.centeredAt(
                            x0 + if (!g.landscape) w - dp(24f)
                            else dp(20f) +
                                if (batteryText.isEmpty()) dateX + dateShownWidth
                                else batteryX + batteryWidth,
                            rowY,
                            small
                        )
                    )

                    // 縦は横並び。横は CD の中心が右端に近いので縦に並べる
                    val playX: Float
                    val playY: Float
                    val gapX: Float
                    val gapY: Float
                    if (g.landscape) {
                        playX = x0 + g.cx
                        playY = g.cy
                        gapX = 0f
                        gapY = g.controlGap
                    } else {
                        playX = x0 + g.cx
                        playY = min(g.cy, h - dp(40f))
                        gapX = g.controlGap
                        gapY = 0f
                    }
                    val scrim = Color.Black.copy(alpha = 0.55f)
                    DeskButton(
                        icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        label = if (isPlaying) strings.pause else strings.play,
                        iconSize = 48,
                        tint = accent,
                        background = scrim,
                        onClick = {
                            if (!hasSong) viewModel.playAll(songs, shuffle = true)
                            else if (isPlaying) viewModel.musicController.pause()
                            else viewModel.musicController.play()
                        },
                        modifier = Modifier.centeredAt(playX, playY, large)
                    )
                    if (hasSong) {
                        DeskButton(
                            icon = Icons.Filled.SkipPrevious,
                            label = strings.previousTrack,
                            iconSize = 48,
                            background = scrim,
                            onClick = { viewModel.musicController.skipToPrevious() },
                            modifier = Modifier.centeredAt(playX - gapX, playY - gapY, large)
                        )
                        DeskButton(
                            icon = Icons.Filled.SkipNext,
                            label = strings.nextTrack,
                            iconSize = 48,
                            background = scrim,
                            onClick = { viewModel.musicController.skipToNext() },
                            modifier = Modifier.centeredAt(playX + gapX, playY + gapY, large)
                        )
                    }
                }
            }
        }

        // 操作が隠れているとき、最初の指は操作を出すだけ。下の物は押さない
        if (!controls) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown().consume()
                            awake = true
                        }
                    }
            )
        }
    }
}

@Composable
private fun ElapsedTime(
    position: State<Long>,
    duration: State<Long>,
    style: TextStyle,
    color: Color,
    modifier: Modifier
) {
    val total = duration.value
    val now = if (total > 0L) position.value.coerceAtMost(total) else position.value
    Text(
        text = "${formatDeskDuration(now)} / ${formatDeskDuration(total)}",
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

@Composable
private fun DeskButton(
    icon: ImageVector,
    label: String,
    iconSize: Int,
    onClick: () -> Unit,
    modifier: Modifier,
    tint: Color = Color.White,
    background: Color = Color.Transparent
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize.dp))
    }
}

/** 左上を ([x], [y]) に置く。 */
private fun Modifier.topLeftAt(x: Float, y: Float): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.place(x.roundToInt(), y.roundToInt()) }
}

/** 左端を [x]、文字のベースラインを [baseline] に置く。 */
private fun Modifier.baselineAt(x: Float, baseline: Float): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    val own = placeable[FirstBaseline]
    layout(0, 0) { placeable.place(x.roundToInt(), baseline.roundToInt() - own) }
}

private fun formatDeskDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

private fun readDeskTime(context: Context, japanese: Boolean): DeskTime {
    val millis = System.currentTimeMillis()
    val now = Date(millis)
    val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    return DeskTime(
        minute = millis / 60_000L,
        clock = SimpleDateFormat(if (is24Hour) "H:mm" else "h:mm", Locale.getDefault()).format(now),
        ampm = if (is24Hour) "" else SimpleDateFormat("a", Locale.US).format(now).uppercase(Locale.US),
        date = if (japanese) {
            SimpleDateFormat("yyyy.MM.dd EEEE", Locale.JAPANESE).format(now)
        } else {
            SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(now).uppercase(Locale.US)
        }
    )
}

private fun readClockBattery(context: Context): Pair<Int, Boolean>? {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return (level * 100 / scale) to charging
}
