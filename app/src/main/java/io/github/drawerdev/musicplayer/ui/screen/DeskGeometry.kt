package io.github.drawerdev.musicplayer.ui.screen

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// 卓上画面の大きさと位置の計算。Android / Compose の型は使わない。
// 値はすべて px で、左右と下のシステムバーを除いた範囲の左上から測る。

data class DeskGeometryInput(
    val w: Float,
    val h: Float,
    val density: Float,
    val scaledDensity: Float,
    val statusBar: Float,
    val margin: Float,
    val compact: Boolean,
    val ampm: Boolean,
    // 文字の大きさ 1px あたりの幅と高さ
    val clockEm: Float,
    val digitEm: Float,
    val ampmEm: Float,
    val lineEm: Float,
    val titleEm: Float
)

data class DeskGeometry(
    val landscape: Boolean,
    val d: Float,
    val cx: Float,
    val cy: Float,
    val r: Float,
    /** 度 */
    val halfAngle: Float,
    /** sp から px（縮めた後） */
    val textScale: Float,
    val dateTop: Float,
    val dateBottom: Float,
    val dateRight: Float,
    val datePx: Float,
    val textWidth: Float,
    val limit: Float,
    val clockPx: Float,
    val ampmPx: Float,
    val clockTop: Float,
    val clockBottom: Float,
    val titlePx: Float,
    val titleTop: Float,
    val titleBottom: Float,
    val titleLines: Int,
    val artistPx: Float,
    val artistTop: Float,
    val artistBottom: Float,
    /** 中心から前・次のボタンの中心まで */
    val controlGap: Float,
    val overlap: Boolean
)

private val ONE_LINE_SP = floatArrayOf(30f, 26f, 22f)
private val TWO_LINE_SP = floatArrayOf(26f, 22f, 18f)

// 焼き付きを避けるずらし（dp）。1 分ごとに進み、隣どうしの差は各軸 2 以下
private val SHIFT_X = intArrayOf(0, 2, 4, 4, 4, 2, 0, 0, 2)
private val SHIFT_Y = intArrayOf(0, 0, 0, 2, 4, 4, 4, 2, 2)

fun deskShiftDp(minute: Long): Pair<Int, Int> {
    val step = minute.mod(SHIFT_X.size.toLong()).toInt()
    return SHIFT_X[step] to SHIFT_Y[step]
}

fun solveDeskGeometry(input: DeskGeometryInput): DeskGeometry {
    val dp = input.density
    val m = input.margin
    val landscape = input.w > input.h
    val d = 1.3f * (if (landscape) input.h else input.w)
    val r = d * 0.5f + 10f * dp
    val cx: Float
    val cy: Float
    if (landscape) {
        // 右にナビゲーションバーがあっても、中心の再生ボタン（64dp）が収まるように
        cx = min(input.w - 0.06f * d, input.w - 48f * dp)
        cy = input.h * 0.5f
    } else {
        val v = min(0.63f * d, 0.46f * input.h)
        cx = input.w * 0.5f
        cy = input.h - v + d * 0.5f
    }
    val chord = (if (landscape) input.h else input.w) * 0.5f + 4f * dp
    val halfAngle = (asin(min(1.0, (chord / r).toDouble())) * 180.0 / PI).toFloat()
    val textWidth = if (landscape) cx - r - 12f * dp - m else input.w - 2f * m
    val limit = if (landscape) input.h - 16f * dp else cy - r - 10f * dp

    val full = fullClockPx(input, textWidth)
    // 2 回目からは、文字の拡大がとても大きいときだけ
    var pass = 0
    var textScale = input.scaledDensity
    var t = fitText(input, textScale, full, landscape, textWidth, limit)
    while (!t.fits && pass < 5) {
        pass++
        textScale = input.scaledDensity * (1f - 0.1f * pass)
        t = fitText(input, textScale, full, landscape, textWidth, limit)
    }

    var dateRight = input.w - m
    if (landscape) {
        val dy = cy - t.dateBottom
        if (abs(dy) < r) dateRight = min(dateRight, cx - sqrt(r * r - dy * dy) - 10f * dp)
    }
    // 横はボタン（半径 32dp）がハブ（半径 0.1375d）に重ならず、画面からも出ないように
    val controlGap = if (landscape) {
        max(72f * dp, min(0.1375f * d + 36f * dp, input.h * 0.5f - 36f * dp))
    } else {
        max(80f * dp, 0.32f * input.w)
    }
    val overlap = t.clockTop < t.dateBottom - 0.5f || t.titleTop < t.clockBottom - 0.5f ||
        t.artistTop < t.titleBottom - 0.5f || t.artistBottom > limit + 0.5f

    return DeskGeometry(
        landscape = landscape, d = d, cx = cx, cy = cy, r = r, halfAngle = halfAngle,
        textScale = textScale, dateTop = t.dateTop, dateBottom = t.dateBottom,
        dateRight = dateRight, datePx = t.datePx, textWidth = textWidth, limit = limit,
        clockPx = t.clockPx, ampmPx = max(12f * dp, 0.16f * t.clockPx),
        clockTop = t.clockTop, clockBottom = t.clockBottom,
        titlePx = t.titlePx, titleTop = t.titleTop, titleBottom = t.titleBottom,
        titleLines = t.titleLines, artistPx = t.artistPx, artistTop = t.artistTop,
        artistBottom = t.artistBottom, controlGap = controlGap, overlap = overlap
    )
}

private fun fullClockPx(input: DeskGeometryInput, width: Float): Float {
    if (!input.ampm) return width / input.clockEm
    val gap = 6f * input.density
    var px = (width - gap) / (input.clockEm + 0.16f * input.ampmEm)
    val minAmpm = 12f * input.density
    if (0.16f * px < minAmpm) px = (width - gap - minAmpm * input.ampmEm) / input.clockEm
    return px
}

private class TextBlock(
    val fits: Boolean,
    val datePx: Float,
    val dateTop: Float,
    val dateBottom: Float,
    val clockPx: Float,
    val clockTop: Float,
    val clockBottom: Float,
    val titlePx: Float,
    val titleTop: Float,
    val titleBottom: Float,
    val titleLines: Int,
    val artistPx: Float,
    val artistTop: Float,
    val artistBottom: Float
)

/** 文字の拡大 [s] ですべてを置く。時計が小さくなりすぎるときは fits = false。 */
private fun fitText(
    input: DeskGeometryInput,
    s: Float,
    full: Float,
    landscape: Boolean,
    textWidth: Float,
    limit: Float
): TextBlock {
    val dp = input.density
    val datePx = 14f * s
    val dateTop = input.statusBar + (if (input.compact) 8f else 14f) * dp
    val dateBottom = dateTop + datePx * input.lineEm

    var g1 = 18f * dp
    var g2 = 24f * dp
    val ag = 2f * dp
    var ch = full * input.digitEm
    var found = false
    var artistSp = 16f
    var titlePx = 0f
    var titleLines = 1
    // 時計を full のままにして、曲名が n 行で高さに入るか
    fun fitsHeight(n: Int, px: Float, gap1: Float, gap2: Float) =
        (n * px + artistSp * s) * input.lineEm <= limit - dateBottom - gap1 - gap2 - ch - ag
    for (sp in ONE_LINE_SP) {
        val px = sp * s
        if (input.titleEm * px <= textWidth && fitsHeight(1, px, g1, g2)) {
            titlePx = px
            found = true
            break
        }
    }
    // 長い曲名を途中で切らないために、小さくして 2 行にする（余白を詰めてもよい）。
    // 2 行に全部入る大きさを先に探し、どれにも入らなければ、高さに入る一番大きい物にする
    var i = 0
    while (i < TWO_LINE_SP.size * 2 && !found) {
        val px = TWO_LINE_SP[i % TWO_LINE_SP.size] * s
        val whole = i < TWO_LINE_SP.size
        i++
        if (input.titleEm * px <= textWidth) continue
        // 折り返しで 1 文字分までは余る
        if (whole && input.titleEm * px > 2f * textWidth - px) continue
        if (!fitsHeight(2, px, g1, g2)) {
            if (!fitsHeight(2, px, 10f * dp, 12f * dp)) continue
            g1 = 10f * dp
            g2 = 12f * dp
        }
        titlePx = px
        titleLines = 2
        found = true
    }
    var ok = true
    var clockPx = full
    if (!found) {
        artistSp = 14f
        titlePx = 22f * s
        val textH = (titlePx + artistSp * s) * input.lineEm + ag
        var free = limit - dateBottom - g1 - g2 - textH
        if (free < ch) {
            g1 = 10f * dp
            g2 = 12f * dp
            free = limit - dateBottom - g1 - g2 - textH
        }
        ok = free >= min(ch, 32f * dp * input.digitEm)
        ch = max(1f, min(ch, free))
        clockPx = ch / input.digitEm
    }
    val artistPx = artistSp * s

    val titleH = titleLines * titlePx * input.lineEm
    val artistH = artistPx * input.lineEm
    val extra = max(0f, limit - dateBottom - g1 - ch - g2 - titleH - ag - artistH)
    val clockTop: Float
    if (landscape) {
        // 時計と曲名のまとまりは、縦の中央あたりに置く
        val group = ch + g2 + titleH + ag + artistH
        clockTop = max(dateBottom + g1, min((input.h - group) * 0.5f, limit - group))
    } else {
        clockTop = dateBottom + g1 + extra * g1 / (g1 + g2)
        g2 += extra * g2 / (g1 + g2)
    }
    val clockBottom = clockTop + ch
    val titleTop = clockBottom + g2
    val titleBottom = titleTop + titleH
    val artistTop = titleBottom + ag
    return TextBlock(
        ok, datePx, dateTop, dateBottom, clockPx, clockTop, clockBottom,
        titlePx, titleTop, titleBottom, titleLines, artistPx, artistTop, artistTop + artistH
    )
}
