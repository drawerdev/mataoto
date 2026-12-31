package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import androidx.compose.ui.MotionDurationScale

private val BAND_COLOR = Color(0xFF0B1313)
private val BAND_PRESSED_COLOR = Color(0xFF162222)
private val CAPSULE_RADIUS = 28.dp

/**
 * 全画面共通のミニプレーヤー。画面の下に浮く角丸のカプセルと CD。
 *
 * カプセル（と、その右の CD の下）を押すと再生画面、横にはじくと前の曲・次の曲。
 * 「小」の CD はカプセルの中に収まる。それより大きい CD は右端で切れてのぞき、
 * カプセルの上へ 0.1d はみ出す。はみ出した高さの部分は後ろの一覧に触れる。
 * 左と下のすき間・ナビゲーションバーの分はこの中で空け、触っても何もしない。
 */
@Composable
fun GlobalPlayerControlsFab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onOpenPlayer: (() -> Unit)? = null
) {
    val isPlaying by viewModel.musicController.isPlaying.collectAsState()
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val discRotationEnabled by viewModel.discRotationEnabled.collectAsState()
    // 再生位置は描画の中でだけ読む（毎秒の再コンポーズを起こさない）
    val position = viewModel.musicController.currentPosition.collectAsState()
    val duration = viewModel.musicController.duration.collectAsState()

    // 曲が無いときは何も出さない
    val item = currentMediaItem ?: return
    val title = item.mediaMetadata.title?.toString().orEmpty()
    val artist = item.mediaMetadata.artist?.toString().orEmpty()

    val strings = LocalStrings.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val navigationBars = WindowInsets.navigationBars
    val bottomInset = with(density) { navigationBars.getBottom(this).toDp() }
    val leftInset = with(density) { navigationBars.getLeft(this, layoutDirection).toDp() }
    val rightInset = with(density) { navigationBars.getRight(this, layoutDirection).toDp() }

    val discSize = LocalMiniPlayerDiscSize.current
    val bandTop = miniDiscOverhang(discSize)
    val accent = MoriginalTheme.colors.accent
    val pageMargin = MetroSpacing.pageMargin
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    // はじく: 文字だけ指に少し付いてきて、離すと戻る
    val shift = remember { Animatable(0f) }
    val dragged = remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val maxShift = with(density) { 40.dp.toPx() }
    val flingDistance = with(density) { 56.dp.toPx() }
    val flingVelocity = with(density) { 400.dp.toPx() }
    val dragState = rememberDraggableState { delta ->
        dragged.floatValue += delta
        val target = (dragged.floatValue * 0.35f).coerceIn(-maxShift, maxShift)
        scope.launch { shift.snapTo(target) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(bandTop + MINI_PLAYER_BAND_HEIGHT + MINI_PLAYER_BOTTOM_GAP + bottomInset),
        contentAlignment = AbsoluteAlignment.TopLeft
    ) {
        val sideGap = miniPlayerSideGap(pageMargin)
        val textInset = miniPlayerTextInset(pageMargin)
        val bandLeft = leftInset + sideGap
        val bandWidth = (maxWidth - leftInset - rightInset - sideGap * 2).coerceAtLeast(0.dp)
        val capsule = RoundedCornerShape(CAPSULE_RADIUS)

        Box(
            Modifier
                .absoluteOffset(x = bandLeft, y = bandTop)
                .width(bandWidth)
                .height(MINI_PLAYER_BAND_HEIGHT)
                .background(
                    (if (pressed) BAND_PRESSED_COLOR else BAND_COLOR).copy(alpha = 0.92f),
                    capsule
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), capsule)
        )
        // カプセルの左のすき間と、下（すき間とナビゲーションバーの後ろ）は、触っても何もしない
        Box(
            Modifier
                .absoluteOffset(y = bandTop)
                .width(bandLeft)
                .height(MINI_PLAYER_BAND_HEIGHT)
                .pointerInput(Unit) { detectTapGestures { } }
        )
        Box(
            Modifier
                .offset(y = bandTop + MINI_PLAYER_BAND_HEIGHT)
                .fillMaxWidth()
                .height(MINI_PLAYER_BOTTOM_GAP + bottomInset)
                .pointerInput(Unit) { detectTapGestures { } }
        )

        val buttonsStart = maxWidth - rightInset - miniDiscLeftFromEnd(discSize, sideGap) - 96.dp
        val textStart = bandLeft + textInset
        val textWidth = (buttonsStart - 4.dp - textStart).coerceAtLeast(0.dp)

        Box(
            modifier = Modifier
                .absoluteOffset(x = bandLeft, y = bandTop)
                // 右は画面の端まで（カプセルの右へ出る CD の分も押せるように）
                .width((maxWidth - bandLeft).coerceAtLeast(0.dp))
                .height(MINI_PLAYER_BAND_HEIGHT)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClickLabel = strings.openNowPlaying
                ) { onOpenPlayer?.invoke() }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(strings.previousTrack) {
                            viewModel.musicController.skipToPrevious()
                            true
                        }
                    )
                }
                // 縦に払った指は「押した」にしない（遊びを超えたところで押すのを取り消す）
                .draggable(
                    state = rememberDraggableState { },
                    orientation = Orientation.Vertical
                )
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = { dragged.floatValue = 0f },
                    onDragStopped = { velocity ->
                        val total = dragged.floatValue
                        // 指の動きには、ドラッグと分かるまでの遊びの分も含める
                        val distance = abs(total) + touchSlop
                        if (total != 0f &&
                            (distance >= flingDistance || (abs(velocity) >= flingVelocity && velocity * total > 0f))
                        ) {
                            if (total > 0f) viewModel.musicController.skipToPrevious()
                            else viewModel.musicController.skipToNext()
                        }
                        scope.launch { shift.animateTo(0f, tween(180)) }
                    }
                )
                .drawBehind {
                    val total = duration.value
                    val fraction = if (total > 0L) (position.value.toFloat() / total).coerceIn(0f, 1f) else 0f
                    // カプセルの上の辺: 左の角丸の先から、CD の縁と交わる所（CD が中に収まるときは右の角丸の手前）まで
                    val start = CAPSULE_RADIUS.toPx()
                    val endGap = miniProgressEndFromEnd(discSize, sideGap, CAPSULE_RADIUS)
                    val end = (maxWidth - rightInset - endGap - bandLeft).toPx()
                    val length = (end - start).coerceAtLeast(0f)
                    val done = length * fraction
                    val line = 2.dp.toPx()
                    drawRect(accent, topLeft = Offset(start, 0f), size = Size(done, line))
                    drawRect(
                        Color.White.copy(alpha = 0.14f),
                        topLeft = Offset(start + done, 0f),
                        size = Size(length - done, line)
                    )
                },
            contentAlignment = AbsoluteAlignment.TopLeft
        ) {
            // 64dp に必ず入るよう、文字の拡大が大きいときは上限を置く
            val titleSize = with(density) { minOf(16.sp.toPx(), 21.dp.toPx()).toSp() }
            val artistSize = with(density) { minOf(12.sp.toPx(), 16.dp.toPx()).toSp() }
            Box(
                modifier = Modifier
                    .absoluteOffset(x = textInset)
                    .width(textWidth)
                    .fillMaxHeight()
                    .clipToBounds(),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    modifier = Modifier.graphicsLayer { translationX = shift.value },
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title.ifEmpty { "Mataoto" },
                        color = Color.White,
                        fontSize = titleSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (artist.isNotEmpty()) {
                        Text(
                            text = artist,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = artistSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val buttonTop = (MINI_PLAYER_BAND_HEIGHT - 48.dp) / 2
            MiniButton(
                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                label = if (isPlaying) strings.pause else strings.play,
                tint = accent,
                x = buttonsStart - bandLeft,
                y = buttonTop
            ) {
                if (isPlaying) viewModel.musicController.pause()
                else viewModel.musicController.play()
            }
            MiniButton(
                icon = Icons.Filled.SkipNext,
                label = strings.nextTrack,
                tint = Color.White,
                x = buttonsStart - bandLeft + 48.dp,
                y = buttonTop
            ) { viewModel.musicController.skipToNext() }
        }

        // CD（小はカプセルの中、ほかは右端からのぞく）。押した指は下の帯に届くので、ここには clickable を付けない
        val discPx = with(density) { discSize.roundToPx() }
        val centerX = with(density) { (maxWidth - rightInset - miniDiscCenterFromEnd(discSize, sideGap)).toPx() }
        val centerY = with(density) { (bandTop + miniDiscCenterFromBandTop(discSize)).toPx() }
        CompactDiscPlayer(
            artworkUri = item.mediaMetadata.artworkUri,
            title = title,
            isPlaying = isPlaying,
            spin = discRotationEnabled,
            discSize = with(density) { discPx.toDp() },
            modifier = Modifier
                .clearAndSetSemantics { }
                .centeredAt(centerX, centerY, discPx),
            periodMillis = 9000,
            playingRing = 2.dp,
            idleRing = 1.dp,
            shadow = 6.dp
        )
    }
}

@Composable
private fun MiniButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    x: Dp,
    y: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .absoluteOffset(x = x, y = y)
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
    }
}

/**
 * 円盤を一定の速さで回し続ける。
 * 端末の設定でアニメーションが切られている（速度 0）と 1 回転が一瞬で終わり、止まって見えたまま
 * 毎フレーム空回りするだけになる。そのときは端末の設定に従って回さない。
 * 再生中かどうかは、回転ではなく円盤の縁の色で示す。
 */
internal suspend fun Animatable<Float, AnimationVector1D>.spinForever(periodMillis: Int) {
    if ((coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f) == 0f) return
    while (true) {
        animateTo(
            targetValue = value + 360f,
            animationSpec = tween(durationMillis = periodMillis, easing = LinearEasing)
        )
    }
}
