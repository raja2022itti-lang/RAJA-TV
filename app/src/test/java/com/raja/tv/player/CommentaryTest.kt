package com.raja.tv.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentaryTest {
    @Test
    fun sameMatchFromGuideTitles() {
        assertTrue(Commentary.sameMatch("Premier League: Arsenal v Chelsea", "الدوري الإنجليزي: Arsenal vs Chelsea"))
        assertTrue(Commentary.sameMatch("Live: Liverpool v Manchester City", "Liverpool x Manchester City"))
        assertTrue(Commentary.sameMatch("الهلال ضد النصر", "دوري روشن: الهلال - النصر"))
        assertFalse(Commentary.sameMatch("Arsenal v Chelsea", "Everton v Fulham"))
        assertFalse(Commentary.sameMatch("Live", "Live"))
        assertFalse(Commentary.sameMatch(null, "Arsenal v Chelsea"))
    }
}
