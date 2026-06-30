package com.moexmonitor.app.di

import com.moexmonitor.app.data.api.gigachat.GigaChatApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private const val GIGACHAT_BASE_URL = "https://gigachat.devices.sberbank.ru/"

@Module
@InstallIn(SingletonComponent::class)
object GigaChatNetworkModule {
    @Provides
    @Singleton
    fun provideGigaChatOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideGigaChatApiService(client: OkHttpClient): GigaChatApiService {
        return Retrofit.Builder()
            .baseUrl(GIGACHAT_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GigaChatApiService::class.java)
    }
}

