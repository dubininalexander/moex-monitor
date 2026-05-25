package com.moexmonitor.app.di

import com.moexmonitor.app.data.datasource.local.PriceSnapshotLocalDataSource
import com.moexmonitor.app.data.datasource.local.SecuritiesLocalDataSource
import com.moexmonitor.app.data.datasource.remote.MoexRemoteDataSource
import com.moexmonitor.app.data.repository.SecurityRepositoryImpl
import com.moexmonitor.app.domain.repository.SecurityRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityRepositoryModule {

    @Singleton
    @Provides
    fun provideSecurityRepository(
        moex: MoexRemoteDataSource,
        securitiesLocalDataSource: SecuritiesLocalDataSource,
        priceSnapshotLocalDataSource: PriceSnapshotLocalDataSource,
    ): SecurityRepository {
        return SecurityRepositoryImpl(moex, securitiesLocalDataSource, priceSnapshotLocalDataSource)
    }
}