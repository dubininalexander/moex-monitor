package com.moexmonitor.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.moexmonitor.app.data.db.dao.PriceSnapshotDao
import com.moexmonitor.app.data.db.dao.SavedSecurityDao
import com.moexmonitor.app.data.db.entity.PriceSnapshotEntity
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity

@Database(
    entities = [SavedSecurityEntity::class, PriceSnapshotEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedSecurityDao(): SavedSecurityDao
    abstract fun priceSnapshotDao(): PriceSnapshotDao
}