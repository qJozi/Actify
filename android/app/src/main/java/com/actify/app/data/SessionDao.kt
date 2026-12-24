package com.actify.app.data

import androidx.room.*

@Dao
interface SessionDao {
    @Insert suspend fun insert(session: ActivitySession): Long
    @Update suspend fun update(session: ActivitySession)
    @Query("SELECT * FROM activity_sessions ORDER BY startedAt DESC LIMIT 500") suspend fun recent(): List<ActivitySession>
    @Query("SELECT * FROM activity_sessions WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1") suspend fun active(): ActivitySession?
    @Query("UPDATE activity_sessions SET endedAt=:ended WHERE id=:id") suspend fun close(id: Long, ended: Long)
    @Query("SELECT * FROM activity_sessions WHERE startedAt >= :from ORDER BY startedAt DESC") suspend fun since(from: Long): List<ActivitySession>
    @Query("DELETE FROM activity_sessions") suspend fun clear()
    @Query("DELETE FROM activity_sessions WHERE COALESCE(endedAt, :now) < :cutoff") suspend fun prune(cutoff: Long, now: Long)
}
