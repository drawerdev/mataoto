package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** ミニプレーヤーの CD の大きさ（段の番号 0=小 1=標準 2=大）。 */
val MINI_DISC_SIZES_DP = listOf(46, 76, 100)
const val MINI_DISC_STANDARD_STEP = 1
const val MINI_DISC_STANDARD_DP = 76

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

// 帯の中に収まる CD の右端と、カプセルの右端のすき間
private val INSIDE_END_GAP = 9.dp

/** 「小」の CD は帯の中に全部収まる。それより大きい CD は帯の上へはみ出し、右端からのぞく。 */
fun isMiniDiscInside(disc: Dp): Boolean = disc <= MINI_DISC_SIZES_DP.first().dp

/** 帯の上へはみ出す高さ */
fun miniDiscOverhang(disc: Dp): Dp = if (isMiniDiscInside(disc)) 0.dp else disc * 0.1f

/** 画面の右端（インセットを除く）から CD の左端まで。[sideGap] はカプセルの左右のすき間。 */
fun miniDiscLeftFromEnd(disc: Dp, sideGap: Dp): Dp =
    if (isMiniDiscInside(disc)) sideGap + INSIDE_END_GAP + disc else disc * 0.9f

/** 画面の右端（インセットを除く）から CD の中心まで */
fun miniDiscCenterFromEnd(disc: Dp, sideGap: Dp): Dp =
    if (isMiniDiscInside(disc)) sideGap + INSIDE_END_GAP + disc / 2 else disc * 0.4f

/** 帯の上端から CD の中心まで */
fun miniDiscCenterFromBandTop(disc: Dp): Dp =
    if (isMiniDiscInside(disc)) MINI_PLAYER_BAND_HEIGHT / 2 else disc * 0.4f

/** 画面の右端（インセットを除く）から、進み具合の線の右の終わりまで */
fun miniProgressEndFromEnd(disc: Dp, sideGap: Dp, capsuleRadius: Dp): Dp =
    if (isMiniDiscInside(disc)) sideGap + capsuleRadius else disc * 0.7f

/**
 * 段と画面の幅・画面の端から文字の左端まで（[textStartDp]）から CD の大きさを決める。
 * 大より大きい段（以前の「特大」）は大、負の段は標準として扱う。
 */
fun miniDiscSizeDp(step: Int, screenWidthDp: Int, textStartDp: Int): Int {
    val size = MINI_DISC_SIZES_DP.getOrElse(step.coerceAtMost(MINI_DISC_SIZES_DP.lastIndex)) { MINI_DISC_STANDARD_DP }
    // 小は帯の中に収まるので、上限の計算をしない
    if (size == MINI_DISC_SIZES_DP.first()) return size
    val rest = screenWidthDp - textStartDp - TEXT_GAP_DP - BUTTONS_DP - MIN_TEXT_DP
    // CD のうち帯の幅を使うのは 0.9 倍（中心が右端から 0.4、半径が 0.5）
    val max = maxOf(MIN_CAP_DP, rest * 10 / 9)
    return minOf(size, max)
}

val LocalMiniPlayerDiscSize = compositionLocalOf { MINI_DISC_STANDARD_DP.dp }

/** 画面下のミニプレイヤーに隠れないよう、各ページの一覧の末尾に空ける高さ。 */
@Composable
@ReadOnlyComposable
fun miniPlayerClearance(): Dp = MINI_PLAYER_BAND_HEIGHT + MINI_PLAYER_BOTTOM_GAP + miniDiscOverhang(LocalMiniPlayerDiscSize.current) + 16.dp
