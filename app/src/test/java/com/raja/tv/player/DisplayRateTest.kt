package com.raja.tv.player

import com.raja.tv.player.DisplayRate.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplayRateTest {
    private val m60 = Mode(1, 3840, 2160, 60f)
    private val m5994 = Mode(2, 3840, 2160, 59.94f)
    private val m50 = Mode(3, 3840, 2160, 50f)
    private val m24 = Mode(4, 3840, 2160, 24f)
    private val m25 = Mode(5, 3840, 2160, 25f)
    private val hd50 = Mode(6, 1920, 1080, 50f)
    private val all = listOf(m60, m5994, m50, m24, m25, hd50)

    @Test
    fun snapsMeasuredRates() {
        assertEquals(25f, DisplayRate.snap(25.02f))
        assertEquals(50f, DisplayRate.snap(49.9f))
        assertEquals(23.976f, DisplayRate.snap(23.98f))
        assertNull(DisplayRate.snap(37f))
        assertNull(DisplayRate.snap(0f))
    }

    @Test
    fun picksTheModeThatShowsTheVideoEvenly() {
        // Arabic channels at 25/50 fps on a 60 Hz TV: 50 Hz, same 4K resolution (not 25 Hz, not 1080p).
        assertEquals(3, DisplayRate.pick(25f, m60, all)?.id)
        assertEquals(3, DisplayRate.pick(50f, m60, all)?.id)
        // A film: 24 Hz when nothing near 50/60 fits.
        assertEquals(4, DisplayRate.pick(24f, m60, all)?.id)
        // Already fitting: no switch (no blank screen).
        assertNull(DisplayRate.pick(25f, m50, all))
        assertNull(DisplayRate.pick(30f, m60, all))
        assertNull(DisplayRate.pick(29.97f, m60, all))
        // From 50 Hz: a 30 fps channel goes to exactly 60, a 29.97 one to 59.94.
        assertEquals(1, DisplayRate.pick(30f, m50, all)?.id)
        assertEquals(2, DisplayRate.pick(29.97f, m50, all)?.id)
        // The TV has no 50 Hz: stays.
        assertNull(DisplayRate.pick(25f, m60, listOf(m60, m5994)))
    }
}
