package io.github.drawerdev.musicplayer.ui.screen

import io.github.drawerdev.musicplayer.core.designsystem.component.metroEnterProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroEnterProgressTest {
    private fun at(ms: Int, index: Int) = metroEnterProgress(ms.toFloat(), index)

    @Test
    fun startsAtZero() {
        for (index in 0..9) assertEquals(0f, at(0, index), 0f)
    }

    @Test
    fun firstRowFinishesAt200ms() {
        assertTrue(at(199, 0) < 1f)
        assertEquals(1f, at(200, 0), 0f)
    }

    @Test
    fun tenthRowRunsFrom270msTo470ms() {
        assertEquals(0f, at(270, 9), 0f)
        assertTrue(at(300, 9) > 0f)
        assertTrue(at(469, 9) < 1f)
        assertEquals(1f, at(470, 9), 0f)
    }

    @Test
    fun laterRowsMoveWithTenthRow() {
        for (ms in 0..500 step 10) assertEquals(at(ms, 9), at(ms, 50), 0f)
    }

    @Test
    fun neverGoesBackwards() {
        for (index in 0..9) {
            for (ms in 1..500) assertTrue(at(ms, index) >= at(ms - 1, index))
        }
    }

    @Test
    fun staysInRangeOutsideTheAnimation() {
        assertEquals(0f, at(-1000, 0), 0f)
        assertEquals(0f, at(-1000, 9), 0f)
        assertEquals(1f, at(100_000, 0), 0f)
        assertEquals(1f, at(100_000, 9), 0f)
    }
}
