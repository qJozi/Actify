package com.actify.app.ude

import com.actify.app.data.ActifyDatabase

/** Coordinates identity resolution and session lifecycle independently of the dashboard. */
class DetectionCoordinator(db: ActifyDatabase, private val resolver: PackageResolver) {
    private val sessions = SessionManager(db)
    suspend fun onBackground(timestamp: Long) = sessions.end(timestamp)
    suspend fun onForeground(packageName: String, timestamp: Long) {
        val app = resolver.resolve(packageName) ?: return
        sessions.start(app, timestamp)
    }
}
