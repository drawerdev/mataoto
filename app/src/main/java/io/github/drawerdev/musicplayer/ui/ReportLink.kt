package io.github.drawerdev.musicplayer.ui

import java.net.URLEncoder

/**
 * 設定の「動作を報告」で開く Google フォームの URL を作る。
 * 機種名・Android の版・アプリの版を事前入力した形にする（アプリは何も送らない。送るかは本人がブラウザで決める）。
 */
object ReportLink {
    const val FORM_URL =
        "https://docs.google.com/forms/d/e/1FAIpQLSf_zoyWq96qTkPaVP3LHtkUCGloQqXUa2P9kBcE_pbT9mfy3Q/viewform"

    // フォームの「事前入力したリンク」の entry 番号（2026-11-22 に公開のフォームから読み取った）
    const val ENTRY_DEVICE = "entry.1378793795"
    const val ENTRY_ANDROID = "entry.257651516"
    const val ENTRY_APP_VERSION = "entry.720732538"

    /** 「どのアプリか」（プルダウン）。値はフォームの選択肢と同じ綴りにする。空なら URL に足さない。 */
    const val ENTRY_APP_NAME = "entry.1539768578"
    const val APP_NAME = "Mataoto"

    fun build(
        manufacturer: String,
        model: String,
        androidVersion: String,
        appVersion: String,
        baseUrl: String = FORM_URL
    ): String {
        val sb = StringBuilder(baseUrl).append("?usp=pp_url")
        fun add(key: String, value: String) {
            if (key.isEmpty()) return
            sb.append('&').append(key).append('=').append(encode(value))
        }
        add(ENTRY_DEVICE, "$manufacturer $model".trim())
        add(ENTRY_ANDROID, androidVersion)
        add(ENTRY_APP_VERSION, appVersion)
        add(ENTRY_APP_NAME, APP_NAME)
        return sb.toString()
    }

    // URLEncoder は空白を + にする。フォームの事前入力でも %20 のほうが確実なので置き換える。
    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
