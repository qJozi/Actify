package com.actify.app.ude

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

/** Reads Android's permitted Usage Access event stream; it does not inspect screen contents. */
class AppObserver(private val context: Context) {
    private var cursor = System.currentTimeMillis() - 120_000L
    fun poll(): Pair<String, Long>? {
        val now = System.currentTimeMillis()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val stream = try { manager.queryEvents(cursor.coerceAtLeast(now - 120_000L), now) } catch (_: SecurityException) { cursor = now; return null }
        val event = UsageEvents.Event()
        var latest: Pair<String, Long>? = null
        while (stream.hasNextEvent()) {
            stream.getNextEvent(event)
            val foreground = if (Build.VERSION.SDK_INT >= 29) event.eventType == UsageEvents.Event.ACTIVITY_RESUMED else event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            if (foreground) latest = event.packageName to event.timeStamp
        }
        cursor = now
        return latest
    }
}
