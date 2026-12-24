package com.actify.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.actifyPreferences by preferencesDataStore(name = "actify_preferences")

class UserPreferences(private val context: Context) {
    private val historyEnabled = booleanPreferencesKey("activity_history_enabled")
    private val motionEnabled = booleanPreferencesKey("motion_enabled")
    private val preferredPlatform = stringPreferencesKey("preferred_platform")
    val platform = context.actifyPreferences.data.map { it[preferredPlatform] ?: "PC" }
    suspend fun setPlatform(value: String) { context.actifyPreferences.edit { it[preferredPlatform] = value } }
    val motion = context.actifyPreferences.data.map { it[motionEnabled] ?: true }
    suspend fun setMotionEnabled(enabled: Boolean) { context.actifyPreferences.edit { it[motionEnabled] = enabled } }
    val keepActivityHistory = context.actifyPreferences.data.map { it[historyEnabled] ?: true }
    suspend fun setActivityHistoryEnabled(enabled: Boolean) {
        context.actifyPreferences.edit { it[historyEnabled] = enabled }
    }
}
