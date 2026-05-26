package com.moexmonitor.app.di

import com.moexmonitor.app.data.repository.SecurityRepositoryImpl
import com.moexmonitor.app.domain.repository.SecurityRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityRepositoryModule {

    @Binds
    abstract fun bindSecurityRepository(
        impl: SecurityRepositoryImpl
    ): SecurityRepository
}