package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.animation.Crossfade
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
import coil.request.ImageRequest
import io.github.drawerdev.musicplayer.ui.MainViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** 再生停止からランダム切り替えを再開するまでの待ち時間 */
private const val RESUME_ROTATION_DELAY_MS = 3_000L

/** ぼかし0のときのデコードサイズ（px）。全画面等倍で読むと旧機で重いので元から落としてある。 */
private const val MAX_DECODE_SIZE = 480

/** ぼかすときのデコードサイズ（px）。どうせ 96px に縮めるので小さく読む。 */
private const val BLUR_DECODE_SIZE = 256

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

    Box(modifier = modifier) {
        Crossfade(
            targetState = shownUri,
            animationSpec = tween(durationMillis = 1500),
            label = "background-art"
        ) { uri ->
            if (uri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(uri)
                        .size(decodeSize)
                        .apply { if (blurRadius > 0) transformations(BlurTransformation(blurRadius)) }
                        .crossfade(false)
                        .build(),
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
