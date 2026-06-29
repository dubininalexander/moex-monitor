package com.moexmonitor.app.di

import com.moexmonitor.app.data.api.gigachat.GigaChatInterface
import com.moexmonitor.app.data.api.gigachat.GigaChatInterfaceImpl
import com.moexmonitor.app.data.repository.GigaChatRepositoryImpl
import com.moexmonitor.app.domain.repository.GigaChatRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class GigaChatModule {

    @Binds
    abstract fun bindGigaChatInterface(
        impl: GigaChatInterfaceImpl
    ): GigaChatInterface

    @Binds
    abstract fun bindGigaChatRepository(
        impl: GigaChatRepositoryImpl
    ): GigaChatRepository
}