package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** ミニプレーヤーの CD の大きさ（段の番号 0=小 1=標準 2=大 3=特大）。 */
val MINI_DISC_SIZES_DP = listOf(76, 100, 124, 148)
const val MINI_DISC_STANDARD_STEP = 1
const val MINI_DISC_STANDARD_DP = 100

/** ミニプレーヤーの帯の高さ（GlobalPlayerControlsFab） */
val MINI_PLAYER_BAND_HEIGHT = 64.dp

/** カプセルの下のすき間 */
val MINI_PLAYER_BOTTOM_GAP = 12.dp

/** カプセルの左右のすき間。余白 [pageMargin] が 24dp より小さい画面では詰める。 */
fun miniPlayerSideGap(pageMargin: Dp): Dp = if (pageMargin < 24.dp) 10.dp else 16.dp

/** カプセルの左端から文字まで */
fun miniPlayerTextInset(pageMargin: Dp): Dp = if (pageMargin < 24.dp) 16.dp else 18.dp

// 帯の中で CD・余白のほかに使う幅（GlobalPlayerControlsFab と合わせる）
private const val TEXT_GAP_DP = 4
private const val BUTTONS_DP = 48 * 2
private const val MIN_TEXT_DP = 110
private const val MIN_CAP_DP = 56

/** 段と画面の幅・画面の端から文字の左端まで（[textStartDp]）から CD の大きさを決める。範囲外の段は標準として扱う。 */
fun miniDiscSizeDp(step: Int, screenWidthDp: Int, textStartDp: Int): Int {
    val size = MINI_DISC_SIZES_DP.getOrElse(step) { MINI_DISC_STANDARD_DP }
    val rest = screenWidthDp - textStartDp - TEXT_GAP_DP - BUTTONS_DP - MIN_TEXT_DP
    // CD のうち帯の幅を使うのは 0.9 倍（中心が右端から 0.4、半径が 0.5）
    val max = maxOf(MIN_CAP_DP, rest * 10 / 9)
    return minOf(size, max)
}

val LocalMiniPlayerDiscSize = compositionLocalOf { MINI_DISC_STANDARD_DP.dp }

/** 画面下のミニプレイヤーに隠れないよう、各ページの一覧の末尾に空ける高さ。 */
@Composable
@ReadOnlyComposable
fun miniPlayerClearance(): Dp = MINI_PLAYER_BAND_HEIGHT + MINI_PLAYER_BOTTOM_GAP + LocalMiniPlayerDiscSize.current * 0.1f + 16.dp
