package com.moexmonitor.app.data.datasource.remote

import com.moexmonitor.app.data.api.gigachat.GigaChatInterface
import com.moexmonitor.app.util.result.AppResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GigaChatDataSource @Inject constructor(
    private val gigaChatInterface: GigaChatInterface,
) {
    suspend fun fetchAccessToken(): AppResult<String> {
        return gigaChatInterface.fetchAccessToken()
    }

    suspend fun askGigaChat(
        userQuestion: String,
        token: String,
    ): AppResult<String> {
        return gigaChatInterface.askGigaChat(userQuestion, token)
    }
}