package com.moexmonitor.app.data.api.gigachat

data class GigaChatErrorResponseDto(
    val message: String? = null,
    val error: String? = null,
    val detail: String? = null,
    val details: String? = null,
) {
    fun bestMessage(): String? {
        return listOf(message, error, detail, details)
            .firstOrNull { !it.isNullOrBlank() }
            ?.trim()
    }
}


