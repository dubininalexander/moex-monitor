package com.moexmonitor.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.moexmonitor.app.data.db.dao.SavedSecurityDao
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity

@Database(
    entities = [SavedSecurityEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedSecurityDao(): SavedSecurityDao
}