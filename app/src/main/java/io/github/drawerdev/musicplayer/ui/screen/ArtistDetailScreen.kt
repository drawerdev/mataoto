package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.ui.MainViewModel

/**
 * アーティストの曲一覧。
 *
 * アルバムの一覧（[AlbumDetailScreen]）と同じく、見出し・操作・曲を 1 本の一覧にまとめて一緒にスクロールする。
 * 見出しはパノラマのページ名と同じ大きな文字で、右端ははみ出させる。
 * 再生の操作はミニプレーヤーに任せ、戻るのは端末の戻るキーで行う。
 */
@Composable
fun ArtistDetailScreen(
    artistName: String,
    songs: List<MediaItem>,
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpenPlayer: (() -> Unit)? = null
) {
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = io.github.drawerdev.musicplayer.ui.LocalStrings.current
    // プレイリストに入れようとしている曲（null なら画面を出さない）
    var addingSongs by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<MediaItem>?>(null) }

    val artistSongs = remember(songs, artistName) {
        songs.filter { it.mediaMetadata.artist?.toString() == artistName }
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
            item(key = "header") {
                DetailHeader(artistName, onBack)
            }

            item(key = "actions") {
                Box(modifier = Modifier.trimTop(12.dp)) {
                    PlayAllLinks(
                        onPlayAll = {
                            if (artistSongs.all { io.github.drawerdev.musicplayer.ui.DemoLibrary.isDemoItem(it) }) {
                                android.widget.Toast.makeText(context, strings.demoTrackNotPlayable, android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.playAll(artistSongs, shuffle = false)
                            }
                        },
                        onShuffle = {
                            if (artistSongs.all { io.github.drawerdev.musicplayer.ui.DemoLibrary.isDemoItem(it) }) {
                                android.widget.Toast.makeText(context, strings.demoTrackNotPlayable, android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.playAll(artistSongs, shuffle = true)
                            }
                        }
                    )
                }
            }

            items(artistSongs, key = { it.mediaId }) { song ->
                DetailSongRow(
                    number = null,
                    title = song.mediaMetadata.title?.toString() ?: "Unknown Title",
                    subtitle = song.mediaMetadata.albumTitle?.toString() ?: "Unknown Album",
                    isCurrent = song.mediaId == currentMediaItem?.mediaId,
                    onLongClick = { addingSongs = listOf(song) },
                    onClick = {
                        if (io.github.drawerdev.musicplayer.ui.DemoLibrary.isDemoItem(song)) {
                            android.widget.Toast.makeText(context, strings.demoTrackNotPlayable, android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.playSongInList(song, artistSongs)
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
                title = list.singleOrNull()?.mediaMetadata?.title?.toString() ?: artistName,
                actions = emptyList(),
                viewModel = viewModel,
                addSongs = list,
                onDismiss = { addingSongs = null }
            )
        }
    }
}
