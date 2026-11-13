package com.raja.tv.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelCleanerTest {
    @Test
    fun idsRoundTripAndUnknownMeansOff() {
        CleanLevel.values().forEach { assertEquals(it, CleanLevel.of(it.id)) }
        assertEquals(CleanLevel.OFF, CleanLevel.of(99))
        assertEquals(CleanLevel.OFF, CleanLevel.of(-1))
    }

    @Test
    fun levelsGetStrongerStepByStep() {
        val l = listOf(CleanLevel.LIGHT, CleanLevel.MEDIUM, CleanLevel.STRONG)
        for (i in 1 until l.size) {
            assertTrue(l[i].radius >= l[i - 1].radius)
            assertTrue(l[i].core > l[i - 1].core)
            assertTrue(l[i].deblock > l[i - 1].deblock)
        }
        assertEquals(0, CleanLevel.OFF.radius)
    }

    @Test
    fun governorIgnoresStartupAndTripsOnSustainedDrops() {
        val g = CleanGovernor(windowMs = 8_000, limit = 24, graceMs = 4_000)
        g.restart(0)
        assertFalse(g.dropped(1_000, 100)) // inside the grace period
        assertFalse(g.dropped(5_000, 10))
        assertFalse(g.dropped(7_000, 10))
        assertTrue(g.dropped(9_000, 10)) // 30 within 8 s
    }

    @Test
    fun governorForgetsOldDrops() {
        val g = CleanGovernor(windowMs = 8_000, limit = 24, graceMs = 0)
        g.restart(0)
        assertFalse(g.dropped(1_000, 20))
        assertFalse(g.dropped(20_000, 20)) // the first ones are out of the window
    }
}
