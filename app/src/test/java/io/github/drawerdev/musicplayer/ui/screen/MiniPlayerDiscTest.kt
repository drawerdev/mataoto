package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniPlayerDiscTest {
    private fun sizes(width: Int, textStart: Int) = (0..2).map { miniDiscSizeDp(it, width, textStart) }

    @Test
    fun allStepsFitOn360dpAndWider() {
        assertEquals(listOf(46, 76, 100), sizes(360, 34))
        assertEquals(listOf(46, 76, 100), sizes(411, 34))
    }

    @Test
    fun largeIsCappedOn320dp() {
        assertEquals(listOf(46, 76, 93), sizes(320, 26))
    }

    @Test
    fun capIsNeverBelow56AndSmallStays46() {
        assertEquals(listOf(46, 56, 56), sizes(240, 26))
        assertEquals(46, miniDiscSizeDp(0, 100, 26))
    }

    @Test
    fun formerExtraLargeIsLargeAndNegativeIsStandard() {
        assertEquals(100, miniDiscSizeDp(3, 360, 34))
        assertEquals(100, miniDiscSizeDp(9, 360, 34))
        assertEquals(76, miniDiscSizeDp(-1, 360, 34))
    }

    @Test
    fun smallSitsInsideTheCapsule() {
        assertTrue(isMiniDiscInside(46.dp))
        assertEquals(0.dp, miniDiscOverhang(46.dp))
        assertEquals(71.dp, miniDiscLeftFromEnd(46.dp, 16.dp))
        assertEquals(48.dp, miniDiscCenterFromEnd(46.dp, 16.dp))
        assertEquals(32.dp, miniDiscCenterFromBandTop(46.dp))
        assertEquals(44.dp, miniProgressEndFromEnd(46.dp, 16.dp, 28.dp))
    }

    @Test
    fun largerDiscsPeekFromTheEnd() {
        assertFalse(isMiniDiscInside(56.dp))
        assertEquals(10f, miniDiscOverhang(100.dp).value, 0.01f)
        assertEquals(90f, miniDiscLeftFromEnd(100.dp, 16.dp).value, 0.01f)
        assertEquals(40f, miniDiscCenterFromEnd(100.dp, 16.dp).value, 0.01f)
        assertEquals(40f, miniDiscCenterFromBandTop(100.dp).value, 0.01f)
        assertEquals(70f, miniProgressEndFromEnd(100.dp, 16.dp, 28.dp).value, 0.01f)
    }
}
