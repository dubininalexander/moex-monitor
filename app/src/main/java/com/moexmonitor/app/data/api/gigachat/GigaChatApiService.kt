package com.moexmonitor.app.data.api.gigachat
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST

interface GigaChatApiService {
    @FormUrlEncoded
    @POST("https://ngw.devices.sberbank.ru:9443/api/v2/oauth")
    suspend fun fetchAccessToken(
        @Header("Authorization") authorization: String,
        @Header("RqUID") requestUid: String,
        @Field("scope") scope: String = GIGACHAT_SCOPE,
    ): Response<GigaChatAuthResponseDto>

    @Headers("Accept: application/json")
    @POST("api/v1/chat/completions")
    suspend fun askGigaChat(
        @Header("Authorization") authorization: String,
        @Body request: GigaChatChatCompletionRequestDto,
    ): Response<GigaChatChatCompletionResponseDto>
}

const val GIGACHAT_SCOPE = "GIGACHAT_API_PERS"


