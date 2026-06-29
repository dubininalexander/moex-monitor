package com.moexmonitor.app

import com.moexmonitor.app.data.api.moex.MoexApiInterface
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object MoexTestApiFactory {
    val apiService: MoexApiInterface by lazy {
        Retrofit.Builder()
            .baseUrl("https://iss.moex.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MoexApiInterface::class.java)
    }
}

