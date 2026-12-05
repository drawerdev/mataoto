package io.github.drawerdev.musicplayer.ui.screen

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.combinedClickable
import android.widget.Toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import io.github.drawerdev.musicplayer.ui.ArtistItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.media3.common.Player
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import coil.compose.AsyncImage
import androidx.navigation.NavController
import io.github.drawerdev.musicplayer.core.designsystem.component.metroEnter
import io.github.drawerdev.musicplayer.core.designsystem.component.metroTilt
import io.github.drawerdev.musicplayer.core.designsystem.component.metroTurnstile
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel
import io.github.drawerdev.musicplayer.ui.stringsFor

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(navController: NavController, viewModel: MainViewModel) {
    val strings = LocalStrings.current
    val permissionGranted by viewModel.permissionGranted.collectAsState()
    val songs by viewModel.sortedSongs.collectAsState()
    
    // Player state from MusicController
    val currentMediaItem by viewModel.musicController.currentMediaItem.collectAsState()
    val isPlaying by viewModel.musicController.isPlaying.collectAsState()
    // 再生位置（currentPosition）はここでは読まない。毎秒変わるので、ここで読むとホーム画面全体が毎秒描き直される。
    // 進み具合のバーの中（SongProgressSlider）でだけ読む
    val repeatMode by viewModel.musicController.repeatMode.collectAsState()

    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // 少なくともストレージ権限が降りていればリストは表示可能とする
        val mediaGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.READ_MEDIA_AUDIO] ?: false
        } else {
            permissions[Manifest.permission.READ_EXTERNAL_STORAGE] ?: false
        }
        viewModel.onPermissionResult(mediaGranted)
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(permissionsToRequest)
    }

    // music home を有効にしているときだけ、左端に apps ページを出す。起動時は start から始める
    val homeModeEnabled by viewModel.homeModeEnabled.collectAsState()
    val isDefaultHome by viewModel.isDefaultHome.collectAsState()
    val tabs = buildList {
        if (homeModeEnabled) add(TAB_APPS)
        addAll(listOf(TAB_START, TAB_TRACKS, TAB_ARTISTS, TAB_ALBUMS, TAB_PLAYLISTS, TAB_SETTINGS))
    }
    fun pageOf(tab: String) = tabs.indexOf(tab).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = pageOf(TAB_START), pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()

    // 設定で music home を切り替えると左端に apps が出入りして番号がずれるので、見ていたページに名前で戻る。
    // 番号を ±1 するだけだと、末尾のページではページ数が減った時点で pager が先に詰めてしまい、1 つ余計にずれる
    // 詳細画面へ移ると HomeScreen は一度コンポジションから外れる。remember だと戻ったときに start に戻ってしまうので保存する
    var shownTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(TAB_START) }
    LaunchedEffect(tabs) {
        val target = pageOf(shownTab)
        if (pagerState.currentPage != target) pagerState.scrollToPage(target)
        snapshotFlow { pagerState.settledPage }.collect { page -> tabs.getOrNull(page)?.let { shownTab = it } }
    }

    // ホームキー: start ページへ戻る
    val goHomeRequests by viewModel.goHomeRequests.collectAsState()
    // 処理済みの回数を覚えておく。覚えないと、一度ホームキーを押したあとは、詳細画面から戻るたびに start へ飛ぶ
    var handledGoHome by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(goHomeRequests) }
    LaunchedEffect(goHomeRequests) {
        if (goHomeRequests > handledGoHome) {
            handledGoHome = goHomeRequests
            pagerState.animateScrollToPage(pageOf(TAB_START))
        }
    }

    var isSearchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchVisible) {
        if (isSearchVisible) {
            focusRequester.requestFocus()
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (tabs.getOrNull(pagerState.currentPage) != TAB_TRACKS) {
            isSearchVisible = false
            searchQuery = ""
        }
    }

    // 戻るボタンの誤爆対策。1回目では閉じず、枠を光らせて2秒だけ受付状態にする。
    val context = LocalContext.current
    var backArmed by remember { mutableStateOf(false) }

    LaunchedEffect(backArmed) {
        if (backArmed) {
            delay(2000)
            backArmed = false
        }
    }

    BackHandler {
        when {
            // 検索中は、まず検索を閉じる
            isSearchVisible -> {
                isSearchVisible = false
                searchQuery = ""
                keyboardController?.hide()
            }
            // ホーム画面として動いているときは終了しない。start ページへ戻るだけ
            homeModeEnabled && isDefaultHome -> {
                if (pagerState.currentPage != pageOf(TAB_START)) {
                    coroutineScope.launch { pagerState.animateScrollToPage(pageOf(TAB_START)) }
                }
            }
            backArmed -> (context as? Activity)?.finish()
            else -> backArmed = true
        }
    }

    val backFlashAlpha by animateFloatAsState(
        targetValue = if (backArmed) 1f else 0f,
        animationSpec = tween(durationMillis = if (backArmed) 120 else 700),
        label = "backFlash"
    )

    // Edge to Edge対応。背景は再生画面と同じティールの光（画面に固定し、ページはその上を滑る）
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepTealGlow())
    ) {
        // 背景のアルバムアート（設定でON/OFF）
        BackgroundAlbumArt(
            viewModel = viewModel,
            modifier = Modifier.matchParentSize()
        )

        // メインコンテンツエリア。ページ名は各ページの一覧の先頭にあり、中身と一緒に流れる
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            AnimatedVisibility(
                visible = isSearchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 16.dp)
                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search icon",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = strings.searchSongs,
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 16.sp
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                                cursorBrush = SolidColor(MoriginalTheme.colors.accent),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close search",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier
                                .clickable {
                                    isSearchVisible = false
                                    searchQuery = ""
                                    keyboardController?.hide()
                                }
                                .padding(4.dp)
                        )
                    }
                }
            }

            if (!permissionGranted) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.grantPermission,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.clickable { permissionLauncher.launch(permissionsToRequest) }
                    )
                }
            } else {
                // 【③ コンテンツエリア (HorizontalPager)】
                // 以前は CompositingStrategy.Offscreen + BlendMode.DstIn で上端を削っていたが、
                // 全画面のオフスクリーン合成が毎フレーム走って旧機でカクつく原因になっていた。
                // また pageOffset をコンポーズ段階で読んでいたため、スワイプ中毎フレーム全タブが再コンポーズされていた。
                // ここでは pageOffset の読み取りを描画フェーズ（offsetOf ラムダ）に閉じ込め、Offscreen 合成も使わない。
                val showDeviceInfo by viewModel.showDeviceInfo.collectAsState()

                // ページが止まりきるまでは、次の指を pager が先に取るので、縦のスクロールが効かない。
                // 既定ではゆっくり離したときの寄せが 500ms・バネも柔らかく長いので、どちらも短くする
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        lowVelocityAnimationSpec = tween(durationMillis = 220, easing = LinearOutSlowInEasing),
                        snapAnimationSpec = spring(stiffness = Spring.StiffnessMedium, visibilityThreshold = 1f)
                    )
                ) { page ->
                    val tabName = tabs.getOrNull(page)
                    val offsetOf = { (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction }
                    val title: @Composable () -> Unit = {
                        when (tabName) {
                            TAB_START -> StartHeaderClock(
                                showDeviceInfo = showDeviceInfo,
                                onOpenClock = { navController.navigate("desk_clock") },
                                // 時刻の下端を、ほかのページ名の下端とそろえる
                                modifier = Modifier.panoramaParallax(offsetOf).padding(top = 11.dp)
                            )
                            else -> PanoramaTitle(tabName ?: "", offsetOf)
                        }
                    }
                    // ページ名ははみ出す大きさなので、隣のページへ重ならないよう各ページの枠で切る
                    Box(modifier = Modifier.fillMaxSize().metroTurnstile(offsetOf).clipToBounds()) {
                    when (tabName) {
                        TAB_START -> StartPage(
                            songs = songs,
                            viewModel = viewModel,
                            navController = navController,
                            onOpenPage = { target -> coroutineScope.launch { pagerState.animateScrollToPage(pageOf(target)) } },
                            header = title
                        )
                        TAB_TRACKS -> Box(modifier = Modifier.fillMaxSize()) {
                            SongsListTab(
                                songs = songs,
                                currentMediaItem = currentMediaItem,
                                isPlaying = isPlaying,
                                repeatMode = repeatMode,
                                viewModel = viewModel,
                                searchQuery = searchQuery,
                                onSearchClose = {
                                    isSearchVisible = false
                                    searchQuery = ""
                                    keyboardController?.hide()
                                },
                                header = title,
                                actions = {
                                    TracksTitleActions(
                                        viewModel = viewModel,
                                        isSearchVisible = isSearchVisible,
                                        onToggleSearch = { isSearchVisible = !isSearchVisible }
                                    )
                                }
                            )
                        }
                        TAB_ARTISTS -> ArtistsListTab(viewModel, navController, header = title)
                        TAB_ALBUMS -> AlbumsGridTab(songs, navController, viewModel, header = title)
                        TAB_PLAYLISTS -> PlaylistsGridTab(viewModel, navController, header = title)
                        TAB_SETTINGS -> SettingsScreen(viewModel = viewModel, navController = navController, header = title)
                        TAB_APPS -> AppsPage(viewModel, header = title)
                    }
                    }
                }
            }
        }

        // 右下コントロールパネル（スキップ / 前の曲 / 再生・一時停止）
        // 検索は songs ヘッダー側へ移設済み
        GlobalPlayerControlsFab(
            viewModel = viewModel,
            onOpenPlayer = { navController.navigate("player") },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )

        // 戻る1回目の合図。画面の枠がふわっと光る。
        if (backFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 3.dp,
                        color = MoriginalTheme.colors.accent.copy(alpha = backFlashAlpha * 0.85f)
                    )
            )
        }
    }
}

// 【② 楽曲リスト】
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SongsListTab(
    songs: List<MediaItem>,
    currentMediaItem: MediaItem?,
    isPlaying: Boolean,
    repeatMode: Int,
    viewModel: MainViewModel,
    isAlbumView: Boolean = false,
    searchQuery: String = "",
    onSearchClose: () -> Unit = {},
    extraBottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    header: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null
) {
    // 曲の一覧か検索語が変わったときだけ作り直す
    val sortedSongs = remember(songs, searchQuery) {
        if (searchQuery.isBlank()) {
            songs
        } else {
            songs.filter {
                val title = it.mediaMetadata.title?.toString() ?: ""
                val artist = it.mediaMetadata.artist?.toString() ?: ""
                title.contains(searchQuery, ignoreCase = true) || artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }
    val numberedSongs = remember(sortedSongs) { sortedSongs.mapIndexed { i, s -> Pair(i + 1, s) } }

    var expandedSongId by remember { mutableStateOf(currentMediaItem?.mediaId) }
    val listState = rememberLazyListState()
    // 長押しでプレイリストに入れようとしている曲（null なら画面を出さない）
    var addingSong by remember { mutableStateOf<MediaItem?>(null) }

    // tracks では、開いたときに並ぶ行だけ入場のアニメーションを付ける。
    // スクロールで後から出てくる行にも付けると、速くスクロールしたとき行が出遅れて消えて見える
    var initialEnterDone by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(600)
        initialEnterDone = true
    }
    val animateEnter = isAlbumView || !initialEnterDone

    // 再生中の曲は開いて目立たせるだけで、その位置まで一覧を勝手にスクロールはしない
    LaunchedEffect(currentMediaItem?.mediaId) {
        expandedSongId = currentMediaItem?.mediaId
    }

    val bottomPadding = 96.dp + extraBottomPadding
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isScanning by viewModel.isScanning.collectAsState()

    // ページ名の下の操作を寄せる幅。ページ名の大きさに比例させる（112sp で 34dp）
    val actionsTrim = 34.dp * (MoriginalTheme.typography.panoramaTitle.fontSize.value / 112f)
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = MetroSpacing.pageMargin, top = if (header != null) 0.dp else 40.dp, end = MetroSpacing.pageMargin, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(MetroSpacing.itemGap)
        ) {
            header?.let { item(key = "header") { it() } }
            // ページ名の下の操作。ページ名の下の余白を詰めて、ページ名に寄せる
            actions?.let { content ->
                item(key = "actions") { Box(modifier = Modifier.trimTop(actionsTrim)) { content() } }
            }
            if (songs.isEmpty()) {
                item(key = "empty-guide") {
                    EmptyLibraryCard(
                        isScanning = isScanning,
                        onReload = { viewModel.reloadLibrary() },
                        onShowDemo = { viewModel.setDemoModeEnabled(true) }
                    )
                }
            }
            items(numberedSongs, key = { it.second.mediaId }) { (index, song) ->
                val isExpanded = expandedSongId == song.mediaId
                val titleColor = if (isExpanded) MoriginalTheme.colors.accent else Color.White
                val artistColor = if (isExpanded) MoriginalTheme.colors.accent else Color.White.copy(alpha = 0.6f)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (animateEnter) Modifier.metroEnter(index - 1) else Modifier)
                        .metroTilt()
                        .combinedClickable(onLongClick = { addingSong = song }) {
                            if (io.github.drawerdev.musicplayer.ui.DemoLibrary.isDemoItem(song)) {
                                Toast.makeText(context, strings.demoTrackNotPlayable, Toast.LENGTH_SHORT).show()
                            } else if (isExpanded) {
                                expandedSongId = null
                            } else {
                                expandedSongId = song.mediaId
                                viewModel.playSongInList(song, sortedSongs)
                                onSearchClose()
                            }
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAlbumView) {
                            val trackNum = song.mediaMetadata.trackNumber
                            val trackText = trackNum?.takeIf { it > 0 }?.toString() ?: index.toString()
                            androidx.compose.material3.Text(
                                text = trackText,
                                color = if (song.mediaId == currentMediaItem?.mediaId) MoriginalTheme.colors.accent else Color.White.copy(alpha = 0.5f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.W400,
                                modifier = Modifier.width(32.dp).padding(end = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            androidx.compose.material3.Text(
                                text = song.mediaMetadata.title?.toString() ?: "Unknown Title",
                                color = titleColor,
                                style = MoriginalTheme.typography.itemTitle,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            androidx.compose.material3.Text(
                                text = song.mediaMetadata.artist?.toString() ?: "Unknown Artist",
                                color = artistColor,
                                style = MoriginalTheme.typography.itemSubtitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = MetroSpacing.lineGap)
                            )
                        }
                    }

                    if (!isAlbumView) {
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 4.dp)
                            ) {
                                SongProgressSlider(viewModel)
                            }
                        }
                    }
                }
            }
        }

        addingSong?.let { song ->
            ItemActionsDialog(
                title = song.mediaMetadata.title?.toString() ?: "",
                actions = emptyList(),
                viewModel = viewModel,
                addSongs = listOf(song),
                onDismiss = { addingSong = null }
            )
        }
    }
}

// 開いた行の進み具合のバー。再生位置は毎秒変わるので、ここだけで読んで、描き直しをこのバーだけに留める
@Composable
private fun SongProgressSlider(viewModel: MainViewModel) {
    val currentPosition by viewModel.musicController.currentPosition.collectAsState()
    val duration by viewModel.musicController.duration.collectAsState()
    val progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
    val lightAccent = Color.White.copy(alpha = 0.3f).compositeOver(MoriginalTheme.colors.accent)

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    Slider(
        value = progress,
        onValueChange = { newProgress -> viewModel.musicController.seekTo((newProgress * duration).toLong()) },
        modifier = Modifier.fillMaxWidth().height(16.dp),
        thumb = {},
        colors = SliderDefaults.colors(activeTrackColor = lightAccent, inactiveTrackColor = Color.White.copy(alpha = 0.15f))
    )
}

// アーティストタブ
@Composable
fun ArtistsListTab(viewModel: MainViewModel, navController: NavController, header: (@Composable () -> Unit)? = null) {
    // 長押しで出すポップアップの相手（null なら出さない）
    var menuArtist by remember { mutableStateOf<String?>(null) }
    val allSongs by viewModel.sortedSongs.collectAsState()
    val columns by viewModel.artistGridColumns.collectAsState()
    val artists by viewModel.artists.collectAsState()
    val strings = LocalStrings.current
    val context = LocalContext.current

    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = MetroSpacing.pageMargin, top = if (header != null) 0.dp else 40.dp, end = MetroSpacing.pageMargin, bottom = MINI_PLAYER_CLEARANCE),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(ARTIST_ROW_GAP),
        modifier = Modifier.fillMaxSize().navigationBarsPadding()
    ) {
        // 行の間（ARTIST_ROW_GAP）は名前の下に余裕を持たせて広めにしてあるが、ページ名との間まで広がると
        // albums より一覧が下がって見える。ページ名の下だけ tileGap と同じ間にそろえる
        header?.let {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Box(modifier = Modifier.trimBottom(ARTIST_ROW_GAP - MetroSpacing.tileGap)) { it() }
            }
        }
        items(
            count = artists.size,
            key = { index -> artists[index].name }
        ) { index ->
            val artist = artists[index]
            ArtistCircleTile(
                artist = artist,
                songsLabel = strings.songsCount,
                modifier = Modifier
                    .metroEnter(index)
                    .metroTilt(),
                onLongClick = { menuArtist = artist.name }
            ) { artistName ->
                navController.navigate("artist_detail/${android.net.Uri.encode(artistName)}")
            }
        }
    }

    menuArtist?.let { name ->
        ItemActionsDialog(
            title = name,
            actions = listOf(pinAction(viewModel, "artist:$name")),
            viewModel = viewModel,
            addSongs = allSongs.filter { it.mediaMetadata.artist?.toString() == name },
            onDismiss = { menuArtist = null }
        )
    }
}

/** 長押しのポップアップに並べる「start にピン留め」（留めてあれば「start から外す」）。 */
@Composable
internal fun pinAction(viewModel: MainViewModel, key: String): Pair<String, () -> Unit> {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val pinned by viewModel.pinnedItems.collectAsState()
    val label = if (key in pinned) strings.unpinFromStart else strings.pinToStart
    return label to { togglePinWithToast(context, viewModel, key) }
}

/** start ページへのピン留めを切り替え、結果をトーストで知らせる。 */
internal fun togglePinWithToast(context: android.content.Context, viewModel: MainViewModel, key: String) {
    val strings = stringsFor(viewModel.language.value)
    val pinned = viewModel.togglePinned(key)
    Toast.makeText(context, if (pinned) strings.pinnedToStart else strings.unpinnedFromStart, Toast.LENGTH_SHORT).show()
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ArtistCircleTile(
    artist: ArtistItem,
    songsLabel: String,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: (String) -> Unit
) {
    val context = LocalContext.current
    val imageModel: Any? = artist.representativeArtworkUri

    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onLongClick = onLongClick) { onClick(artist.name) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 円形アバター
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(MoriginalTheme.colors.accent),
            contentAlignment = Alignment.Center
        ) {
            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = artist.name.take(1).uppercase(),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.W100,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // アーティスト名
        Text(
            text = artist.name,
            style = MoriginalTheme.typography.caption,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        )

        // 曲数
        Text(
            text = "${artist.songCount} $songsLabel",
            style = MoriginalTheme.typography.tileSubtitle,
            color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = MetroSpacing.lineGap)
        )
    }
}

// アルバムタブ
@Composable
fun AlbumsGridTab(songs: List<MediaItem>, navController: NavController, viewModel: MainViewModel, header: (@Composable () -> Unit)? = null) {
    // 長押しで出すポップアップの相手（アルバム名。null なら出さない）
    var menuAlbum by remember { mutableStateOf<String?>(null) }
    val columns by viewModel.albumGridColumns.collectAsState()
    val context = LocalContext.current
    val albums = songs.distinctBy { it.mediaMetadata.albumTitle?.toString()?.takeIf { s -> s.isNotBlank() } ?: "Unknown Album" }.sortedBy { (it.mediaMetadata.albumTitle?.toString() ?: "Unknown Album").lowercase() }
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = MetroSpacing.pageMargin, top = if (header != null) 0.dp else 40.dp, end = MetroSpacing.pageMargin, bottom = MINI_PLAYER_CLEARANCE),
        horizontalArrangement = Arrangement.spacedBy(MetroSpacing.tileGap),
        verticalArrangement = Arrangement.spacedBy(MetroSpacing.tileGap),
        modifier = Modifier.fillMaxSize().navigationBarsPadding()
    ) {
        header?.let { item(key = "header", span = { GridItemSpan(maxLineSpan) }) { it() } }
        items(
            count = albums.size,
            key = { index -> albums[index].mediaId }
        ) { index ->
            val albumItem = albums[index]
            AlbumTile(
                albumItem = albumItem,
                modifier = Modifier.metroEnter(index).metroTilt(),
                onLongClick = { menuAlbum = albumItem.mediaMetadata.albumTitle?.toString() ?: "Unknown Album" }
            ) { title ->
                navController.navigate("album_detail/${android.net.Uri.encode(title)}")
            }
        }
    }

    menuAlbum?.let { title -> AlbumActionsDialog(title, songs, viewModel) { menuAlbum = null } }
}

/** アルバムを長押ししたときのポップアップ（albums のページと start の「最近追加」で共通）。 */
@Composable
internal fun AlbumActionsDialog(title: String, songs: List<MediaItem>, viewModel: MainViewModel, onDismiss: () -> Unit) {
    ItemActionsDialog(
        title = title,
        actions = listOf(pinAction(viewModel, "album:$title")),
        viewModel = viewModel,
        addSongs = songs.filter { it.mediaMetadata.albumTitle?.toString() == title }
            .sortedBy { it.mediaMetadata.trackNumber ?: 0 },
        onDismiss = onDismiss
    )
}

/**
 * playlists のページ。作ったプレイリストと端末内の m3u を、アルバムと同じタイルで並べる。
 * ページ名の下の「+ 新しいプレイリスト」で空のプレイリストを作れる。長押しで start にピン留め。
 */
@Composable
fun PlaylistsGridTab(viewModel: MainViewModel, navController: NavController, header: (@Composable () -> Unit)? = null) {
    val columns by viewModel.albumGridColumns.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val strings = LocalStrings.current
    val context = LocalContext.current
    var creating by remember { mutableStateOf(false) }
    // 長押しで出すポップアップの相手と、そこから開く名前の変更・削除の確認
    var menuPlaylist by remember { mutableStateOf<io.github.drawerdev.musicplayer.ui.PlaylistItem?>(null) }
    var renaming by remember { mutableStateOf<io.github.drawerdev.musicplayer.ui.PlaylistItem?>(null) }
    var deleting by remember { mutableStateOf<io.github.drawerdev.musicplayer.ui.PlaylistItem?>(null) }

    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = MetroSpacing.pageMargin, top = if (header != null) 0.dp else 40.dp, end = MetroSpacing.pageMargin, bottom = MINI_PLAYER_CLEARANCE),
        horizontalArrangement = Arrangement.spacedBy(MetroSpacing.tileGap),
        verticalArrangement = Arrangement.spacedBy(MetroSpacing.tileGap),
        modifier = Modifier.fillMaxSize().navigationBarsPadding()
    ) {
        header?.let { item(key = "header", span = { GridItemSpan(maxLineSpan) }) { it() } }
        // ページ名の下の操作。「playlists」は p・y の下に伸びる部分があるので、
        // tracks（下に伸びる字が無い）ほどは詰めない。詰めると字の下端と重なる
        item(key = "actions", span = { GridItemSpan(maxLineSpan) }) {
            Box(modifier = Modifier.trimTop(4.dp).padding(bottom = MetroSpacing.tileGap)) {
                TextLink(label = "+ ${strings.newPlaylist}", color = MoriginalTheme.colors.accent) { creating = true }
            }
        }
        if (playlists.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = strings.playlistHint,
                    color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                    style = MoriginalTheme.typography.itemSubtitle
                )
            }
        }
        items(
            count = playlists.size,
            key = { index -> playlists[index].id }
        ) { index ->
            val playlist = playlists[index]
            PlaylistTile(
                name = playlist.name,
                subtitle = "${playlist.songs.size} ${strings.songsCount}",
                artworks = playlistArtworks(playlist.songs),
                modifier = Modifier.metroEnter(index).metroTilt(),
                onLongClick = { menuPlaylist = playlist }
            ) {
                navController.navigate("playlist_detail/${android.net.Uri.encode(playlist.id)}")
            }
        }
    }

    menuPlaylist?.let { p ->
        ItemActionsDialog(
            title = p.name,
            actions = buildList {
                add(pinAction(viewModel, "playlist:${p.id}"))
                // m3u はファイルが元なので、名前の変更・削除はアプリで作ったものだけ
                if (p.isUser) {
                    add(strings.renamePlaylist to { renaming = p })
                    add(strings.deletePlaylist to { deleting = p })
                }
            },
            viewModel = viewModel,
            onDismiss = { menuPlaylist = null }
        )
    }
    renaming?.let { p ->
        RenamePlaylistDialog(
            currentName = p.name,
            onRename = { viewModel.renamePlaylist(p.id, it) },
            onDismiss = { renaming = null }
        )
    }
    deleting?.let { p ->
        ConfirmDialog(
            message = strings.deletePlaylistConfirm.format(p.name),
            confirmLabel = strings.deletePlaylist,
            onConfirm = { viewModel.deletePlaylist(p.id) },
            onDismiss = { deleting = null }
        )
    }

    if (creating) {
        CreatePlaylistDialog(
            onCreate = { name ->
                val id = viewModel.createPlaylist(name, emptyList())
                navController.navigate("playlist_detail/${android.net.Uri.encode(id)}")
            },
            onDismiss = { creating = false }
        )
    }
}

/** プレイリストのタイルに重ねるジャケット。同じアルバムの曲が続いても同じ絵を重ねないよう、アルバムごとに 1 枚、最大 3 枚。 */
internal fun playlistArtworks(songs: List<MediaItem>): List<Any> =
    songs.distinctBy { it.mediaMetadata.albumTitle?.toString() ?: it.mediaId }
        .mapNotNull { it.mediaMetadata.artworkUri }
        .take(3)

/**
 * ジャケットを 3 枚、右上へ [step] ずつずらして重ねた絵（いちばん手前が 1 枚目）。
 * 渡された枠（正方形）の中に収めるので、まわりのタイルと外形の大きさは変わらない。手前の板は枠より 2×[step] 小さい。
 * ジャケットが 3 枚に満たないときは、奥の板をアクセント色で埋めて、重なりの形は崩さない。
 * [front] は手前の板の上に描く（名前など）。
 */
@Composable
internal fun StackedArtwork(
    artworks: List<Any>,
    modifier: Modifier = Modifier,
    step: Dp = 6.dp,
    front: @Composable BoxScope.() -> Unit = {}
) {
    val accent = MoriginalTheme.colors.accent
    Box(modifier = modifier) {
        // 奥（k = 2）から手前（k = 0）へ描く。k が大きいほど右上へずれ、暗くなる
        for (k in 2 downTo 0) {
            val art = artworks.getOrNull(k)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = step * k, top = step * (2 - k), end = step * (2 - k), bottom = step * k)
                    .background(if (k == 0) accent else lerp(accent, Color.Black, 0.25f * k))
            ) {
                if (art != null) {
                    AsyncImage(model = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                if (k > 0) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f * k)))
                }
            }
        }
        Box(
            modifier = Modifier.fillMaxSize().padding(top = step * 2, end = step * 2),
            content = front
        )
    }
}

/** プレイリストのタイル（playlists のページ）。重ねたジャケットの手前の板に、アルバムのタイルと同じ形で名前を載せる。 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PlaylistTile(
    name: String,
    subtitle: String,
    artworks: List<Any>,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    StackedArtwork(
        artworks = artworks,
        modifier = modifier
            .aspectRatio(1f)
            .combinedClickable(onLongClick = onLongClick) { onClick() }
    ) {
        if (artworks.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.55f))))
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = name.take(1).uppercase(), fontSize = 40.sp, fontWeight = FontWeight.W100, color = Color.White.copy(alpha = 0.8f))
            }
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(8.dp)) {
            val tileTextShadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 1f), blurRadius = 6f)
            Text(
                text = name,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MoriginalTheme.typography.caption.copy(shadow = tileTextShadow)
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = MetroSpacing.lineGap),
                style = MoriginalTheme.typography.tileSubtitle.copy(shadow = tileTextShadow)
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AlbumTile(
    albumItem: MediaItem,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: (String) -> Unit
) {
    val albumTitle = albumItem.mediaMetadata.albumTitle?.toString() ?: "Unknown Album"
    val artistName = albumItem.mediaMetadata.artist?.toString() ?: "Unknown Artist"
    val artworkUri = albumItem.mediaMetadata.artworkUri
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(MoriginalTheme.colors.accent)
            .combinedClickable(onLongClick = onLongClick) { onClick(albumTitle) },
        contentAlignment = Alignment.BottomStart
    ) {
        if (artworkUri != null) {
            AsyncImage(model = artworkUri, contentDescription = "Album Art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            // 全面を暗くするのをやめ、文字が乗る下半分だけにグラデーションを敷く。
            // アート自体は素の明るさのまま見える。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = albumTitle.take(1).uppercase(), fontSize = 48.sp, fontWeight = FontWeight.W100, color = Color.White.copy(alpha = 0.8f))
            }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            val tileTextShadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 1f), blurRadius = 6f)
            Text(
                text = albumTitle,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MoriginalTheme.typography.caption.copy(shadow = tileTextShadow)
            )
            Text(
                text = artistName,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = MetroSpacing.lineGap),
                style = MoriginalTheme.typography.tileSubtitle.copy(shadow = tileTextShadow)
            )
        }
    }
}

// 【③ ミニプレイヤー】
@Composable
fun MiniPlayer(
    mediaItem: MediaItem,
    isPlaying: Boolean,
    currentPosition: Long,
    duration: Long,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val title = mediaItem.mediaMetadata.title?.toString() ?: "Unknown"
    val artist = mediaItem.mediaMetadata.artist?.toString() ?: ""
    val artworkUri = mediaItem.mediaMetadata.artworkUri

    val progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
    
    // 【① Brightened Accent Color】
    val lightAccent = Color.White.copy(alpha = 0.3f).compositeOver(MoriginalTheme.colors.accent)

    Column(
        modifier = modifier
            // 背景：純黒に近い半透明（alpha 0.92f程度）
            .background(Color.Black.copy(alpha = 0.92f))
            .height(110.dp) // 高さ：約100〜120dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左：アルバムアート（60×60dp、角丸8dp）
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MoriginalTheme.colors.accent),
                contentAlignment = Alignment.Center
            ) {
                if (artworkUri != null) {
                    AsyncImage(
                        model = artworkUri,
                        contentDescription = "Album Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // アクセントカラーの正方形に、曲名の頭文字1文字をThinウェイトで中央表示
                    Text(
                        text = title.take(1).uppercase(),
                        fontWeight = FontWeight.W100,
                        fontSize = 32.sp,
                        color = Color.White
                    )
                }
            }

            // 中央：テキスト情報
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                // 曲名（白・Bold・14sp）
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (artist.isNotEmpty()) {
                    // アーティスト名（白・alpha 0.6f・12sp）
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            // 【④ 右：再生コントローラー】
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White
                    )
                }
            }
        }
        
        // 【⑤ 再生時間バー（Slider）】
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        Slider(
            value = progress,
            onValueChange = { newProgress -> 
                val newPosition = (newProgress * duration).toLong()
                onSeek(newPosition)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(16.dp), // 高さを抑えてコンパクトに
            thumb = {
                Box(modifier = Modifier.size(0.dp)) // 完全非表示
            },
            colors = SliderDefaults.colors(
                activeTrackColor = lightAccent,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f)
            )
        )
    }
}

/**
 * パノラマのページ名。各ページの一覧の先頭に置き、中身と一緒に上へ流れる。
 * 読ませるラベルではなく背景の層として、薄く大きく出して右端ははみ出させる。
 */
@Composable
fun PanoramaTitle(text: String, pageOffset: () -> Float) {
    val style = MoriginalTheme.typography.panoramaTitle
    // 上の詰め幅は文字の大きさに比例させる（112sp で 24dp）
    Box(modifier = Modifier.fillMaxWidth().trimTop(24.dp * (style.fontSize.value / 112f))) {
        Text(
            text = text,
            style = style,
            color = MoriginalTheme.colors.accent.copy(alpha = 0.45f),
            softWrap = false,
            maxLines = 1,
            modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .panoramaParallax(pageOffset)
        )
    }
}

/**
 * 下の層の画面の左上の「←」。どの階層にいるかを一目で分かるようにする。
 * 押せる範囲は 48dp の正方形で、矢印の左端は画面の左の余白（pageMargin）にそろえる。
 */
@Composable
fun DetailBackButton(onBack: () -> Unit) {
    val strings = LocalStrings.current
    Box(
        modifier = Modifier
            .offset(x = (-12).dp)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = strings.back,
            tint = Color.White
        )
    }
}

/** 下の層の画面の頭。「←」の行の下に画面名を置く。どの画面でも画面名が同じ高さになる。 */
@Composable
fun DetailHeader(title: String, onBack: () -> Unit) {
    Column {
        DetailBackButton(onBack)
        DetailTitle(title)
    }
}

/**
 * 下の層の画面名（アーティスト名、プレイリスト名、licenses、equalizer）。
 * パノラマのページ名と同じく、右端ははみ出させて切る。
 */
@Composable
fun DetailTitle(text: String) {
    val style = MoriginalTheme.typography.detailTitle
    // 上の詰め幅は文字の大きさに比例させる（64sp で 12dp）
    Box(modifier = Modifier.fillMaxWidth().trimTop(12.dp * (style.fontSize.value / 64f))) {
        Text(
            text = text,
            style = style,
            color = MoriginalTheme.colors.accent,
            softWrap = false,
            maxLines = 1,
            modifier = Modifier.wrapContentWidth(align = Alignment.Start, unbounded = true)
        )
    }
}

/** artists の円のタイルの行どうしの間 */
private val ARTIST_ROW_GAP = 20.dp

/** 下の余白を詰める。中身はそのまま描き、下に続くものを [amount] だけ上へ寄せる。 */
fun Modifier.trimBottom(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val cut = amount.roundToPx().coerceAtMost(placeable.height)
    layout(placeable.width, placeable.height - cut) { placeable.place(0, 0) }
}

/**
 * 大きな文字の上にある、フォントの行の余白を詰める。文字はそのぶん上にはみ出して描かれる。
 * 上の余白が広すぎると見出しが下がって見えるので、ページ名と時計に使う。
 */
fun Modifier.trimTop(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val cut = amount.roundToPx().coerceAtMost(placeable.height)
    layout(placeable.width, placeable.height - cut) { placeable.place(0, -cut) }
}

/** 横スワイプのとき、ページ名を中身より遅く動かす。パノラマの奥行きを出す。 */
fun Modifier.panoramaParallax(pageOffset: () -> Float): Modifier = composed {
    if (!io.github.drawerdev.musicplayer.core.designsystem.component.LocalMetroAnimations.current) return@composed this
    val screenWidthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    graphicsLayer { translationX = pageOffset().coerceIn(-1f, 1f) * screenWidthPx * 0.4f }
}

/** tracks のページ名の下に並ぶ、検索・並べ替えの文字リンク。 */
@Composable
private fun TracksTitleActions(
    viewModel: MainViewModel,
    isSearchVisible: Boolean,
    onToggleSearch: () -> Unit
) {
    val strings = LocalStrings.current
    val sortCriteria by viewModel.songsSortCriteria.collectAsState()
    val sortAscending by viewModel.songsSortAscending.collectAsState()
    var isSortMenuExpanded by remember { mutableStateOf(false) }
    val accent = MoriginalTheme.colors.accent

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        TextLink(
            label = strings.search,
            color = if (isSearchVisible) accent else Color.White.copy(alpha = 0.85f),
            onClick = onToggleSearch
        )
        Box {
            TextLink(
                label = (if (sortCriteria == "DATE_ADDED") strings.sortByDateAdded else strings.sortByTitle) + " ▾",
                onClick = { isSortMenuExpanded = true }
            )
            androidx.compose.material3.DropdownMenu(
                expanded = isSortMenuExpanded,
                onDismissRequest = { isSortMenuExpanded = false },
                modifier = Modifier.background(Color(0xFF222222))
            ) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(strings.sortByTitle, color = if (sortCriteria == "TITLE") accent else Color.White) },
                    onClick = { viewModel.setSongsSortCriteria("TITLE"); isSortMenuExpanded = false }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(strings.sortByDateAdded, color = if (sortCriteria == "DATE_ADDED") accent else Color.White) },
                    onClick = { viewModel.setSongsSortCriteria("DATE_ADDED"); isSortMenuExpanded = false }
                )
            }
        }
        TextLink(
            label = if (sortAscending) strings.ascending else strings.descending,
            onClick = { viewModel.toggleSongsSortAscending() }
        )
    }
}

/**
 * ホームと再生画面で共通の背景。上のほうにアクセント色の光があり、下は黒に落ちる。
 * 光はアクセント色を黒に混ぜて作るので、赤や黄色を選んでもその色の光になる。
 * 紫のような暗い色でも分かるよう、中心はアクセント色を 4 割ほど混ぜる。
 */
@Composable
fun deepTealGlow(): Brush {
    val accent = MoriginalTheme.colors.accent
    return remember(accent) {
        val colors = listOf(
            lerp(Color.Black, accent, 0.42f),
            lerp(Color.Black, accent, 0.16f),
            Color.Black
        )
        // 光の中心と半径は画面の大きさに対する割合で決める。画素数で固定すると、小さい画面では
        // 全体が光の中心付近の色だけになり、グラデーションが見えなくなる
        object : ShaderBrush() {
            override fun createShader(size: Size): Shader = RadialGradientShader(
                center = Offset(size.width, size.height * GLOW_CENTER_Y),
                radius = maxOf(size.width, size.height) * GLOW_RADIUS,
                colors = colors
            )
        }
    }
}

// SO-02J（720×1280）で、中心を上から 400px・半径 1500px にしていたときの見た目に合わせた割合
private const val GLOW_CENTER_Y = 0.31f
private const val GLOW_RADIUS = 1.17f
