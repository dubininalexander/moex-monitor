package com.moexmonitor.app.data.api.moex

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface MoexApiInterface {
    @GET("iss/securities.json")
    suspend fun getBaseInfoByIsin(
        @Query("q") isin: String,
        @Query("iss.meta") meta: String = "off",
    ): Response<ResponseBody>



   // GET /iss/engines/stock/markets/bonds/boards/{BOARDID}/securities/{SECID}.json?iss.meta=off
   @GET("iss/engines/stock/markets/bonds/boards/{boardid}/securities/{secid}.json")
   suspend fun getCurrentBondInfo(
       @Path("boardid") boardId: String,
       @Path("secid") secId: String,
       @Query("iss.meta") meta: String = "off",
   ): Response<ResponseBody>

   //GET /iss/engines/stock/markets/shares/boards/{BOARDID}/securities/{SECID}.json?iss.meta=off
   @GET("iss/engines/stock/markets/shares/boards/{boardid}/securities/{secid}.json")
   suspend fun getCurrentShareInfo(
       @Path("boardid") boardId: String,
       @Path("secid") secId: String,
       @Query("iss.meta") meta: String = "off",
   ): Response<ResponseBody>
}