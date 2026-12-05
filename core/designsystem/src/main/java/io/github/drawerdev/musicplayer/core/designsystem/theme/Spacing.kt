package io.github.drawerdev.musicplayer.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 余白の型。画面では dp を直に書かず、ここから選ぶ（アイコンの大きさなど、部品の寸法は除く）。
 */
object MetroSpacing {
    /**
     * 画面の左右の余白。パノラマのページ名・一覧・設定・下の層の画面で同じにする。
     * 幅の狭い画面（[MoriginalTheme.isCompact]、320×480 など）では 16dp に詰める（T-0007）。
     */
    val pageMargin: Dp
        @Composable
        @ReadOnlyComposable
        get() = if (LocalCompactScreen.current) 16.dp else 24.dp

    /** ページの中の見出しの上（前のまとまりとの間） */
    val sectionGap = 40.dp

    /** 詰めて並べる画面（start）の見出しの上。上に文字リンクやタイルが来るので sectionGap では空きすぎる */
    val compactSectionGap = 24.dp

    /** 見出しと、その下の最初の行の間 */
    val headingGap = 16.dp

    /** 押せる行の上下。行と行の間はこの 2 倍になる */
    val rowPadding = 12.dp

    /** 一覧の項目どうしの間（曲の一覧など） */
    val itemGap = 16.dp

    /** 四角いタイルどうしの間（start のタイル、albums） */
    val tileGap = 8.dp

    /** 行の名前と補足の間 */
    val lineGap = 2.dp

    /** 文字の色の濃さ。補足・説明は secondary、さらに控えめな値は tertiary */
    const val secondaryAlpha = 0.6f
    const val tertiaryAlpha = 0.4f
}
