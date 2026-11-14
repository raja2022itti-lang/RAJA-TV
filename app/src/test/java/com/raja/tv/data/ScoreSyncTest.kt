package com.raja.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreSyncTest {
    private val g1 = Panel.Goal("1", true, "12'", 12 * 60)
    private val g2 = Panel.Goal("2", true, "67'", 67 * 60)

    private fun synced(at: Long, clock: Int): ScoreSync = ScoreSync { 60_000L }.apply {
        onClockRead(at - 5_000, clock - 5)
        onClockRead(at, clock)
    }

    @Test fun goalHeldUntilTheChannelReachesIt() {
        val t0 = 1_000_000L
        val s = synced(t0, 66 * 60 + 30)
        s.onGoals(t0, listOf(g1), 67) // joining: the old goal shows at once
        assertEquals(ScoreSync.Shown(1, 0), s.shown())
        s.onGoals(t0 + 1_000, listOf(g1, g2), 67)
        assertTrue(s.release(t0 + 1_000).isEmpty())
        assertEquals(1, s.held())
        // 29 s later the channel is at 66:59: still held; at 67:00 it shows.
        s.onClockRead(t0 + 25_000, 66 * 60 + 55)
        assertTrue(s.release(t0 + 29_000).isEmpty())
        val r = s.release(t0 + 30_000)
        assertEquals(listOf("2"), r.map { it.goal.key })
        assertEquals(ScoreSync.Shown(2, 0), s.shown())
        assertTrue(s.release(t0 + 31_000).isEmpty()) // never twice
    }

    @Test fun unknownClockUsesTheDelay() {
        val s = ScoreSync { 60_000L }
        s.onGoals(0, emptyList(), 60)
        s.onGoals(1_000, listOf(g2), 67)
        assertTrue(s.release(50_000).isEmpty())
        assertEquals(1, s.release(61_000).size)
    }

    @Test fun channelScoreShowsItAtOnce() {
        val s = ScoreSync { 60_000L }
        s.onGoals(0, emptyList(), 60)
        s.onGoals(1_000, listOf(g2), 67)
        s.onScoreRead(1 to 0); s.onScoreRead(1 to 0)
        assertEquals(1, s.release(2_000).size)
    }

    @Test fun takenBackGoal() {
        val s = ScoreSync { 0L }
        s.onGoals(0, emptyList(), 60)
        s.onGoals(1_000, listOf(g2), 67)
        s.release(2_000)
        assertEquals(ScoreSync.Shown(1, 0), s.shown())
        s.onGoals(3_000, emptyList(), 68)
        assertEquals(ScoreSync.Shown(1, 0), s.shown()) // one short answer is not enough
        s.onGoals(4_000, emptyList(), 68)
        assertEquals(ScoreSync.Shown(0, 0), s.shown())
        assertEquals(4_000L, s.correctedAt)
    }

    @Test fun clockReadingsAndOddOnes() {
        val s = ScoreSync { 60_000L }
        s.onClockRead(0, 600)
        assertNull(s.channelClock(0)) // one reading is not enough
        s.onClockRead(5_000, 605)
        assertEquals(610, s.channelClock(10_000))
        s.onClockRead(10_000, 2700) // a replay's clock: ignored once
        assertEquals(615, s.channelClock(15_000))
        assertNull(s.channelClock(60_000)) // too long without a reading
        assertEquals(4020, ScoreSync.clockIn(listOf("ITT 1-0 HIL 67:00", "19:02"), 67))
        assertEquals(1 to 0, ScoreSync.scoreIn(listOf("ITT 1-0 HIL")))
        assertNull(ScoreSync.clockIn(listOf("21:45"), 67))
    }
}
