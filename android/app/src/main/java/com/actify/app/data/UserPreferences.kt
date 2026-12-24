package com.actify.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.actifyPreferences by preferencesDataStore(name = "actify_preferences")

class UserPreferences(private val context: Context) {
    private val historyEnabled = booleanPreferencesKey("activity_history_enabled")
    private val motionEnabled = booleanPreferencesKey("motion_enabled")
    val motion = context.actifyPreferences.data.map { it[motionEnabled] ?: true }
    suspend fun setMotionEnabled(enabled: Boolean) { context.actifyPreferences.edit { it[motionEnabled] = enabled } }
    val keepActivityHistory = context.actifyPreferences.data.map { it[historyEnabled] ?: true }
    suspend fun setActivityHistoryEnabled(enabled: Boolean) {
        context.actifyPreferences.edit { it[historyEnabled] = enabled }
    }
}
