package com.raja.tv.player

/** A reviewed, source-scoped timeline. Use padded, merged skip ranges to start seeking before a marked scene. */
data class SafeRange(val startMs: Long, val endMs: Long)
class SafeTimeline(val durationMs: Long, val version: String, raw: List<SafeRange>) {
    init {
        require(durationMs in 1_000L..43_200_000L && version.isNotBlank() && raw.size <= 500)
        require(raw.all { it.startMs >= 0 && it.endMs > it.startMs && it.endMs <= durationMs })
    }
    val skips: List<SafeRange> = raw.map {
        SafeRange((it.startMs - 1_000L).coerceAtLeast(0L), (it.endMs + 300L).coerceAtMost(durationMs))
    }.sortedBy { it.startMs }.fold(mutableListOf()) { out, r ->
        val last = out.lastOrNull()
        if (last != null && r.startMs <= last.endMs) {
            out[out.lastIndex] = SafeRange(last.startMs, maxOf(last.endMs, r.endMs))
        } else out.add(r)
        out
    }
    fun matchesDuration(actualMs: Long) = actualMs > 0L && kotlin.math.abs(actualMs - durationMs) <= 250L
    /** null when allowed; at the original end, return duration rather than seek into a blocked tail. */
    fun skipTarget(positionMs: Long): Long? = skips.firstOrNull {
        positionMs >= it.startMs && positionMs < it.endMs
    }?.endMs
    fun allowedTarget(positionMs: Long): Long {
        val target = positionMs.coerceIn(0L, durationMs)
        return skipTarget(target) ?: target
    }
}

/** Live streams always follow original playback, even if a stale opt-in flag is set. */
internal object SafePlaybackPolicy {
    fun active(live: Boolean, requested: Boolean): Boolean = !live && requested
}

/** Ignore stale live retry callbacks after recovery or changing channels. */
internal object LiveRecoveryPolicy {
    fun shouldRetry(sameItem: Boolean, sameError: Boolean, idle: Boolean): Boolean = sameItem && sameError && idle
}
