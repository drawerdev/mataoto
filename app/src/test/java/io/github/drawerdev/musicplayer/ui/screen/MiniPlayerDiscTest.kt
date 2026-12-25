package io.github.drawerdev.musicplayer.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Test

class MiniPlayerDiscTest {
    private fun sizes(width: Int, textStart: Int) = (0..3).map { miniDiscSizeDp(it, width, textStart) }

    @Test
    fun extraLargeIsCappedOn360dp() {
        assertEquals(listOf(76, 100, 124, 128), sizes(360, 34))
    }

    @Test
    fun cappedOn320dp() {
        assertEquals(listOf(76, 93, 93, 93), sizes(320, 26))
    }

    @Test
    fun allStepsFitOn411dp() {
        assertEquals(listOf(76, 100, 124, 148), sizes(411, 34))
    }

    @Test
    fun capIsNeverBelow56() {
        assertEquals(listOf(56, 56, 56, 56), sizes(240, 26))
        assertEquals(56, miniDiscSizeDp(3, 100, 26))
    }

    @Test
    fun outOfRangeStepIsStandard() {
        assertEquals(100, miniDiscSizeDp(-1, 360, 34))
        assertEquals(100, miniDiscSizeDp(9, 360, 34))
    }
}
