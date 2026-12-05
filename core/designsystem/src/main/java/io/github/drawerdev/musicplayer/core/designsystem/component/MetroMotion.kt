package io.github.drawerdev.musicplayer.core.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

/**
 * リスト項目が下からすっと現れる動き（WPのスタガード表示）。
 * index に応じて開始を少しずつ遅らせる。長いリストで待たされないよう遅延は頭打ちにする。
 */
fun Modifier.metroEnter(index: Int): Modifier = composed {
    if (!LocalMetroAnimations.current) return@composed this

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceIn(0, 9)) * 30L)
        shown = true
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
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
        alpha = 1f - abs(clamped) * 0.55f
        transformOrigin = TransformOrigin(if (clamped > 0f) 0f else 1f, 0.5f)
        cameraDistance = 24f * density
    }
}

fun Modifier.metroTurnstile(pageOffset: Float): Modifier = metroTurnstile { pageOffset }
