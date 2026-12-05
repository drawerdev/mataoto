package io.github.drawerdev.musicplayer.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 文字の型。画面では fontSize を直に書かず、ここから選ぶ。
 *
 * | 型 | 大きさ | 使う所 |
 * |---|---|---|
 * | panoramaTitle | 112 | パノラマのページ名（tracks、artists など） |
 * | detailTitle | 64 | 下の層の画面名（アーティスト名、プレイリスト名、licenses、equalizer） |
 * | pageTitle | 48 | 旧来の型。MetroPageTitle 用 |
 * | sectionTitle | 20 | ページの中の見出し（pinned、player device など） |
 * | itemTitle | 16 | 行の名前（曲名、設定の項目） |
 * | itemSubtitle | 13 | 行の補足（アーティスト名、設定の説明）、小見出し |
 * | caption | 12 | タイルの名前 |
 * | tileSubtitle | 11 | タイルの補足（曲数、アーティスト名） |
 *
 * 幅の狭い画面では [compactMetroTypography] を使う（panoramaTitle 80、detailTitle 44。ほかは同じ）。
 */
data class MetroTypography(
    val panoramaTitle: TextStyle,
    val detailTitle: TextStyle,
    val pageTitle: TextStyle,
    val sectionTitle: TextStyle,
    val itemTitle: TextStyle,
    val itemSubtitle: TextStyle,
    val body: TextStyle,
    val caption: TextStyle,
    val tileSubtitle: TextStyle
)

val defaultMetroTypography = MetroTypography(
    panoramaTitle = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.W300,
        fontSize = 112.sp,
        letterSpacing = (-4).sp
    ),
    detailTitle = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.W300,
        fontSize = 64.sp,
        letterSpacing = (-2).sp
    ),
    pageTitle = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 48.sp,
        letterSpacing = (-1.5).sp
    ),
    sectionTitle = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.W300,
        fontSize = 20.sp,
        letterSpacing = 0.sp
    ),
    itemTitle = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp
    ),
    itemSubtitle = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.W400,
        fontSize = 13.sp
    ),
    body = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.5.sp
    ),
    caption = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp
    ),
    tileSubtitle = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.W400,
        fontSize = 11.sp
    )
)

/** 幅の狭い画面（320×480 など）用。大きな見出しだけ一段小さくし、一覧の文字は変えない（T-0007）。 */
val compactMetroTypography = defaultMetroTypography.copy(
    panoramaTitle = defaultMetroTypography.panoramaTitle.copy(fontSize = 80.sp),
    detailTitle = defaultMetroTypography.detailTitle.copy(fontSize = 44.sp)
)
