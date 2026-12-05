package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import coil.compose.AsyncImage
import io.github.drawerdev.musicplayer.core.designsystem.component.metroTilt
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel

/**
 * アルバムの曲一覧。
 *
 * 小さい画面でも曲を選べるよう、見出し・操作・曲を 1 本の一覧にまとめ、どれも一緒にスクロールする。
 * 再生の操作はミニプレーヤー（と、そこから開く再生画面）に任せ、この画面には置かない。
 * 左上の「←」か端末の戻るキーで戻る。曲の長押しで共通のポップアップ（プレイリストに追加）。
 */
@Composable
fun AlbumDetailScreen(
    albumTitle: String,
    songs: List<MediaItem>,
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpenPlayer: (() -> Unit)? = null
) {
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = LocalStrings.current
    // プレイリストに入れようとしている曲（null なら画面を出さない）
    var addingSongs by remember { mutableStateOf<List<MediaItem>?>(null) }

    val albumSongs = remember(songs, albumTitle) {
        songs.filter { it.mediaMetadata.albumTitle?.toString() == albumTitle }
            .sortedBy { it.mediaMetadata.trackNumber ?: 0 }
    }
    val artworkUri = albumSongs.firstNotNullOfOrNull { it.mediaMetadata.artworkUri }
    val artistText = remember(albumSongs) {
        val artists = albumSongs
            .map { it.mediaMetadata.artist?.toString() ?: "" }
            .filter { it.isNotBlank() }
            .distinct()
        when {
            artists.isEmpty() -> "Unknown Artist"
            artists.size == 1 -> artists.first()
            artists.size <= 3 -> artists.joinToString(" / ")
            else -> "Various Artists"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepTealGlow())
    ) {
        // 背景のアルバムアート（HomeScreen と同じ設定に従う）
        BackgroundAlbumArt(
            viewModel = viewModel,
            modifier = Modifier.matchParentSize()
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = MetroSpacing.pageMargin, end = MetroSpacing.pageMargin, bottom = MINI_PLAYER_CLEARANCE),
            verticalArrangement = Arrangement.spacedBy(MetroSpacing.itemGap)
        ) {
            item(key = "back") { DetailBackButton(onBack) }
            item(key = "header") {
                Row(verticalAlignment = Alignment.Top) {
                    if (artworkUri != null) {
                        AsyncImage(
                            model = artworkUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(96.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .background(MoriginalTheme.colors.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = albumTitle.take(1).uppercase(),
                                fontSize = 40.sp,
                                fontWeight = FontWeight.W100,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(start = 16.dp).weight(1f)) {
                        Text(
                            text = albumTitle,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.W300,
                            color = MoriginalTheme.colors.accent,
                            fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 28.sp
                        )
                        Text(
                            text = artistText,
                            style = MoriginalTheme.typography.itemSubtitle,
                            color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            item(key = "actions") {
                PlayAllLinks(
                    onPlayAll = {
                        if (albumSongs.all { io.github.drawerdev.musicplayer.ui.DemoLibrary.isDemoItem(it) }) {
                            android.widget.Toast.makeText(context, strings.demoTrackNotPlayable, android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.playAll(albumSongs, shuffle = false)
                        }
                    },
                    onShuffle = {
                        if (albumSongs.all { io.github.drawerdev.musicplayer.ui.DemoLibrary.isDemoItem(it) }) {
                            android.widget.Toast.makeText(context, strings.demoTrackNotPlayable, android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.playAll(albumSongs, shuffle = true)
                        }
                    }
                )
            }

            itemsIndexed(albumSongs, key = { _, song -> song.mediaId }) { index, song ->
                val trackNumber = song.mediaMetadata.trackNumber?.takeIf { it > 0 } ?: (index + 1)
                DetailSongRow(
                    number = trackNumber.toString(),
                    title = song.mediaMetadata.title?.toString() ?: "Unknown Title",
                    subtitle = song.mediaMetadata.artist?.toString() ?: "Unknown Artist",
                    isCurrent = song.mediaId == currentMediaItem?.mediaId,
                    onLongClick = { addingSongs = listOf(song) },
                    onClick = {
                        if (io.github.drawerdev.musicplayer.ui.DemoLibrary.isDemoItem(song)) {
                            android.widget.Toast.makeText(context, strings.demoTrackNotPlayable, android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.playSongInList(song, albumSongs)
                        }
                    }
                )
            }
        }

        GlobalPlayerControlsFab(
            viewModel = viewModel,
            onOpenPlayer = onOpenPlayer,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )

        addingSongs?.let { list ->
            ItemActionsDialog(
                title = list.singleOrNull()?.mediaMetadata?.title?.toString() ?: albumTitle,
                actions = emptyList(),
                viewModel = viewModel,
                addSongs = list,
                onDismiss = { addingSongs = null }
            )
        }
    }
}

/**
 * アルバム・アーティスト・プレイリストの一覧の先頭に並べる「すべて再生 / シャッフル」の文字リンク。
 * ここには再生の操作だけを置く。ピン留めやプレイリストへの追加は、長押しのポップアップで行う。
 */
@Composable
internal fun PlayAllLinks(onPlayAll: () -> Unit, onShuffle: () -> Unit) {
    val strings = LocalStrings.current
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        TextLink(label = strings.playAll, onClick = onPlayAll)
        TextLink(label = strings.shuffle, onClick = onShuffle)
    }
}

/**
 * アルバム・アーティストの一覧の 1 曲。タップでその一覧ごと再生する。長押しは [onLongClick]。
 * 再生中の曲はアクセント色にする。
 *
 * @param number 曲番号。null なら番号の列を出さない
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun DetailSongRow(
    number: String?,
    title: String,
    subtitle: String,
    isCurrent: Boolean,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val accent = MoriginalTheme.colors.accent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .metroTilt()
            .combinedClickable(onLongClick = onLongClick, onClick = onClick)
    ) {
        if (number != null) {
            Text(
                text = number,
                color = if (isCurrent) accent else Color.White.copy(alpha = 0.5f),
                fontSize = 14.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.width(32.dp).padding(end = 8.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isCurrent) accent else Color.White,
                style = MoriginalTheme.typography.itemTitle,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = if (isCurrent) accent else Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                style = MoriginalTheme.typography.itemSubtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = MetroSpacing.lineGap)
            )
        }
    }
}
