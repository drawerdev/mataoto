package io.github.drawerdev.musicplayer.core.designsystem.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.drawerdev.musicplayer.core.designsystem.R

/**
 * Open Sans をアプリに同梱して使う。
 *
 * 以前は Google Play 開発者サービス経由のダウンローダブルフォントを使っていたが、
 * フォントプロバイダが無い・古い端末（GApps非導入機やカスタムROM機、古いAndroid）では
 * 取得に失敗し、システム標準フォントへフォールバックしていた。
 * その結果 Light 指定が効かず、タブ見出しなどが太く表示されていた。
 * 同梱方式ならプロバイダに依存せず、どの端末でも同じウェイトで描画される。
 *
 * 【意図的なウェイトのずらし】
 * 画面全体の文字が主張しすぎるため、要求ウェイトより一段細いファイルを割り当てている。
 *   指定 Normal(400)   -> Light のファイル
 *   指定 Medium(500)   -> Regular のファイル
 *   指定 SemiBold(600) -> Medium のファイル
 *   指定 Bold(700)     -> SemiBold のファイル
 * Light(300) 以下はそのまま Light。タブ見出しは W300 指定なので見た目は変わらない。
 * 元の見た目に戻したい場合は、下の対応を一段ずつ戻せばよい。
 */
val OpenSansFontFamily = FontFamily(
    Font(R.font.open_sans_light, FontWeight.Light),
    Font(R.font.open_sans_light, FontWeight.Normal),
    Font(R.font.open_sans_regular, FontWeight.Medium),
    Font(R.font.open_sans_medium, FontWeight.SemiBold),
    Font(R.font.open_sans_semibold, FontWeight.Bold)
)
