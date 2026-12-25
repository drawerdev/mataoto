package io.github.drawerdev.musicplayer.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroThemeType
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.core.player.data.themeDataStore
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import io.github.drawerdev.musicplayer.ui.screen.AlbumDetailScreen
import io.github.drawerdev.musicplayer.ui.screen.ArtistDetailScreen
import io.github.drawerdev.musicplayer.ui.screen.DeskClockScreen
import io.github.drawerdev.musicplayer.ui.screen.EqualizerScreen
import io.github.drawerdev.musicplayer.ui.screen.HomeScreen
import io.github.drawerdev.musicplayer.ui.screen.LicensesScreen
import io.github.drawerdev.musicplayer.ui.screen.LocalMiniPlayerDiscSize
import io.github.drawerdev.musicplayer.ui.screen.miniDiscSizeDp
import io.github.drawerdev.musicplayer.ui.screen.miniPlayerSideGap
import io.github.drawerdev.musicplayer.ui.screen.miniPlayerTextInset
import io.github.drawerdev.musicplayer.ui.screen.PlayerScreen
import io.github.drawerdev.musicplayer.ui.screen.PlaylistDetailScreen

/**
 * Root composable of the application.
 * Defines the navigation graph and wraps everything in MoriginalTheme.
 */
@Composable
fun MoriginalApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val accentColor by viewModel.accentColor.collectAsState()
    val language by viewModel.language.collectAsState()
    val animationsEnabled by viewModel.animationsEnabled.collectAsState()
    val miniPlayerDiscStep by viewModel.miniPlayerDiscSize.collectAsState()
    val goHomeRequests by viewModel.goHomeRequests.collectAsState()
    val openPlayerRequests by viewModel.openPlayerRequests.collectAsState()

    // ホームキー: どの画面にいても home（start ページ）へ戻す
    // 処理済みの回数を覚えておく。画面の回転などで作り直したときに、古い合図で home へ戻さないため
    var handledGoHome by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableIntStateOf(goHomeRequests)
    }
    androidx.compose.runtime.LaunchedEffect(goHomeRequests) {
        if (goHomeRequests > handledGoHome) {
            handledGoHome = goHomeRequests
            navController.popBackStack("home", inclusive = false)
        }
    }
    // 画面が消えたときの合図: 再生画面へ（すでに開いていれば何もしない）
    androidx.compose.runtime.LaunchedEffect(openPlayerRequests) {
        if (openPlayerRequests > 0 && navController.currentDestination?.route != "player") {
            navController.navigate("player") { launchSingleTop = true }
        }
    }

    // 表示言語とアニメーション設定を配る。切り替えると即座に全画面へ反映される。
    androidx.compose.runtime.CompositionLocalProvider(
        LocalStrings provides stringsFor(language),
        io.github.drawerdev.musicplayer.core.designsystem.component.LocalMetroAnimations provides animationsEnabled
    ) {
    // Force Deep Teal theme and apply user's accent color override
    MoriginalTheme(
        themeType = MetroThemeType.DEEP_TEAL,
        accentColorOverride = accentColor
    ) {
    // ミニプレーヤーの CD の大きさは余白（狭い画面かどうか）にもよるので、テーマの内側で配る
    val miniPlayerDiscDp = miniDiscSizeDp(
        miniPlayerDiscStep,
        LocalConfiguration.current.screenWidthDp,
        (miniPlayerSideGap(MetroSpacing.pageMargin) + miniPlayerTextInset(MetroSpacing.pageMargin)).value.toInt()
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalMiniPlayerDiscSize provides miniPlayerDiscDp.dp) {
        NavHost(navController = navController, startDestination = "home") {
            composable("home") {
                HomeScreen(navController = navController, viewModel = viewModel)
            }
            composable("player") {
                PlayerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popFrom(it) },
                    onOpenEqualizer = { navController.navigate("equalizer") },
                    onOpenClock = { navController.navigate("desk_clock") { launchSingleTop = true } }
                )
            }
            composable("artist_detail/{artistName}") { backStackEntry ->
                val artistName = backStackEntry.arguments?.getString("artistName") ?: ""
                val songs by viewModel.sortedSongs.collectAsState()
                ArtistDetailScreen(
                    artistName = artistName,
                    songs = songs,
                    viewModel = viewModel,
                    onBack = { navController.popFrom(backStackEntry) },
                    onOpenPlayer = { navController.navigate("player") }
                )
            }
            composable("album_detail/{albumTitle}") { backStackEntry ->
                val albumTitle = backStackEntry.arguments?.getString("albumTitle") ?: ""
                val songs by viewModel.sortedSongs.collectAsState()
                AlbumDetailScreen(
                    albumTitle = albumTitle,
                    songs = songs,
                    viewModel = viewModel,
                    onBack = { navController.popFrom(backStackEntry) },
                    onOpenPlayer = { navController.navigate("player") }
                )
            }
            composable("equalizer") {
                EqualizerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popFrom(it) }
                )
            }
            composable("licenses") {
                LicensesScreen(onBack = { navController.popFrom(it) })
            }
            composable("desk_clock") { entry ->
                DeskClockScreen(
                    viewModel = viewModel,
                    onBack = { navController.popFrom(entry) },
                    // 再生画面と時計を行き来しても画面が積み重ならないように、再生画面から来たときは戻る
                    onOpenPlayer = {
                        if (navController.previousBackStackEntry?.destination?.route == "player") {
                            navController.popFrom(entry)
                        } else {
                            navController.navigate("player")
                        }
                    }
                )
            }
            composable("playlist_detail/{playlistId}") { backStackEntry ->
                val playlistId = backStackEntry.arguments?.getString("playlistId") ?: ""
                PlaylistDetailScreen(
                    playlistId = playlistId,
                    viewModel = viewModel,
                    onBack = { navController.popFrom(backStackEntry) },
                    onOpenPlayer = { navController.navigate("player") }
                )
            }
        }
    }
    }
    }
}

/**
 * [entry] の画面から 1 つ戻る。その画面が表に出ているときだけ戻る。
 * 「←」を素早く続けて押すと、戻る途中の画面からもう 1 回戻ってホームまで外れ、何も無い真っ暗な画面になっていた。
 */
private fun androidx.navigation.NavController.popFrom(entry: androidx.navigation.NavBackStackEntry) {
    if (entry.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) popBackStack()
}
