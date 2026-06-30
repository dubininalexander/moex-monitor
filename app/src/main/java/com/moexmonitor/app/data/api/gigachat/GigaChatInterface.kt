package com.moexmonitor.app.data.api.gigachat

import com.moexmonitor.app.util.result.AppResult

interface GigaChatInterface {
    suspend fun fetchAccessToken() : AppResult<String>
    suspend fun askGigaChat(
        userQuestion: String,
        token: String
    ) : AppResult<String>
}