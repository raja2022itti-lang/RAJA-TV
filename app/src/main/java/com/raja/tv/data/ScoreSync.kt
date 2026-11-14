package com.raja.tv.data

/**
 * The score clock's timing: what the viewer may see now, so a goal never shows before the viewer's own stream
 * reaches it. Pure logic (no Android), tested on its own.
 *
 * The channel's clock: read from the picture now and then ([onClockRead]). Two readings that move together with
 * the time in between (within 2 s) set it; between readings it runs on by itself, but only for [TRUST_MS] after
 * the last good reading (a half-time, a replay or a hidden clock is never run through). One odd reading changes
 * nothing; two in a row that agree with each other move it.
 *
 * A goal from the source is held until one of these:
 *  - the channel's clock has passed the goal's time (the source gives the minute: "67'" is shown from 67:00);
 *  - the channel's own score, read from the picture twice, already shows it;
 *  - when the channel's clock is not known (or the goal is in added time, where channels stop their clocks):
 *    the delay the viewer set has passed since the goal was first seen here.
 * A goal the source takes back is dropped (held) or taken off the score with «تصحيح» (already shown).
 */
class ScoreSync(private val delayMs: () -> Long) {
    data class Shown(val home: Int, val away: Int)

    /** A goal now shown to the viewer (the animation is for these, each once). */
    data class Released(val goal: Panel.Goal, val initial: Boolean)

    private var anchorWall = 0L
    private var anchorClock = -1
    private var lastGood = 0L
    private var pending: Pair<Long, Int>? = null
    private var odd: Pair<Long, Int>? = null

    private val seen = LinkedHashMap<String, Pair<Panel.Goal, Long>>()
    private val released = LinkedHashSet<String>()
    private val missing = HashMap<String, Int>()
    private var scoreRead: Pair<Int, Int>? = null
    private var scoreReadPrev: Pair<Int, Int>? = null
    private var first = true
    /** When the last goal was taken back (for the «تصحيح» line). */
    var correctedAt = 0L
        private set

    /** The channel's clock in seconds now, or null when not known well enough. */
    fun channelClock(now: Long): Int? =
        if (anchorClock >= 0 && now - lastGood <= TRUST_MS) anchorClock + ((now - anchorWall) / 1000).toInt() else null

    /** A reading of the channel's clock (seconds), or null when none could be read. */
    fun onClockRead(now: Long, clock: Int?) {
        if (clock == null) return
        val predicted = channelClock(now)
        if (predicted != null && kotlin.math.abs(predicted - clock) <= 3) {
            // Agrees: kept, made a little more exact.
            anchorWall = now; anchorClock = clock; lastGood = now; odd = null
            return
        }
        if (predicted != null) {
            // Disagrees with a clock that was good: only a second reading that agrees with this one moves it.
            val o = odd
            odd = now to clock
            if (o == null || !together(o, now, clock)) return
            anchorWall = now; anchorClock = clock; lastGood = now; odd = null
            return
        }
        val p = pending
        pending = now to clock
        if (p != null && together(p, now, clock)) {
            anchorWall = now; anchorClock = clock; lastGood = now; pending = null; odd = null
        }
    }

    private fun together(a: Pair<Long, Int>, now: Long, clock: Int): Boolean {
        val wall = (now - a.first) / 1000.0
        return wall in 1.0..120.0 && kotlin.math.abs((clock - a.second) - wall) <= 2.0
    }

    /** The channel's own score read from the picture (home, away), or null. */
    fun onScoreRead(score: Pair<Int, Int>?) {
        scoreReadPrev = scoreRead
        scoreRead = score
    }

    /**
     * The source's goals now (every poll), with the match minute it gives ([sourceMinute], -1 when not known).
     * Goals already long past when first seen (joining a match late) are shown at once, without animation.
     */
    fun onGoals(now: Long, goals: List<Panel.Goal>, sourceMinute: Int) {
        val keys = goals.map { it.key }.toSet()
        for (g in goals) {
            missing.remove(g.key)
            if (g.key !in seen) {
                seen[g.key] = g to now
                // Joining a match: goals more than 3 minutes old, or any at half-time or after the end, are shown at once.
                if (first && (sourceMinute < 0 || g.sec <= 0 || sourceMinute * 60 - g.sec >= 180)) released += g.key
            } else seen[g.key] = g to seen[g.key]!!.second
        }
        // Taken back: twice missing (one short answer from the source is not enough).
        for (k in seen.keys.toList()) if (k !in keys) {
            val n = (missing[k] ?: 0) + 1
            missing[k] = n
            if (n >= 2) {
                seen.remove(k); missing.remove(k)
                if (released.remove(k)) correctedAt = now
            }
        }
        first = false
    }

    /** Goals that may be shown now and were not yet: in the order they were scored. */
    fun release(now: Long): List<Released> {
        val out = ArrayList<Released>()
        val clock = channelClock(now)
        val ordered = seen.values.sortedWith(compareBy({ it.first.sec }, { it.second }))
        for ((g, at) in ordered) {
            if (g.key in released) continue
            val added = g.shown.contains("+")
            val byClock = clock != null && !added && g.sec > 0 && clock >= threshold(g.sec)
            val byScore = scoreConfirms(g)
            val byDelay = (clock == null || added || g.sec <= 0) && now - at >= delayMs()
            if (byClock || byScore || byDelay) {
                released += g.key
                out += Released(g, false)
            } else break // a later goal never shows before an earlier one
        }
        return out
    }

    /** The score the viewer may see now. */
    fun shown(): Shown {
        var h = 0
        var a = 0
        for ((g, _) in seen.values) if (g.key in released) { if (g.home) h++ else a++ }
        return Shown(h, a)
    }

    /** The goals the source has that are still held. */
    fun held(): Int = seen.keys.count { it !in released }

    private fun scoreConfirms(g: Panel.Goal): Boolean {
        val now = scoreRead ?: return false
        if (now != scoreReadPrev) return false
        val s = shown()
        val after = if (g.home) (s.home + 1) to s.away else s.home to (s.away + 1)
        return now == after || (now.second to now.first) == after
    }

    companion object {
        /** How long the channel's clock runs on by itself after a good reading. */
        const val TRUST_MS = 30_000L

        /** "67'" (4020 s): from 67:00; a time with seconds: 3 s after it. */
        fun threshold(sec: Int) = if (sec % 60 == 0) sec else sec + 3

        /** The match minute in the source's status ("67'", "45'+2'", "HT"): -1 when there is none. */
        fun minuteOf(detail: String): Int = Regex("^(\\d{1,3})'").find(detail.trim())?.groupValues?.get(1)?.toIntOrNull() ?: -1

        private val CLOCK = Regex("(?<!\\d)(\\d{1,3})\\s?[:.]\\s?([0-5]\\d)(?!\\d)")
        private val SCORE = Regex("(?<!\\d)(\\d{1,2})\\s?[-–—]\\s?(\\d{1,2})(?!\\d)")

        /**
         * The match clock in text read from the picture (seconds), near the source's minute: never more than a
         * minute ahead of it, nor more than 5 behind (a time of day or a channel number does not fit).
         */
        fun clockIn(lines: List<String>, sourceMinute: Int): Int? {
            val found = lines.flatMap { l -> CLOCK.findAll(l).map { it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt() }.toList() }
                .filter { it in 0..(130 * 60) }
            if (sourceMinute < 0) return null
            return found.filter { it / 60 <= sourceMinute + 1 && it / 60 >= sourceMinute - 5 }.minByOrNull { kotlin.math.abs(it / 60 - sourceMinute) }
        }

        /** A score in the read text ("1-0"), when exactly one plausible one is there. */
        fun scoreIn(lines: List<String>): Pair<Int, Int>? {
            val all = lines.flatMap { l -> SCORE.findAll(l).map { it.groupValues[1].toInt() to it.groupValues[2].toInt() }.toList() }
                .filter { it.first <= 15 && it.second <= 15 }.distinct()
            return all.singleOrNull()
        }
    }
}
