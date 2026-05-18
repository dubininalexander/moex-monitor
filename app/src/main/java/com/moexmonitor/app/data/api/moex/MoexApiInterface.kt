package com.moexmonitor.app.data.api.moex

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface MoexApiInterface {
    @GET("iss/securities.json")
    suspend fun getBaseInfoByIsin(
        @Query("q") isin: String,
        @Query("iss.meta") meta: String = "off",
    ): Response<ResponseBody>

}