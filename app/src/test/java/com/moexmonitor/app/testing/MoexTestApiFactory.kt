package com.moexmonitor.app.testing

import com.moexmonitor.app.data.api.moex.MoexApiInterface
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object MoexTestApiFactory {
    private const val LIVE_BASE_URL = "https://iss.moex.com/"

    fun createApiService(baseUrl: String): MoexApiInterface {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MoexApiInterface::class.java)
    }

    val apiService: MoexApiInterface by lazy {
        createApiService(LIVE_BASE_URL)
    }
}

