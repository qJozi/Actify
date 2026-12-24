package com.actify.app

/** Direct Discord Android RPC bridge. No OAuth token is required for basic Rich Presence. */
object DiscordRpc {
    init { System.loadLibrary("actify_discord") }
    external fun nativeStart(applicationId: Long): Boolean
    external fun nativeUpdate(appName: String, category: String, sessionStartedAtMillis: Long): Boolean
    external fun nativeClear()
    external fun nativeStatus(): String

    fun start(applicationId: Long): Boolean = try { nativeStart(applicationId) } catch (_: Throwable) { false }
    fun update(appName: String, category: String, startedAt: Long) { try { nativeUpdate(appName, category, startedAt) } catch (_: Throwable) {} }
    fun clear() { try { nativeClear() } catch (_: Throwable) {} }
    fun status(): String = try { nativeStatus() } catch (_: Throwable) { "Unavailable" }
}
