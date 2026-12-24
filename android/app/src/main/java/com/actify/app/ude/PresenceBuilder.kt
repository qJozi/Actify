package com.actify.app.ude

import com.actify.app.data.ActivitySession

object PresenceBuilder {
    data class Activity(val title: String, val state: String, val startedAt: Long)
    fun build(session: ActivitySession): Activity = Activity(
        title = session.appName,
        state = "${session.category} · Currently active",
        startedAt = session.startedAt
    )
}
