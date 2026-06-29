package com.moexmonitor.app.data.api.gigachat

import com.google.gson.annotations.SerializedName

data class GigaChatAuthResponseDto(
    @SerializedName("access_token")
    val accessToken: String?,
    @SerializedName("expires_at")
    val expiresAt: Long?,
)


