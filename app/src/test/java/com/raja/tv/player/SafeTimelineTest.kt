package com.raja.tv.player

import org.junit.Assert.*
import org.junit.Test

class SafeTimelineTest {
    @Test fun liveNeverActivatesSafeEvenWithStaleOptIn() {
        assertFalse(SafePlaybackPolicy.active(live = true, requested = false))
        assertFalse(SafePlaybackPolicy.active(live = true, requested = true))
        assertFalse(SafePlaybackPolicy.active(live = false, requested = false))
        assertTrue(SafePlaybackPolicy.active(live = false, requested = true))
    }
    @Test fun staleLiveRetriesCannotRestartRecoveredOrChangedChannel() {
        assertTrue(LiveRecoveryPolicy.shouldRetry(true, true, true))
        assertFalse(LiveRecoveryPolicy.shouldRetry(false, true, true))
        assertFalse(LiveRecoveryPolicy.shouldRetry(true, false, true))
        assertFalse(LiveRecoveryPolicy.shouldRetry(true, true, false))
    }
    @Test fun mergesAndPads() {
        val map = SafeTimeline(60_000L, "licensed test cut", listOf(SafeRange(10_000, 12_000), SafeRange(12_500, 14_000)))
        assertEquals(listOf(SafeRange(9_000, 14_300)), map.skips)
        assertNull(map.skipTarget(8_999))
        assertEquals(14_300L, map.allowedTarget(9_000))
        assertEquals(14_300L, map.allowedTarget(12_000))
        assertNull(map.skipTarget(14_300))
        assertEquals(8_000L, map.allowedTarget(8_000))
    }
    @Test fun versionDurationAndTail() {
        val map = SafeTimeline(60_000L, "cut A", listOf(SafeRange(58_000, 60_000)))
        assertTrue(map.matchesDuration(60_150))
        assertFalse(map.matchesDuration(61_000))
        assertFalse(map.matchesDuration(-1))
        assertEquals(60_000L, map.allowedTarget(57_500))
        assertThrows(IllegalArgumentException::class.java) {
            SafeTimeline(60_000, "bad", listOf(SafeRange(59_000, 61_000)))
        }
    }
}
