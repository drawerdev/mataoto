package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.ui.MotionDurationScale
import kotlin.coroutines.coroutineContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.ui.MainViewModel

/**
 * 全画面共通のフローティング・ミニプレイヤー（Floating Vinyl Dock）。
 *
 * 画面下部〜右下に浮遊し、現在再生中の曲情報と回転するミニレコード盤を表示。
 * タップすると全画面レコードプレーヤー画面（PlayerScreen）へシームレスに遷移する。
 */
@Composable
fun GlobalPlayerControlsFab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onOpenPlayer: (() -> Unit)? = null
) {
    val isPlaying by viewModel.musicController.isPlaying.collectAsState()
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val artworkUri = currentMediaItem?.mediaMetadata?.artworkUri
    val title = currentMediaItem?.mediaMetadata?.title?.toString() ?: ""
    val artist = currentMediaItem?.mediaMetadata?.artist?.toString() ?: ""

    // レコード盤の回転（再生中 9秒で1回転）。設定の「CD を回す」で切り替える
    val discRotationEnabled by viewModel.discRotationEnabled.collectAsState()
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying, discRotationEnabled) {
        if (isPlaying && discRotationEnabled) rotation.spinForever(periodMillis = 9000)
    }

    if (currentMediaItem == null) {
        // 未再生時は何も表示しない（または控えめな待機アイコン）
        return
    }

    // 【Floating Vinyl Dock（カプセル状のフローティング・ミニプレイヤー）】
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(elevation = 16.dp, shape = RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.88f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(28.dp)
            )
            .clickable { onOpenPlayer?.invoke() }
            .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ① 楽曲情報（曲名 & アーティスト名）
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title.ifEmpty { "Mataoto" },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (artist.isNotEmpty()) {
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }

            // ② コントロールボタン群（前の曲 / 再生停止 / 次の曲）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // 前の曲
                IconButton(
                    onClick = { viewModel.musicController.skipToPrevious() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 再生 / 一時停止
                Box(
                    modifier = Modifier
                        .size(38.dp)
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
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 次の曲
                IconButton(
                    onClick = { viewModel.musicController.skipToNext() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // ③ 回転するミニCDディスク（タップすると全画面へ開くアイコニックなサイン）
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(MoriginalTheme.colors.accent)
                    // 回っていなくても再生中と分かるよう、再生中は縁をアクセント色にする
                    .border(
                        width = if (isPlaying) 2.dp else 1.dp,
                        color = if (isPlaying) MoriginalTheme.colors.accent else Color.White.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .graphicsLayer { rotationZ = rotation.value }
                    .clickable { onOpenPlayer?.invoke() },
                contentAlignment = Alignment.Center
            ) {
                // CD全面のアルバムアート
                if (artworkUri != null) {
                    AsyncImage(
                        model = artworkUri,
                        contentDescription = "Now Playing CD",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = title.take(1).uppercase(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // CD透明センターハブ
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.8f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // スピンドル穴
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(0.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    )
                }
            }
        }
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
