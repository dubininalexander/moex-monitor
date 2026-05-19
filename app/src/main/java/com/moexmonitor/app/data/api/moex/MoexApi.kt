package com.moexmonitor.app.data.api.moex

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object MoexApi {
    private const val BASE_URL = "https://iss.moex.com/"

    val apiService: MoexApiInterface by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MoexApiInterface::class.java)
    }
}