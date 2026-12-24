package com.actify.app.ude

import com.actify.app.data.ActivitySession

object ActivityAnalyzer {
    fun duration(session: ActivitySession, now: Long = System.currentTimeMillis(), from: Long = 0L): Long =
        ((session.endedAt ?: now).coerceAtMost(now) - session.startedAt.coerceAtLeast(from)).coerceAtLeast(0L)

    fun totalMillis(sessions: List<ActivitySession>, now: Long = System.currentTimeMillis(), from: Long = 0L): Long =
        sessions.sumOf { duration(it, now, from) }
}
