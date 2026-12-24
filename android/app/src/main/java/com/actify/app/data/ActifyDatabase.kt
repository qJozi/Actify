package com.actify.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ActivitySession::class], version = 1, exportSchema = false)
abstract class ActifyDatabase : RoomDatabase() {
    abstract fun sessions(): SessionDao
    companion object {
        @Volatile private var INSTANCE: ActifyDatabase? = null
        fun get(context: Context) = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, ActifyDatabase::class.java, "actify.db").build().also { INSTANCE = it }
        }
    }
}
