package com.moexmonitor.app.di

import android.content.Context
import androidx.room.Room
import com.moexmonitor.app.data.db.AppDatabase
import com.moexmonitor.app.data.db.dao.PriceSnapshotDao
import com.moexmonitor.app.data.db.dao.SavedSecurityDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Singleton
    @Provides
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "security_entities"
        ).build()
    }

    @Singleton
    @Provides
    fun provideSavedSecurityDao(db: AppDatabase): SavedSecurityDao {
        return db.savedSecurityDao()
    }

    @Singleton
    @Provides
    fun providePriceSnapshotDao(db: AppDatabase) : PriceSnapshotDao {
        return db.priceSnapshotDao()
    }
}