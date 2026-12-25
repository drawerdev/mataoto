package io.github.drawerdev.musicplayer.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

class DeskGeometryTest {
    // density 1 とするので、px = dp。em は Open Sans Light のおよその値
    private fun input(
        w: Float,
        h: Float,
        fontScale: Float = 1f,
        titleEm: Float = 3f,
        ampm: Boolean = false
    ) = DeskGeometryInput(
        w = w,
        h = h,
        density = 1f,
        scaledDensity = fontScale,
        statusBar = 24f,
        margin = if (w == 320f) 16f else 24f,
        compact = w == 320f,
        ampm = ampm,
        clockEm = 2.34f,
        digitEm = 0.714f,
        ampmEm = 1.4f,
        lineEm = 1.362f,
        titleEm = titleEm
    )

    @Test
    fun nothingOverlaps() {
        val screens = listOf(360f to 592f, 320f to 432f, 411f to 843f, 592f to 360f, 480f to 320f)
        for ((w, h) in screens) {
            for (scale in listOf(1f, 1.3f)) {
                for (titleEm in listOf(3f, 30f)) {
                    for (ampm in listOf(false, true)) {
                        val i = input(w, h, scale, titleEm, ampm)
                        val g = solveDeskGeometry(i)
                        val label = "${w}x$h scale=$scale titleEm=$titleEm ampm=$ampm $g"
                        assertFalse(label, g.overlap)
                        val clockWidth = i.clockEm * g.clockPx +
                            if (ampm) 6f + i.ampmEm * g.ampmPx else 0f
                        assertTrue(label, clockWidth <= g.textWidth + 0.01f)
                    }
                }
            }
        }
    }

    @Test
    fun portraitDisc() {
        val g = solveDeskGeometry(input(360f, 592f))
        assertFalse(g.landscape)
        assertEquals(468f, g.d, 0.01f)
        val visible = 592f - (g.cy - g.d / 2f)
        assertEquals(min(0.63f * g.d, 0.46f * 592f), visible, 0.01f)
    }

    private fun assertTwoLines(w: Float, h: Float, titleEm: Float) {
        val i = input(w, h, titleEm = titleEm)
        val g = solveDeskGeometry(i)
        val label = "${w}x$h titleEm=$titleEm $g"
        assertEquals(label, 2, g.titleLines)
        assertTrue(label, titleEm * g.titlePx <= 2f * g.textWidth)
        assertFalse(label, g.overlap)
        assertEquals(label, g.textWidth, i.clockEm * g.clockPx, 0.01f)
    }

    private fun assertOneLine(w: Float, h: Float, titleEm: Float, titlePx: Float) {
        val i = input(w, h, titleEm = titleEm)
        val g = solveDeskGeometry(i)
        val label = "${w}x$h titleEm=$titleEm $g"
        assertEquals(label, 1, g.titleLines)
        assertEquals(label, titlePx, g.titlePx, 0.01f)
        assertTrue(label, titleEm * g.titlePx <= g.textWidth)
        assertFalse(label, g.overlap)
        assertEquals(label, g.textWidth, i.clockEm * g.clockPx, 0.01f)
    }

    @Test
    fun longTitleTakesTwoLines() {
        assertTwoLines(360f, 592f, 20f)
    }

    @Test
    fun titleShrinksUntilTwoLinesHoldAllOfIt() {
        // 480x320 の横向き（右のバー 48）。26・22sp の 2 行では切れる長さ
        val g = solveDeskGeometry(input(432f, 320f, titleEm = 13f))
        assertEquals(2, g.titleLines)
        assertEquals(18f, g.titlePx, 0.01f)
        assertFalse(g.overlap)
    }

    @Test
    fun titleThatFitsOneLineIsNotWrapped() {
        assertOneLine(360f, 592f, 3f, 30f)
        // 12 文字は 26sp でちょうど 1 行に収まる
        assertOneLine(360f, 592f, 12f, 26f)
        // 320x432 は 2 行が高さに入らないので、22sp の 1 行
        assertOneLine(320f, 432f, 12f, 22f)
    }

    @Test
    fun landscapeControlsFit() {
        // 640x360 の端末で、右のバー（48）があるときと無いとき
        for ((w, cx) in listOf(592f to 544f, 640f to 592f)) {
            for (titleEm in listOf(3f, 20f)) {
                val i = input(w, 360f, titleEm = titleEm)
                val g = solveDeskGeometry(i)
                val label = "${w}x360 titleEm=$titleEm $g"
                assertEquals(label, cx, g.cx, 0.01f)
                assertTrue(label, g.cx + 32f <= w)
                assertTrue(label, g.controlGap >= 0.1375f * g.d + 32f)
                assertTrue(label, 360f * 0.5f - g.controlGap - 32f >= 0f)
                assertTrue(label, i.clockEm * g.clockPx <= g.textWidth + 0.01f)
                assertTrue(label, i.margin + g.textWidth < g.cx - g.r)
                assertFalse(label, g.overlap)
            }
        }
    }

    @Test
    fun shiftMovesLittleByLittle() {
        for (minute in 0L..20L) {
            val (x, y) = deskShiftDp(minute)
            val (nx, ny) = deskShiftDp(minute + 1)
            assertTrue(x in 0..4 && y in 0..4)
            assertTrue(abs(nx - x) <= 2 && abs(ny - y) <= 2)
            assertTrue(nx != x || ny != y)
        }
    }
}
