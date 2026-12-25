package io.github.drawerdev.musicplayer.core.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

/**
 * アニメーションを有効にするか。設定画面から切り替える。
 * 旧端末で重い場合にまとめて切れるよう、CompositionLocal で配る。
 */
val LocalMetroAnimations = staticCompositionLocalOf { true }

/**
 * Windows Phone の「タイルが押した方向に傾く」動き。
 *
 * 触れた位置から傾き角を決め、離すと戻る。graphicsLayer の変形だけなので
 * レイアウトの再計算は発生せず、旧端末でもほぼ無料。
 */
fun Modifier.metroTilt(
    maxTiltDegrees: Float = 8f,
    pressScale: Float = 0.98f
): Modifier = composed {
    if (!LocalMetroAnimations.current) return@composed this

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var press by remember { mutableStateOf<Offset?>(null) }

    val pressed = press
    val targetRotX = if (pressed != null && boxSize.height > 0) {
        ((pressed.y / boxSize.height) - 0.5f) * -2f * maxTiltDegrees
    } else 0f
    val targetRotY = if (pressed != null && boxSize.width > 0) {
        ((pressed.x / boxSize.width) - 0.5f) * 2f * maxTiltDegrees
    } else 0f

    val rotX by animateFloatAsState(targetRotX, tween(130, easing = FastOutSlowInEasing), label = "metroTiltX")
    val rotY by animateFloatAsState(targetRotY, tween(130, easing = FastOutSlowInEasing), label = "metroTiltY")
    val scale by animateFloatAsState(
        if (pressed != null) pressScale else 1f,
        tween(130, easing = FastOutSlowInEasing),
        label = "metroTiltScale"
    )

    this
        .onSizeChanged { boxSize = it }
        .graphicsLayer {
            rotationX = rotX
            rotationY = rotY
            scaleX = scale
            scaleY = scale
            cameraDistance = 16f * density
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    // イベントは消費しない。上に載っている clickable はそのまま動く。
                    val down = awaitFirstDown(requireUnconsumed = false)
                    press = down.position
                    waitForUpOrCancellation()
                    press = null
                }
            }
        }
}

/** 入場の行ごとの遅れ。長いリストで待たされないよう [ENTER_MAX_STEPS] で頭打ちにする。 */
private const val ENTER_STAGGER_MS = 30
private const val ENTER_MAX_STEPS = 9
private const val ENTER_DURATION_MS = 200

/** いちばん遅い行が出終わるまでの時間 */
private const val ENTER_TOTAL_MS = ENTER_MAX_STEPS * ENTER_STAGGER_MS + ENTER_DURATION_MS

/** ページの入場の時計（見え始めてからのミリ秒）。配られていないところでは行が自分で動きを持つ。 */
val LocalMetroEnterClock = staticCompositionLocalOf<State<Float>?> { null }

/** 見え始めてから [elapsedMs] 経ったときの、[index] 番目の行の出具合（0〜1）。 */
fun metroEnterProgress(elapsedMs: Float, index: Int): Float {
    val delayMs = index.coerceIn(0, ENTER_MAX_STEPS) * ENTER_STAGGER_MS
    return FastOutSlowInEasing.transform(((elapsedMs - delayMs) / ENTER_DURATION_MS).coerceIn(0f, 1f))
}

/**
 * ページごとに 1 つ持つ入場の時計。ページは捨てずに持つので、行の LaunchedEffect では
 * 見えないうちに動き終わってしまう。見え始めるたびに最初から進める。
 */
@Composable
fun rememberMetroEnterClock(visible: () -> Boolean): State<Float> {
    val animations = LocalMetroAnimations.current
    val clock = remember(animations) { mutableFloatStateOf(if (animations) 0f else ENTER_TOTAL_MS.toFloat()) }
    val currentVisible by rememberUpdatedState(visible)
    if (animations) {
        LaunchedEffect(clock) {
            snapshotFlow { currentVisible() }.collectLatest { shown ->
                // 見えなくなった時点で戻す。次に見えた最初のコマで、出終わった形が出ないように
                clock.floatValue = 0f
                if (shown) {
                    animate(0f, ENTER_TOTAL_MS.toFloat(), animationSpec = tween(ENTER_TOTAL_MS, easing = LinearEasing)) { value, _ ->
                        clock.floatValue = value
                    }
                }
            }
        }
    }
    return clock
}

/**
 * リスト項目が下からすっと現れる動き（WPのスタガード表示）。
 * index に応じて開始を少しずつ遅らせる。長いリストで待たされないよう遅延は頭打ちにする。
 */
fun Modifier.metroEnter(index: Int): Modifier = composed {
    if (!LocalMetroAnimations.current) return@composed this

    // ページの時計があれば描画の段階で読むだけにする。行ごとの状態も組み直しも要らない
    val clock = LocalMetroEnterClock.current
    if (clock != null) {
        return@composed this.graphicsLayer {
            val progress = metroEnterProgress(clock.value, index)
            alpha = progress
            translationY = (1f - progress) * 32.dp.toPx()
        }
    }

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceIn(0, ENTER_MAX_STEPS)) * ENTER_STAGGER_MS.toLong())
        shown = true
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(ENTER_DURATION_MS, easing = FastOutSlowInEasing),
        label = "metroEnter"
    )

    this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 32.dp.toPx()
    }
}

/**
 * ピボット（タブ）切り替えのターンスタイル。
 * ページのスワイプ量に応じて、進行方向側の辺を軸にY軸回転しながら薄くなる。
 *
 * @param pageOffset 表示中ページから見たそのページのずれ（0 = 中央、±1 = 隣）。描画フェーズで読むためラムダで受ける。
 */
fun Modifier.metroTurnstile(pageOffset: () -> Float): Modifier = composed {
    if (!LocalMetroAnimations.current) return@composed this

    this.graphicsLayer {
        val clamped = pageOffset().coerceIn(-1f, 1f)
        rotationY = clamped * -28f
        // 隣で待っているページは描かない。傾けたページの端が、画面の端からのぞいて見えるため
        alpha = if (abs(clamped) >= 0.998f) 0f else 1f - abs(clamped) * 0.55f
        transformOrigin = TransformOrigin(if (clamped > 0f) 0f else 1f, 0.5f)
        cameraDistance = 24f * density
    }
}

fun Modifier.metroTurnstile(pageOffset: Float): Modifier = metroTurnstile { pageOffset }
