package com.actify.app.ude

import com.actify.app.data.ActivitySession

object ActivityAnalyzer {
    fun duration(session: ActivitySession, now: Long = System.currentTimeMillis()): Long = ((session.endedAt ?: now) - session.startedAt).coerceAtLeast(0)
    fun totalMillis(sessions: List<ActivitySession>, now: Long = System.currentTimeMillis()): Long = sessions.sumOf { duration(it, now) }
}
