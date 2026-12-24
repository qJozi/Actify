package com.actify.app.ude

import com.actify.app.data.ActifyDatabase
import com.actify.app.data.ActivitySession

class SessionManager(private val db: ActifyDatabase) {
    suspend fun start(app: PackageResolver.AppInfo, at: Long) {
        val current = db.sessions().active()
        if (current?.packageName == app.packageName) return
        current?.let { db.sessions().close(it.id, at) }
        db.sessions().insert(ActivitySession(packageName=app.packageName, appName=app.name, category=app.category, startedAt=at))
    }
    suspend fun end(at: Long) { db.sessions().active()?.let { db.sessions().close(it.id, at) } }
    suspend fun clear() = db.sessions().clear()
}
