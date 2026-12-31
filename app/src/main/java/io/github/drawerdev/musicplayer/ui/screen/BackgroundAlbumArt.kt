package io.github.drawerdev.musicplayer.ui.screen

import android.content.Context
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import io.github.drawerdev.musicplayer.ui.MainViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** 再生停止からランダム切り替えを再開するまでの待ち時間 */
private const val RESUME_ROTATION_DELAY_MS = 3_000L

/** ぼかし0のときのデコードサイズ（px）。全画面等倍で読むと旧機で重いので元から落としてある。 */
private const val MAX_DECODE_SIZE = 480

/** ぼかすときのデコードサイズ（px）。どうせ 96px に縮めるので小さく読む。 */
private const val BLUR_DECODE_SIZE = 256

/** 画像が切り替わるときの時間。切り替え間隔の設定に関係なく一定（短い間隔でも速くしない）。 */
private const val ART_CROSSFADE_MS = 3_000

/**
 * 先読みと表示で同じ内容の要求にする（メモリキャッシュに当たるように）。
 * scale と precision は、AsyncImage が Crop のときに補う値と合わせて明示する。
 */
private fun artRequest(context: Context, uri: Uri, decodeSize: Int, blurRadius: Int): ImageRequest =
    ImageRequest.Builder(context)
        .data(uri)
        .size(decodeSize)
        .scale(Scale.FILL)
        .precision(Precision.INEXACT)
        .apply { if (blurRadius > 0) transformations(BlurTransformation(blurRadius)) }
        .crossfade(false)
        .build()

/**
 * 端末内のアルバムアートを背景にうっすら表示する。
 *
 * - 再生中はその曲のアートを固定表示
 * - 停止すると3秒後にランダム切り替えを再開
 * - 切り替え間隔・ぼかし・明るさは設定画面から調整できる
 *
 * ぼかしは [BlurTransformation] で CPU でかける。Modifier.blur は Android 12 以降でしか
 * 働かず、縮めて引き伸ばすだけの方法は、ほかの画面で大きく読み込んだ画像がメモリから
 * 使い回されると効かなかったため。
 */
@Composable
fun BackgroundAlbumArt(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val enabled by viewModel.backgroundArtEnabled.collectAsState()
    if (!enabled) return

    val songs by viewModel.songsState.collectAsState()
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val isPlaying by viewModel.musicController.isPlaying.collectAsState()
    val intervalSec by viewModel.backgroundArtIntervalSec.collectAsState()
    val blur by viewModel.backgroundArtBlur.collectAsState()
    val brightness by viewModel.backgroundArtBrightness.collectAsState()
    val context = LocalContext.current

    // アルバム単位に重複を除いたアートの一覧
    val artUris = remember(songs) {
        songs.mapNotNull { it.mediaMetadata.artworkUri }.distinct()
    }

    var randomIndex by remember { mutableStateOf(0) }
    var rotating by remember { mutableStateOf(false) }

    // 再生中は固定。停止したら3秒待ってから切り替えを再開する。
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            rotating = false
        } else {
            delay(RESUME_ROTATION_DELAY_MS)
            rotating = true
        }
    }

    LaunchedEffect(rotating, artUris, intervalSec) {
        if (!rotating || artUris.isEmpty()) return@LaunchedEffect
        while (true) {
            randomIndex = artUris.indices.random()
            delay(intervalSec.coerceAtLeast(2) * 1000L)
        }
    }

    val playingArt = currentMediaItem?.mediaMetadata?.artworkUri
    val shownUri = if (!rotating && playingArt != null) playingArt else artUris.getOrNull(randomIndex)

    // ぼかし 1〜100 を、縮めた画像（長い辺 96px）の上での半径 1〜8px に割り当てる
    val blurRadius = if (blur > 0) (blur.coerceIn(0, 100) * 8 / 100f).roundToInt().coerceAtLeast(1) else 0
    val decodeSize = if (blurRadius > 0) BLUR_DECODE_SIZE else MAX_DECODE_SIZE

    val brightnessRatio = (brightness.coerceIn(0, 100)) / 100f

    // 次の画像を読み終えてから切り替えを始める（遅い端末で途中から急に出ないように）。
    // 最初の 1 枚は待たずにすぐ出す。
    var displayedUri by remember { mutableStateOf(shownUri) }
    LaunchedEffect(shownUri) {
        if (shownUri != null && shownUri != displayedUri) {
            // 失敗しても例外は出ないので、そのまま切り替える
            context.imageLoader.execute(artRequest(context, shownUri, decodeSize, blurRadius))
        }
        displayedUri = shownUri
    }

    Box(modifier = modifier) {
        Crossfade(
            targetState = displayedUri,
            animationSpec = tween(durationMillis = ART_CROSSFADE_MS, easing = EaseInOutSine),
            label = "background-art"
        ) { uri ->
            if (uri != null) {
                AsyncImage(
                    model = artRequest(context, uri, decodeSize, blurRadius),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 上はうっすら見え、下は暗く沈む。明るさ設定で全体の濃さが変わる。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.90f - 0.65f * brightnessRatio),
                            Color.Black.copy(alpha = 0.95f - 0.40f * brightnessRatio),
                            Color.Black.copy(alpha = 0.99f - 0.14f * brightnessRatio)
                        )
                    )
                )
        )
    }
}
