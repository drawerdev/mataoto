package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel

/**
 * プレイリストの曲一覧。アプリ内で作ったものと、`.m3u` / `.m3u8` から読み込んだもの。
 *
 * 画面名の下には再生の操作（すべて再生・シャッフル）だけを置く。
 * 名前の変更・削除は、playlists のページでタイルを長押しして出すポップアップに入れてある。
 * 曲の長押しは共通のポップアップ。アプリで作ったものなら「上へ」「下へ」「外す」も出る（m3u はファイルが元なので変えない）。
 */
@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpenPlayer: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val playlists by viewModel.playlists.collectAsState()
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()

    val playlist = remember(playlists, playlistId) { playlists.firstOrNull { it.id == playlistId } }
    val playlistSongs = playlist?.songs.orEmpty()
    val isUser = playlist?.isUser == true

    // 長押しで出すポップアップの相手（null なら出さない）
    var menuSong by remember { mutableStateOf<MediaItem?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepTealGlow())
    ) {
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
            item(key = "header") {
                DetailHeader(playlist?.name ?: "", onBack)
            }

            if (playlistSongs.isNotEmpty()) {
                item(key = "actions") {
                    Box(modifier = Modifier.trimTop(12.dp)) {
                        PlayAllLinks(
                            onPlayAll = { viewModel.playAll(playlistSongs, shuffle = false) },
                            onShuffle = { viewModel.playAll(playlistSongs, shuffle = true) }
                        )
                    }
                }
            } else if (isUser) {
                item(key = "empty") {
                    Text(
                        text = strings.playlistEmpty,
                        color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                        style = MoriginalTheme.typography.itemSubtitle
                    )
                }
            }

            itemsIndexed(playlistSongs, key = { index, song -> "${index}_${song.mediaId}" }) { index, song ->
                DetailSongRow(
                    number = (index + 1).toString(),
                    title = song.mediaMetadata.title?.toString() ?: "Unknown Title",
                    subtitle = song.mediaMetadata.artist?.toString() ?: "Unknown Artist",
                    isCurrent = song.mediaId == currentMediaItem?.mediaId,
                    onLongClick = { menuSong = song },
                    onClick = { viewModel.playSongInList(song, playlistSongs) }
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

        menuSong?.let { song ->
            val index = playlistSongs.indexOf(song)
            ItemActionsDialog(
                title = song.mediaMetadata.title?.toString() ?: "",
                actions = if (!isUser) emptyList() else buildList {
                    if (index > 0) add(strings.moveUp to { viewModel.moveInPlaylist(playlistId, song, -1) })
                    if (index in 0 until playlistSongs.lastIndex) add(strings.moveDown to { viewModel.moveInPlaylist(playlistId, song, +1) })
                    add(strings.removeFromPlaylist to { viewModel.removeFromPlaylist(playlistId, song) })
                },
                viewModel = viewModel,
                addSongs = listOf(song),
                onDismiss = { menuSong = null }
            )
        }
    }
}
