package io.github.drawerdev.musicplayer.ui.screen

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.navigation.NavController
import coil.compose.AsyncImage
import io.github.drawerdev.musicplayer.core.designsystem.component.metroEnter
import io.github.drawerdev.musicplayer.core.designsystem.component.metroTilt
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.ui.AppEntry
import io.github.drawerdev.musicplayer.ui.JapaneseStrings
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * start ページ。Windows Phone のスタート画面の考え方で、音楽への入口をタイルで並べる。
 * 時計と電池、再生中のワイドタイル、各ページへのタイル、ピン留め、最近追加したアルバム。
 */
@Composable
fun StartPage(
    songs: List<MediaItem>,
    viewModel: MainViewModel,
    navController: NavController,
    onOpenPage: (String) -> Unit,
    header: (@Composable () -> Unit)? = null
) {
    val strings = LocalStrings.current
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val isPlaying by viewModel.musicController.isPlaying.collectAsState()
    val pinnedItems by viewModel.pinnedItems.collectAsState()
    val artists by viewModel.artists.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val isShowingDemo by viewModel.isShowingDemo.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()

    val recentAlbums = remember(songs) {
        songs.sortedByDescending { it.mediaMetadata.extras?.getLong("date_added") ?: 0L }
            .distinctBy { it.mediaMetadata.albumTitle?.toString() ?: "" }
            .take(6)
    }
    val pinnedTiles = remember(pinnedItems, songs, artists, playlists) {
        pinnedItems.mapNotNull { key ->
            when {
                key.startsWith("album:") -> {
                    val title = key.removePrefix("album:")
                    songs.firstOrNull { it.mediaMetadata.albumTitle?.toString() == title }
                        ?.let {
                            PinnedTile(
                                key, title, it.mediaMetadata.artist?.toString() ?: "", it.mediaMetadata.artworkUri,
                                isArtist = false, route = "album_detail/" + android.net.Uri.encode(title)
                            )
                        }
                }
                key.startsWith("artist:") -> {
                    val name = key.removePrefix("artist:")
                    artists.firstOrNull { it.name == name }
                        ?.let { PinnedTile(key, name, "", it.representativeArtworkUri, isArtist = true, route = "artist_detail/" + android.net.Uri.encode(name)) }
                }
                key.startsWith("playlist:") -> {
                    val id = key.removePrefix("playlist:")
                    playlists.firstOrNull { it.id == id }?.let { p ->
                        PinnedTile(
                            key, p.name, "${p.songs.size} ${strings.songsCount}",
                            artwork = null,
                            isArtist = false, route = "playlist_detail/" + android.net.Uri.encode(p.id),
                            stack = playlistArtworks(p.songs)
                        )
                    }
                }
                else -> null
            }
        }
    }

    // 「最近追加」のタイルを長押ししたときのポップアップの相手（アルバム名）
    var menuAlbum by remember { mutableStateOf<String?>(null) }

    // 長押しで選んだピン留め。選んでいる間は、並べ替えと解除の操作を出す
    var editingKey by remember { mutableStateOf<String?>(null) }
    if (editingKey != null && pinnedTiles.none { it.key == editingKey }) editingKey = null
    BackHandler(enabled = editingKey != null) { editingKey = null }
    // ページは捨てずに持つ。残すと、ほかのページで戻るキーを押したときに、見えない編集を閉じるだけになる
    OnPageVisibility { visible ->
        if (!visible) {
            editingKey = null
            menuAlbum = null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = MetroSpacing.pageMargin, top = if (header != null) 0.dp else 24.dp, end = MetroSpacing.pageMargin, bottom = miniPlayerClearance()),
        verticalArrangement = Arrangement.spacedBy(START_ITEM_GAP)
    ) {
        header?.let { item(key = "header") { it() } }

        // 曲が 0 曲のときの案内、またはデモ表示中のバナー
        if (songs.isEmpty()) {
            item(key = "empty-guide") {
                EmptyLibraryCard(
                    isScanning = isScanning,
                    onReload = { viewModel.reloadLibrary() },
                    onShowDemo = { viewModel.setDemoModeEnabled(true) },
                    modifier = Modifier.metroEnter(0)
                )
            }
        } else if (isShowingDemo) {
            item(key = "demo-banner") {
                DemoModeBanner(
                    onReload = { viewModel.reloadLibrary() },
                    onExitDemo = { viewModel.setDemoModeEnabled(false) }
                )
            }
        }

        // 再生中のワイドタイル
        item {
            NowPlayingTile(
                mediaItem = currentMediaItem,
                isPlaying = isPlaying,
                emptyLabel = strings.nothingPlaying,
                onOpen = { if (currentMediaItem != null) navController.navigate("player") else viewModel.playAll(songs, shuffle = true) },
                onPlayPause = {
                    if (currentMediaItem == null) viewModel.playAll(songs, shuffle = true)
                    else if (isPlaying) viewModel.musicController.pause()
                    else viewModel.musicController.play()
                },
                onNext = { viewModel.musicController.skipToNext() },
                modifier = Modifier.metroEnter(0).metroTilt()
            )
        }

        // ページへのリンク。タイルにすると場所を取るので、文字を 1 行に並べる。
        // 幅 360dp の画面で日本語の 4 つが 1 行に収まる大きさにしてあり、もっと狭い画面では折り返す
        item {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth().metroEnter(1),
                horizontalArrangement = Arrangement.spacedBy(if (MoriginalTheme.isCompact) 10.dp else 14.dp)
            ) {
                TextLink(strings.shuffleAll, MoriginalTheme.colors.accent, compact = true) {
                    viewModel.playAll(songs, shuffle = true)
                }
                TextLink(strings.tracksTile, compact = true) { onOpenPage(TAB_TRACKS) }
                TextLink(strings.artistsTile, compact = true) { onOpenPage(TAB_ARTISTS) }
                TextLink(strings.albumsTile, compact = true) { onOpenPage(TAB_ALBUMS) }
            }
        }

        // ピン留め
        item { SectionLabel(strings.pinned) }
        if (pinnedTiles.isEmpty()) {
            item {
                Text(
                    text = strings.pinHint,
                    color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                    style = MoriginalTheme.typography.itemSubtitle
                )
            }
        } else {
            // 操作は見出しのすぐ下に出す。タイルの下だとミニプレイヤーに隠れるため
            editingKey?.let { key ->
                item {
                    val index = pinnedTiles.indexOfFirst { it.key == key }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        TextLink(strings.moveEarlier, enabled = index > 0) { viewModel.movePinned(key, -1) }
                        TextLink(strings.moveLater, enabled = index < pinnedTiles.lastIndex) { viewModel.movePinned(key, 1) }
                        TextLink(strings.unpin, MoriginalTheme.colors.accent) {
                            viewModel.togglePinned(key)
                            editingKey = null
                        }
                        TextLink(strings.done) { editingKey = null }
                    }
                }
            }
            items(pinnedTiles.chunked(3)) { row ->
                TileRow(row.map { tile ->
                    {
                        val selected = tile.key == editingKey
                        ArtTile(
                            title = tile.title,
                            subtitle = tile.subtitle,
                            artwork = tile.artwork,
                            circle = tile.isArtist,
                            stack = tile.stack,
                            selected = selected,
                            dimmed = editingKey != null && !selected,
                            modifier = it,
                            onLongClick = { editingKey = tile.key }
                        ) {
                            if (editingKey != null) {
                                // 選んでいる間に押したタイルは、開かずに選び直す
                                editingKey = tile.key
                            } else {
                                navController.navigate(tile.route)
                            }
                        }
                    }
                })
            }
        }

        // 最近追加
        if (recentAlbums.isNotEmpty()) {
            item { SectionLabel(strings.recentlyAdded) }
            items(recentAlbums.chunked(3)) { row ->
                TileRow(row.map { song ->
                    {
                        val title = song.mediaMetadata.albumTitle?.toString() ?: "Unknown Album"
                        ArtTile(
                            title = title,
                            subtitle = song.mediaMetadata.artist?.toString() ?: "",
                            artwork = song.mediaMetadata.artworkUri,
                            circle = false,
                            modifier = it,
                            onLongClick = { menuAlbum = title }
                        ) {
                            navController.navigate("album_detail/${android.net.Uri.encode(title)}")
                        }
                    }
                })
            }
        }
    }

    menuAlbum?.let { title -> AlbumActionsDialog(title, songs, viewModel) { menuAlbum = null } }
}

private data class PinnedTile(
    val key: String,
    val title: String,
    val subtitle: String,
    val artwork: Any?,
    val isArtist: Boolean,
    /** 押したときに開く画面 */
    val route: String,
    /** プレイリストなら、重ねて見せるジャケット（[StackedArtwork]）。それ以外は null */
    val stack: List<Any>? = null
)

/**
 * start ページの見出し。ページ名の代わりに時計・日付・電池を出す。1 分ごとに更新する。
 * ほかのページ名は背景の層として薄く出すが、時刻は読む情報なので白で出す。
 */
@Composable
fun StartHeaderClock(
    showDeviceInfo: Boolean = false,
    onOpenClock: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val japanese = LocalStrings.current === JapaneseStrings
    var now by remember { mutableStateOf(Date()) }
    var battery by remember { mutableStateOf(readBattery(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            battery = readBattery(context)
            // 次の分の頭まで待つ
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    // 幅の狭い画面では時計と日付を一段小さくする（T-0007）
    val compact = MoriginalTheme.isCompact
    val time = SimpleDateFormat(if (is24Hour) "H:mm" else "h:mm", Locale.getDefault()).format(now)
    val date = if (japanese) SimpleDateFormat("M月d日 EEEE", Locale.JAPANESE).format(now)
    else SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(now).lowercase()
    val deviceLine = remember {
        val model = android.os.Build.MODEL.orEmpty().trim()
        val release = android.os.Build.VERSION.RELEASE.orEmpty().trim()
        if (model.isNotEmpty()) "$model · Android $release" else "Android $release"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onOpenClock != null) Modifier.clickable { onOpenClock() } else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = time,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = if (compact) 60.sp else 80.sp,
            fontWeight = FontWeight.W300,
            letterSpacing = (-4).sp,
            fontFamily = MoriginalTheme.typography.pageTitle.fontFamily,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(if (compact) 12.dp else 16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = date, color = Color.White.copy(alpha = 0.75f), fontSize = if (compact) 13.sp else 15.sp, fontWeight = FontWeight.W300, maxLines = 2)
            battery?.let { (level, charging) ->
                Text(
                    text = if (charging) "$level% ⚡" else "$level%",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.W300
                )
            }
            if (showDeviceInfo) {
                Text(
                    text = deviceLine,
                    color = MoriginalTheme.colors.accent.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.W300,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** 曲が 0 曲のときに start・tracks 等に出す案内カード。再読み込みとデモ表示への導線を持つ。 */
@Composable
internal fun EmptyLibraryCard(
    isScanning: Boolean,
    onReload: () -> Unit,
    onShowDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.14f))
            .padding(16.dp)
    ) {
        Text(
            text = strings.noMusicFound,
            color = Color.White,
            style = MoriginalTheme.typography.itemTitle,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = strings.noMusicHint,
            color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
            style = MoriginalTheme.typography.itemSubtitle,
            modifier = Modifier.padding(top = 6.dp)
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            TextLink(
                label = if (isScanning) strings.scanning else strings.reloadLibrary,
                color = MoriginalTheme.colors.accent,
                enabled = !isScanning,
                onClick = onReload
            )
            TextLink(
                label = strings.showDemoLibrary,
                onClick = onShowDemo
            )
        }
    }
}

/** デモ表示中であることを示し、再読み込みやデモ終了を行える控えめな帯。 */
@Composable
internal fun DemoModeBanner(
    onReload: () -> Unit,
    onExitDemo: () -> Unit
) {
    val strings = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MoriginalTheme.colors.accent.copy(alpha = 0.14f))
            .border(1.dp, MoriginalTheme.colors.accent.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = strings.demoModeBanner,
            color = Color.White.copy(alpha = 0.9f),
            style = MoriginalTheme.typography.itemSubtitle
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TextLink(label = strings.reloadLibrary, color = MoriginalTheme.colors.accent, onClick = onReload)
            TextLink(label = strings.exitDemoLibrary, onClick = onExitDemo)
        }
    }
}

/** 電池残量（%）と充電中か。sticky broadcast を読むだけなので受信登録は要らない。 */
private fun readBattery(context: Context): Pair<Int, Boolean>? {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return (level * 100 / scale) to charging
}

@Composable
private fun NowPlayingTile(
    mediaItem: MediaItem?,
    isPlaying: Boolean,
    emptyLabel: String,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = mediaItem?.mediaMetadata?.title?.toString() ?: emptyLabel
    val artist = mediaItem?.mediaMetadata?.artist?.toString() ?: ""
    val artwork = mediaItem?.mediaMetadata?.artworkUri

    Box(
        modifier = modifier
            .fillMaxWidth()
            // 横長にして高さを抑え、最初の画面にピン留めの 1 段目まで入るようにする
            .aspectRatio(2.4f)
            .background(MoriginalTheme.colors.accent)
            .clickable { onOpen() }
    ) {
        if (artwork != null) {
            AsyncImage(model = artwork, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))
                )
            )
        }
        Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (artist.isNotEmpty()) {
                    Text(text = artist, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)).clickable { onPlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White
                )
            }
            if (mediaItem != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)).clickable { onNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White)
                }
            }
        }
    }
}

/** start ページの文字リンク。押せる高さを保つため、上下に余白を持たせる。 */
@Composable
internal fun TextLink(
    label: String,
    color: Color = Color.White.copy(alpha = 0.85f),
    enabled: Boolean = true,
    /** 上下の余白を減らす（start のように詰めて並べる所） */
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Text(
        text = label,
        color = if (enabled) color else color.copy(alpha = 0.3f),
        style = MoriginalTheme.typography.itemTitle,
        fontWeight = FontWeight.W300,
        maxLines = 1,
        modifier = Modifier
            .metroTilt()
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = if (compact) 4.dp else 10.dp)
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White,
        style = MoriginalTheme.typography.sectionTitle,
        // 一覧の項目の間（START_ITEM_GAP）と合わせて compactSectionGap になるようにする
        modifier = Modifier.padding(top = MetroSpacing.compactSectionGap - START_ITEM_GAP)
    )
}

/** start の一覧の項目どうしの間 */
private val START_ITEM_GAP = 8.dp

/** 3 列のタイル行。足りない列は空けておく。 */
@Composable
private fun TileRow(cells: List<@Composable (Modifier) -> Unit>) {
    Row(horizontalArrangement = Arrangement.spacedBy(MetroSpacing.tileGap)) {
        cells.forEach { cell -> cell(Modifier.weight(1f)) }
        repeat(3 - cells.size) { Spacer(modifier = Modifier.weight(1f)) }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ArtTile(
    title: String,
    subtitle: String,
    artwork: Any?,
    circle: Boolean,
    modifier: Modifier = Modifier,
    /** プレイリストなら重ねる絵。ほかのタイルと同じ正方形の枠の中に収める */
    stack: List<Any>? = null,
    selected: Boolean = false,
    dimmed: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .alpha(if (dimmed) 0.4f else 1f)
            .metroTilt()
            .combinedClickable(onLongClick = onLongClick) { onClick() }
    ) {
        if (stack != null) {
            // 重なり（右上へ 2 段）のぶん手前の板は小さくなるが、外形はほかのタイルと同じ正方形にする。
            // 小さいタイルなので、ずらす幅は playlists のページ（6dp）より控えめにする
            StackedArtwork(
                artworks = stack,
                step = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .then(if (selected) Modifier.border(3.dp, Color.White) else Modifier)
            ) {
                if (stack.isEmpty()) {
                    Text(
                        text = title.take(1).uppercase(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.W100,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        } else Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .then(if (selected) Modifier.border(3.dp, Color.White, if (circle) CircleShape else RectangleShape) else Modifier)
                .then(if (circle) Modifier.clip(CircleShape) else Modifier)
                .background(MoriginalTheme.colors.accent),
            contentAlignment = Alignment.Center
        ) {
            if (artwork != null) {
                AsyncImage(model = artwork, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(text = title.take(1).uppercase(), fontSize = 32.sp, fontWeight = FontWeight.W100, color = Color.White)
            }
        }
        Text(
            text = title,
            color = Color.White,
            style = MoriginalTheme.typography.caption,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (subtitle.isNotEmpty()) {
            Text(text = subtitle, color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha), style = MoriginalTheme.typography.tileSubtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * apps ページ。music home を有効にしたときだけ出る、ほかのアプリへの入口。
 * 長押しで隠し、隠したアプリは一覧の一番下の「隠したアプリ」フォルダーにまとめる。フォルダーの中で長押しすると戻る。
 */
@Composable
fun AppsPage(viewModel: MainViewModel, header: (@Composable () -> Unit)? = null) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val apps by viewModel.launchableApps.collectAsState()
    val hiddenKeys by viewModel.hiddenApps.collectAsState()
    var folderOpen by rememberSaveable { mutableStateOf(false) }
    // 長押しで出すポップアップの相手（null なら出さない）
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    // ページは捨てずに持つので、開くたびの読み直しは見え始めるときに行う
    OnPageVisibility { visible ->
        if (visible) viewModel.loadLaunchableApps() else menuApp = null
    }

    // アンインストールされたアプリのキーは記録に残っても一覧には出ない
    val (hiddenApps, visibleApps) = remember(apps, hiddenKeys) { apps.partition { it.key in hiddenKeys } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, top = if (header != null) 0.dp else 24.dp, end = 24.dp, bottom = miniPlayerClearance()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        header?.let { item(key = "header") { it() } }
        items(visibleApps, key = { it.key }) { app ->
            AppRow(
                app = app,
                onLongClick = { menuApp = app }
            ) { launchApp(context, app) }
        }
        if (hiddenApps.isNotEmpty()) {
            item(key = "hidden-folder") {
                HiddenAppsFolderRow(
                    title = strings.hiddenAppsFolder,
                    count = hiddenApps.size,
                    open = folderOpen
                ) { folderOpen = !folderOpen }
            }
            if (folderOpen) {
                item(key = "hidden-hint") {
                    Text(
                        text = strings.hiddenAppsHint,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 20.dp, top = 2.dp, bottom = 4.dp)
                    )
                }
                items(hiddenApps, key = { "hidden:${it.key}" }) { app ->
                    AppRow(
                        app = app,
                        modifier = Modifier.padding(start = 20.dp),
                        dimmed = true,
                        onLongClick = { menuApp = app }
                    ) { launchApp(context, app) }
                }
            }
        }
    }

    // 長押しのポップアップ。一覧のアプリなら「隠す」、隠したアプリなら「apps に戻す」
    menuApp?.let { app ->
        val hidden = app.key in hiddenKeys
        ItemActionsDialog(
            title = app.label,
            actions = listOf(
                if (hidden) strings.unhideApp to {
                    viewModel.setAppHidden(app, hidden = false)
                    Toast.makeText(context, strings.appRestored, Toast.LENGTH_SHORT).show()
                } else strings.hideApp to {
                    viewModel.setAppHidden(app, hidden = true)
                    Toast.makeText(context, strings.appHidden, Toast.LENGTH_SHORT).show()
                }
            ),
            viewModel = viewModel,
            onDismiss = { menuApp = null }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AppRow(
    app: AppEntry,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (dimmed) 0.6f else 1f)
            .metroTilt()
            .combinedClickable(onLongClick = onLongClick) { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            if (app.icon != null) {
                AsyncImage(model = app.icon, contentDescription = null, modifier = Modifier.size(44.dp))
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = app.label, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.W300, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 隠したアプリをまとめるフォルダーの行。アクセント色の四角に件数、タップで開閉。 */
@Composable
private fun HiddenAppsFolderRow(title: String, count: Int, open: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .metroTilt()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(MoriginalTheme.colors.accent),
            contentAlignment = Alignment.Center
        ) {
            Text(text = count.toString(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.W300)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.W300,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(text = if (open) "−" else "+", color = Color.White.copy(alpha = 0.6f), fontSize = 22.sp, fontWeight = FontWeight.W300)
    }
}

private fun launchApp(context: Context, app: AppEntry) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(app.packageName, app.className))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    runCatching { context.startActivity(intent) }
}

// パノラマのページ。apps は music home が有効なときだけ先頭に入るので、番号ではなく名前で指す
const val TAB_APPS = "apps"
const val TAB_START = "start"
const val TAB_TRACKS = "tracks"
const val TAB_ARTISTS = "artists"
const val TAB_ALBUMS = "albums"
const val TAB_PLAYLISTS = "playlists"
const val TAB_SETTINGS = "controls"
