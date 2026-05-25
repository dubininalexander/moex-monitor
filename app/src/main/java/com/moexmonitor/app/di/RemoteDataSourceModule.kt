package com.moexmonitor.app.di

import com.moexmonitor.app.data.datasource.remote.MoexRemoteDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RemoteDataSourceModule {

    @Singleton
    @Provides
    fun provideMoexRemoteDataSource(): MoexRemoteDataSource {
        return MoexRemoteDataSource()
    }
}