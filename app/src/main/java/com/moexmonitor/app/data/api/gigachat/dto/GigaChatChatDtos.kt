package com.moexmonitor.app.data.api.gigachat

data class GigaChatChatCompletionRequestDto(
    val model: String,
    val messages: List<GigaChatMessageDto>,
    val temperature: Double,
)

data class GigaChatChatCompletionResponseDto(
    val choices: List<GigaChatChoiceDto>?,
)

data class GigaChatChoiceDto(
    val message: GigaChatMessageDto?,
)

data class GigaChatMessageDto(
    val role: String,
    val content: String,
)


