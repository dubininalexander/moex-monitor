package com.moexmonitor.app.domain.repository

import com.moexmonitor.app.util.result.AppResult

interface GigaChatRepository {
    suspend fun askGigaChat(
        userQuestion: String,
    ) : AppResult<String>
}