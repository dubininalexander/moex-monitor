package com.moexmonitor.app.di

import com.moexmonitor.app.data.api.moex.MoexApiInterface
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

private const val BASE_URL = "https://iss.moex.com/"

@Module
@InstallIn(SingletonComponent::class)
object MoexApiModule {
    @Singleton
    @Provides
    fun provideMoexApiInterface() : MoexApiInterface {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MoexApiInterface::class.java)
    }
}