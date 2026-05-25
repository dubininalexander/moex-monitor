package com.moexmonitor.app.di

import com.moexmonitor.app.data.datasource.local.PriceSnapshotLocalDataSource
import com.moexmonitor.app.data.datasource.local.SecuritiesLocalDataSource
import com.moexmonitor.app.data.db.dao.PriceSnapshotDao
import com.moexmonitor.app.data.db.dao.SavedSecurityDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocalDataSourceModule {

    @Singleton
    @Provides
    fun provideSecuritiesLocalDataSource(
        savedSecurityDao: SavedSecurityDao,
    ): SecuritiesLocalDataSource {
        return SecuritiesLocalDataSource(savedSecurityDao)
    }

    @Singleton
    @Provides
    fun providePriceSnapshotLocalDataSource(
        priceSnapshotDao: PriceSnapshotDao,
    ): PriceSnapshotLocalDataSource {
        return PriceSnapshotLocalDataSource(priceSnapshotDao)
    }
}